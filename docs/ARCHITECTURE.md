# 架构说明

本文档描述 Dark Destiny 在 2026 年维护后的运行结构。游戏构建使用 JDK 17，运行字节码兼容 Java 8，界面基于 Swing，不依赖游戏引擎；外部库只有 Gson（读取地图/建筑 JSON）和测试用的 JUnit Jupiter 6。

## 启动与主循环

`com.darkdensity.main.Main` 在系统属性中设置 macOS 应用名，然后通过 `SwingUtilities.invokeLater` 创建 `GameCore`。

`GameCore` 负责：

- 创建固定内容尺寸 1280×800 的主窗口；
- 提供静态 `showMainMenu()`，创建主菜单并启动/切换菜单音乐；
- 保留 `frame` 供各面板使用。

`GameWorld` 是 `JLayeredPane`，同时承担：

- 创建地图、单位管理器、命令池、焦点管理器、HUD 面板；
- 根据配置决定是否创建迷雾层 `ShadowPanel`；
- 在加载阶段初始化实体（`TileManager.init()` + 命令执行），显示加载动画；
- 加载完成后启动 10 ms 的 Swing Timer 主循环；
- 每帧先执行命令队列，再更新所有实体、摄像机、HUD；帧间隔由实际 wall-clock 时间计算，游戏逻辑不依赖固定渲染帧率。

游戏主循环状态（`GameState`）大致为 `INIT → READY → RUNNING → END`。`GameWorld.isRunning()` 控制玩家输入和命令广播。

## 地图、寻路与选中

- `GridMap` 从 `res/json/road.json` 载入道路格，每个格子对应一个 `Grid`。`Grid.block()`/`release()` 用于路障占位。
- 载入地图后一次性求出与幸存者起始区域连通的格子集合。随机刷怪、建筑最近道路点选择都限制在该集合，避免单位落在孤立小岛。
- `PathFinder` 使用 8 方向网格 A*，只走可通行道路格；斜向移动要求两个正交相邻格也可通行。代价为 10/14，启发式为 octile 距离；返回的是道路格中心坐标列表，必要时先吸附到最近可通行格。
- `TilePanel` 负责把模型直接画到屏幕：按地图坐标减去镜头偏移，跳过视口外实体。命中检测先找最上层的不透明像素；如果落空，再接受单位动画框内的点击；安全屋蓝色徽标有独立命中优先级。右键攻击会优先选择光标附近（8 px 容差）的敌方 `Sprite`，所以点击丧尸动画的透明边缘也能攻击；右键友军则视为移动。受损单位上方会绘制血条（色盲模式下使用天蓝/橙色）。
- `FocusManager` 保存当前选择，支持单击、框选、右键目标；它按 `Config.PLAYER_ROLE` 过滤可指挥单位，并把目标 tile 的 UUID 写入 `MoveCommand`。

## 单位与实体

`Tile` 是所有可交互实体的基类，包含位置、尺寸、图片、生命、防御、揭示范围、UUID 和角色。主要子类：

- `Sprite`：可移动单位基类。保存道路路径、目标 tile、移动速度、攻击力、动画和死亡状态。目标若为已隐蔽的幸存者会被立即清除；安全屋目标不会产生攻击/采集进度。`Survivor.isConcealed()` 依据其安全屋目标与建筑边框的距离判定，所有节点可仅凭同步的位置和 `MoveCommand` 推导。每 333 ms 在目标位置产生一次 `UpdateProgressCommand`（仅主机）。当目标是移动单位时，主机每 400 ms 检查目标位置，发现明显偏离则重发带目标 UUID 的 `MoveCommand`，让所有节点持续追赶而不是停在旧坐标。
- `Survivor`：幸存者基类；在“玩家控制丧尸/没有人类幸存者”时由 AI 更新：自卫并在空闲时采集资源建筑。继承出 `Survivor1`、`Survivor2` 两种初始属性。
- `Zombie`：丧尸基类；AI 每 1 秒重新选择探测范围内（默认 900 px，已追击目标放宽到 1300 px）最近的、未被隐藏的幸存者；超出范围会放弃目标。若所有道路被路障封死则攻击最近的路障。继承出 `Zombie1`。
- `Building`：建筑不进入道路网格，不阻挡通行，携带资源、采集进度（0–100，初始 50）并在采集后由主机安排 20–50 秒补货。`Building.progressUpdate()` 仅在主机执行 `ScavengeSupplies()`。固定的 10 座建筑（名称 `building_5` 等）是安全屋：它们没有资源、不参与采集/补货、不可摧毁。其蓝色房子徽标和隐藏幸存者的半透明渲染由 `MapForegroundPanel` 上方的 `ShelterMarkers` 绘制，以避免被不透明的前景地图遮住；命中检测仍使用同一几何。
- `Barricade`：占用多个道路格；放置时占位，销毁时释放。生命/升级阈值由最大生命和关卡决定；AI 丧尸在无路可走时会攻击路障。

实体之间没有 Swing 子组件关系。`TileManager` 用 UUID 映射保存 `buildings`、`barricades`、`survivors`、`zombies`，`getAllTile()` 的返回顺序就是绘制顺序（建筑、路障、幸存者、丧尸）。

