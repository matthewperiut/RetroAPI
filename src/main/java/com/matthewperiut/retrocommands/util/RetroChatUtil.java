package com.matthewperiut.retrocommands.util;

import com.matthewperiut.retrocommands.api.Command;
import com.matthewperiut.retrocommands.api.CommandRegistry;

import java.util.ArrayList;

/** Old mods add straight to {@link #commands}; each add is forwarded to RetroAPI's command tree. */
public class RetroChatUtil {
    public static ArrayList<Command> commands = new ArrayList<>() {
        @Override
        public boolean add(Command command) {
            CommandRegistry.forward(command);
            return super.add(command);
        }
    };

    public static void addDefaultCommands() {
    }

    public static void add(Command command) {
        commands.add(command);
    }
}
