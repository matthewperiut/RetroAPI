package com.periut.retroapi.commands.test;

/**
 * Entry point for the offline test suite: {@code java -cp <classes> com.periut.retroapi.commands.test.TestRunner}.
 *
 * <p>Every suite registered here must run without a Minecraft classpath.
 */
public final class TestRunner {
    public static void main(final String[] args) throws Exception {
        BrigadierTest.run();
        TextTest.run();
        CommandTest.run();
        ClipboardTest.run();
        com.periut.retroapi.event.test.EventTest.run();
        com.periut.retroapi.event.test.FuelGateTest.run();
        com.periut.retroapi.parts.test.PartsTest.run();
        com.periut.retroapi.misc.test.MiscApiTest.run();
        com.periut.retroapi.registry.test.IdRemapTest.run();
        System.exit(Tests.report());
    }
}
