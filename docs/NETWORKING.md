# 联机协议与同步模型

本文档说明 Dark Destiny 的局域网联机实现。目标很简单：用 Java 标准库的 TCP 套接字做大厅和游戏命令通道，用 UDP 组播做文字聊天，用独立 TCP 端口做语音；主机负责权威模拟。

## 节点与端口

| 节点 | 说明 |
| --- | --- |
| 主机（host） | 创建 ServerSocket，接受玩家，模拟完整世界，生成 AI 行为与权威结果 |
| 客户端 | 连接主机，只创建玩家意图命令，接收并执行主机广播的命令 |

| 端口 | 协议 | 用途 |
| --- | --- | --- |
| 3000 | TCP | 游戏连接：报到、玩家列表、StartGameInfo、GameBegin、游戏命令 |
| 3002 | TCP | 大厅连接：GameRequest（换阵营、设置变更）广播 |
| 3001 | TCP | 语音 PCM 分块转发/播放 |
| 30000 | UDP 组播 `225.4.3.2` | 文字聊天 |

所有 TCP 消息都是 `[4 字节长度][Java 序列化对象]`。客户端连接 3000 后先发送 `[4 字节姓名长度][UTF-8 姓名]`。

## 大厅阶段

1. 主机创建大厅，绑定 3000/3002/3001，默认角色为幸存者。
2. 客户端连接 3000 并发送姓名。主机调用 `NetworkManager.addPlayer()` 得到唯一名字；如果与请求名不同，先通过 3000 发送 `PlayerNameAssignment`，再向所有游戏连接广播玩家名单（`ArrayList<String>`）。
3. 客户端同时连接 3002。`GameLobbyServer` 接受后立即向所有大厅客户端广播当前状态：`ChangeGameTimeRequest`、`ChangeRevealRequest`、`ChangeCheatRequest`、`ChangeDifficultyRequest`，以及每个玩家的 `SwapTeamRequest`。这使晚加入的客户端看到与主机一致的设置和阵营。
4. 玩家切换自身阵营时发送 `SwapTeamRequest`。主机收到后更新角色表并广播；其自身切换则直接更新角色表并广播。`GameMode.COOP` 下所有人类角色被强制为 `SURVIVOR`，大厅隐藏阵营按钮。
5. 主机在大厅中只能修改自身阵营；不能直接修改其他玩家的阵营。只有主机可编辑时间/迷雾/作弊/难度；客户端设置项只读。
6. 主机点击 Start 或返回菜单时，`NetworkManager.close()`/`GameServer.startGame()` 会关闭大厅监听和套接字；客户端监听遇到 EOF 时自动回到主菜单。

`GameRequest` 子类都实现 `Serializable`：`SwapTeamRequest`、`ChangeGameTimeRequest`、`ChangeRevealRequest`、`ChangeCheatRequest`、`ChangeDifficultyRequest`。

## 开局握手

主机点击 Start 时：

1. 关闭大厅监听（但保留已建立的游戏连接），停止大厅聊天，收集玩家名单、角色、设置、时间、难度和最新 `Config.GAME_WINNING_TIME`。
2. 计算 AI 阵营：某阵营只要没有人类玩家，就设为 AI 控制。Co-op 强制所有人类为幸存者，因此丧尸总是 AI。单人开局的 AI 逻辑相同，只是没有网络。
3. 生成 `seed` 并填写 `StartGameInfo`（模式、分钟数、种子、全图视野、作弊允许、难度、玩家、角色表、AI 标志）。
4. 主机设置自己的 `Config`，向所有游戏连接发送 `StartGameInfo`，然后创建 `GameWorld`、启动游戏连接接收线程并调用 `startGame()`。
5. 客户端收到 `StartGameInfo` 后：
   - 停止大厅连接和大厅聊天；
   - 用其中的模式、时间、种子、难度、设置、自身角色和 AI 标志设置 `Config`；
   - 在 EDT 上创建 `GameWorld`，启动游戏命令接收线程并调用 `startGame()`。
6. 双方按同一随机种子和确定性算法创建初始世界。主机加载完成后发送 `GameBegin` 并启动自己的循环；客户端加载完成后若已收到 `GameBegin` 则启动循环，否则显示 “Waiting for host...” 并等待。客户端在加载期间收到的网络命令先进入延迟队列，`executeInitialization()` 只执行本地初始化命令，因此不会污染初始状态。

## 初始化确定性

- 初始建筑 UUID：`UUID.nameUUIDFromBytes("darkdestiny-building-<id>")`。
- 初始幸存者 UUID：由 `"darkdestiny-survivor-1/2"` 派生。
- 初始丧尸位置：共享 `GAME_SEED` 的随机序列在按坐标排序的主连通道路格中选择；其 UUID 由 `"darkdestiny-zombie-initial-<i>"` 派生。
- 初始建筑资源：用 `GAME_SEED ^ 常量` 的随机序列，按建筑 UUID 排序后依次生成；建筑初始资源命令在加载阶段只本地执行。
- 主连通道路集合从幸存者出生区域开始，用 4 邻接 BFS 计算；随机刷怪和建筑最近道路点都限制在该集合内。
- 运行时新建的实体由命令携带 UUID（例如 `CreateCommand`），因此客户端不需要自行生成随机 UUID 去猜服务器对象。

## 游戏阶段与权威边界

### 命令通道

