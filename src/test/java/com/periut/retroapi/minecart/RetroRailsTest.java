package com.periut.retroapi.minecart;

public final class RetroRailsTest {
	public static void main(String[] args) {
		int checks = 0;
		if (RetroRails.isRegistered(1234)) throw new AssertionError("unregistered id reported as rail");
		checks++;
		RetroRails.register(1234);
		if (!RetroRails.isRegistered(1234)) throw new AssertionError("registered id not a rail");
		checks++;
		if (RetroRails.isRegistered(1235)) throw new AssertionError("neighbour id leaked");
		checks++;
		System.out.println("RetroRailsTest: PASS (" + checks + " checks)");
	}
}
