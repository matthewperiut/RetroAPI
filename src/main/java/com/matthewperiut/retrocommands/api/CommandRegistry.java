package com.matthewperiut.retrocommands.api;

import com.matthewperiut.retrocommands.util.RetroChatUtil;
import com.matthewperiut.retrocommands.util.SharedCommandSource;

/** Old-package {@link com.periut.retrocommands.api.CommandRegistry}. */
public class CommandRegistry {
    public static void add(Command command) {
        RetroChatUtil.commands.add(command); // forwards
    }

    /** Wraps an old-package command as a new one and registers it. */
    public static void forward(Command command) {
        com.periut.retrocommands.api.CommandRegistry.add(new com.periut.retrocommands.api.Command() {
            @Override
            public void command(com.periut.retrocommands.util.SharedCommandSource source, String[] parameters) {
                command.command(old(source), parameters);
            }

            @Override
            public String name() {
                return command.name();
            }

            @Override
            public String[] suggestion(com.periut.retrocommands.util.SharedCommandSource source, int parameterNum, String currentInput, String totalInput) {
                return command.suggestion(old(source), parameterNum, currentInput, totalInput);
            }

            @Override
            public void manual(com.periut.retrocommands.util.SharedCommandSource source) {
                command.manual(old(source));
            }

            @Override
            public boolean disableInSingleplayer() {
                return command.disableInSingleplayer();
            }

            @Override
            public boolean needsPermissions() {
                return command.needsPermissions();
            }
        });
    }

    private static SharedCommandSource old(com.periut.retrocommands.util.SharedCommandSource source) {
        return new SharedCommandSource(source.getSource());
    }
}