## 命令系统

所有状态变化（移动、攻击/采集、创建、销毁、补货、资源消耗、游戏结束）都表示为 `Command`，经 `CommandFactory` 生成并进入 `CommandPool`。命令数据是简单的 `HashMap`，使用类名标识具体命令类。

- `CommandPool` 使用线程安全队列；游戏循环在 EDT 上批量取出并执行。
- 联机时，主机和客户端创建命令后会广播；接收线程只入队，不在网络线程上修改游戏状态。
- 加载阶段创建的初始化命令只进入本地队列，并由 `executeInitialization()` 执行，不会广播；其他节点用同一随机种子自行重建相同初始状态。
- 只有主机生成的指令会产生权威变化：AI 命令、`UpdateProgressCommand`、`DestroyTileCommand`、`ScavengeCommand`、`GenernateResourceCommand`、`ConsumeFoodCommand` 等都不会由客户端主动生成。客户端只发送玩家意图（带目标的 `MoveCommand`、`BarricadeCommand`、作弊命令等）。
- 普通玩家在客户端点击时，`FocusManager` 设置本地选择目标并广播带 `targetID` 的移动命令；主机收到后设置自己的目标并产生后续伤害/采集命令。
- `Sprite.update()` 中的攻击/采集进度生产被 `Config.IS_SERVER` 保护；主机是唯一的伤害生产者。

## 初始化确定性

联机同步依赖相同的初始世界，因此：

- 建筑 UUID 由建筑 ID 派生；
- 初始幸存者/丧尸 UUID 由名称派生；初始丧尸位置由主机发送的 `GAME_SEED` 驱动，候选点先按坐标排序；
- 初始建筑资源使用同一 `GAME_SEED` 的派生随机序列，建筑按 UUID 排序后依次生成；
- 地图主连通区域只计算一次；
- 主机在 `StartGameInfo` 中发送种子、模式、时间、难度、设置、玩家和角色；
- 客户端在加载时不广播初始化命令，并等待 `GameBegin` 后才运行游戏循环。

## 界面与资源

- 游戏默认开启全图视野，因此不创建 `ShadowPanel`；取消 `Vision → Full Map` 后才启用迷雾和昼夜明暗。游戏开始时会在左上角显示一条本地化的操作提示，20 秒后自动隐藏；游戏结束或退出时立即隐藏。
- 资源路径统一由 `ResourcePaths` 解析：先按当前工作目录的相对路径查找，找不到时再在运行中的 jar/class 文件所在目录及其上级目录里寻找 `res/`。`ImageLoader`、`Sound`、`MusicPlayer`、`Constant`、`TileManager`、`GridMap` 都通过它打开资源，因此 `target/darkdestiny.jar` 可以从仓库外的目录启动。启动时若仍找不到 `res/` 中的主菜单纹理，`Main` 会显示明确错误而不是留下空白界面。
- `GameWorld` 的层叠面板：地图 → `TilePanel` → 迷雾/前景地图 → `BuildPanel` → 加载层 → 功能栏/小地图/顶部状态栏/信息栏/聊天。
- `MapForegroundPanel` 只负责叠加带透明区域的街道贴图，必须保持非不透明，否则会在 Swing 合成时盖住地图。
- 顶栏 `TopMenuPanel` 显示倒计时和当前玩家队伍的资源；倒计时在 ≤0 时触发幸存者胜利。`MiniMapPanel` 绘制建筑/己方单位，默认不显示未揭示敌人。
- 主菜单、设置、大厅、单人设置面板等复用 `AbstractPanel` 的按钮/复选框/标签样式。聊天面板在大厅显示，单人模式仅用于本地作弊码输入（不创建组播套接字）。
- 语言通过 `Config.NLS_NAME` 运行时切换；`NLS` 及其子类提供所有字段。`LocalizationTest` 检查每个字段在所有语言中非空。

## 资源生命周期与重启

- 主菜单音乐使用可循环、可停止的 `MusicPlayer` 线程；游戏音效通过缓存解码后的 `Sound` 与守护线程 `SoundManager` 播放。
- 离开游戏时 `GameWorld.exitGameWorld()` 停止循环和音频线程、关闭聊天与联机、销毁子面板并回到主菜单。
- 全局道路图和 `GridMapManager.gridMap` 是静态共享的，进入新游戏会替换。旧的 3 秒死亡移除定时器会检查自己持有的网格是否仍是当前网格，避免误删新游戏的道路阻挡。
- 旧的移除/补货操作已经改为 Swing Timer 在 EDT 上调度，不再从后台线程直接改游戏对象。

## 扩展点

- 新单位：继承 `Sprite`/`Survivor`/`Zombie`，在 `Constant.TILE_PACKAGE` 对应类名后通过 `CreateCommand` 创建属性资源。
- 新命令：实现 `Command` 并继承 `CommandFactory`，把参数加入 `commandData`；如需要网络同步，遵循“客户端只发意图、主机产生权威结果”的边界。
- 新地图数据：替换 `res/json/road.json`、`buildings.json`、插图和 `Config` 中对应的资源路径。寻路和连通区域会自动适配道路数据。
