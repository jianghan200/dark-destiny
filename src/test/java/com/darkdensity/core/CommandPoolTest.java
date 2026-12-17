package com.darkdensity.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.darkdensity.command.Command;

class CommandPoolTest {

    @Test
    void commandsExecuteInFifoOrder() throws Exception {
        CommandPool pool = new CommandPool(null);
        List<String> order = new ArrayList<>();
        pool.addCommand((Command) () -> order.add("first"));
        pool.addCommand((Command) () -> order.add("second"));

        assertEquals(2, pool.getCommandPool().size());
        pool.execute();
        assertEquals(List.of("first", "second"), order);
        assertTrue(pool.getCommandPool().isEmpty());
    }

    @Test
    void initializationDrainsOnlyLocalQueue() throws Exception {
        CommandPool pool = new CommandPool(null);
        List<String> order = new ArrayList<>();
        pool.addCommand((Command) () -> order.add("init"));
        pool.executeInitialization();
        assertEquals(List.of("init"), order);
    }
}