- 主机和客户端的所有 UC（玩家意图）命令都通过 `CommandPool.addCommand()` 进入队列；如果在联机模式且 `GameWorld.isRunning()`，同时序列化为 `Packet` 广播。客户端通过 `NetworkManager.sendNetworkCommand()` 发给主机；主机通过 `GameServer.sendNetworkCommand()` 发给所有客户端。
- 主机收到客户端 `Packet` 后：
  - `GameServerCommandReceiver` 调用 `CommandPool.addNetworkCommand()` 将它放入网络命令队列；
  - 同一线程把原始 `Packet` 转发给所有客户端（原发送者会按 `senderName` 忽略它）。
- 原始客户端收到自己的广播时会按 `packet.getSenderName()` 跳过；它已经在本地执行/入队了该命令。
- 客户端接收线程只把命令加入 `CommandPool` 的线程安全队列，不在网络线程上执行 Swing/游戏逻辑。游戏循环在 EDT 上批量执行，先本地队列再网络队列。
- 加载阶段的命令不广播。`CommandPool` 通过 `gameWorld.isRunning()` 判断是否处于在线游戏阶段。

### 只有主机产生的命令

`Sprite.update()` 只有在 `Config.IS_SERVER` 时才会调用 `TileManager.updateTileProgress()`。主机和客户端都会执行 `UpdateProgressCommand`，但该命令只由主机产生并广播，因此：

- 攻击/采集伤害由主机计算一次；
- 僵尸 AI 的探测/放弃目标只在主机决定；客户端通过广播的 `MoveCommand` 跟随，隐藏幸存者的目标清除也在各节点按相同的隐藏条件执行；
- 不会出现“两个玩家同时控制同一队单位导致双倍伤害”；
- `Building.progressUpdate()` 到达满值/零时，只有主机调用 `ScavengeSupplies()`；
- 主机的 `Tile.destroyTile()` 才会生成 `DestroyTileCommand`，客户端等待主机广播；
- 食物消耗、丧尸生成、建筑补货定时器、AI 重选目标和 `GameEndCommand` 都只在主机上触发。

其他由主机独占的自动行为包括 AI 目标和移动（通过带目标 UUID 的 `MoveCommand` 广播给所有节点）以及 `GameEndCommand`。

### 客户端产生的命令

- `MoveCommand`：包含单位 UUID、目标坐标和可选 `targetID`；
- `BarricadeCommand`：包含位置、类型、方向和 UUID；
- 聊天作弊触发的命令（前提是本地作弊已开启，并且主机接受）；
- 其他在 UI 上由玩家主动发起的命令。

客户端和服务端执行同一份 `MoveCommand`：设置目标的 `targetTile` 并按 A* 寻路。目标 UUID 会随命令到达主机，因此主机上对应单位也开始攻击/采集，攻击进度仍由主机产生。
- 如果目标是移动中的单位，主机每 400 ms 检查一次其位置，偏离当前目的地超过 8 px 时会重新发出 `MoveCommand`。客户端不自行追踪，只执行主机广播的命令，避免各节点选择不同路径。

### 服务端校验

- `BarricadeCommand` 在 `Config.IS_SERVER` 下检查：发送方角色必须是幸存者（如果命令由客户端发送）、幸存者队伍资源足够、所有占位格都是未阻挡的道路格。资源在通过校验后才扣除。
- 主机不校验所有其他玩家意图（例如目标是否合法、移动单位是否属于发送方）；本程序面向信任的局域网，不适合公开服务器。客户端被篡改时可能滥用该边界。
- 客户端使用 Java 序列化接收主机对象；由于不加密也不做身份认证，本协议没有安全防护。

## 结束与清理

- 主机在 `gameLoop` 中检测到 `winningTeam`（倒计时结束或没有存活幸存者）后创建并广播 `GameEndCommand`；按玩家角色显示对应胜方插画和 Victory/Defeat，双方都提供 Return to Menu 按钮。
- 主机或客户端离开游戏时，`NetworkManager.close()` 关闭大厅/游戏套接字、语音接收器、聊天组播套接字。主机的 `GameServer.shutdown()` 关闭每个客户端连接。
- 客户端游戏命令接收线程遇到连接关闭时，如果客户端仍在游戏中且未结束，会自动调用 `exitGameWorld()` 回到主菜单；若已经显示结算屏，则保留结算结果，由玩家点击按钮返回。
- 大厅监听线程遇到 EOF 时，客户端返回主菜单；主机主动关闭后客户端持久的等待线程不会无限空转。

## 聊天与语音

- 文字聊天使用独立的 `ChatManager` + `MulticastSocket`，与 TCP 协议无关；大厅和游戏各自创建/关闭一个 `ChatPanel`。`ChatPanel(false)` 用于单人作弊输入，不绑定端口。
- 语音使用 `VoiceChatManager`：主机在 3001 监听，客户端连接后双方用 `[4 字节长度][8 kHz 8-bit mono PCM]` 发送音频块；主机转发给其他客户端，客户端播放。不可用时按钮被禁用，异常不会终止进程。
- 语音和聊天都不参与游戏状态；即使不可用，游戏逻辑也不受影响。

## 调试建议

- 从仓库根目录分别启动两个 JVM，用日志中的 `PlayerName`/`GameBegin` 线索确认握手。
- 检查端口 3000/3001/3002 是否被占用，以及系统防火墙是否允许 Java 进出站。
- 若聊天不可用，检查网卡是否支持组播，及 `Config.CHAT_GROUP`/`CHAT_PORT` 是否被网络策略阻止。
- `Config.DEBUGMODE` 为真时会输出异常堆栈。
