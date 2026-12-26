package com.periut.retronetwork.sync.client;

import java.util.List;

/** Offline check: which slot updates a click still on its way makes outdated, until its answer. Run by `check`. */
public final class ClickPredictionsTest {
	public static void main(String[] args) {
		check(!ClickPredictions.outdated(5, 5, 2), "no click");

		ClickPredictions.clicked(5, (short) 1, List.of(2, 7));
		ClickPredictions.clicked(5, (short) 2, List.of(3));
		check(ClickPredictions.outdated(5, 5, 2) && ClickPredictions.outdated(5, 5, 3), "clicked slots");
		check(ClickPredictions.outdated(5, -1, -1), "cursor");
		check(!ClickPredictions.outdated(5, 5, 4), "untouched slot");
		check(!ClickPredictions.outdated(5, 0, 2), "other window's slot");
		check(!ClickPredictions.outdated(0, -1, -1), "cursor after the window closed");

		ClickPredictions.answered(5, (short) 1);
		check(!ClickPredictions.outdated(5, 5, 2), "first click answered");
		check(ClickPredictions.outdated(5, 5, 3) && ClickPredictions.outdated(5, -1, -1), "second still waiting");
		ClickPredictions.answered(4, (short) 2);
		check(ClickPredictions.outdated(5, 5, 3), "another window's answer");
		ClickPredictions.answered(5, (short) 2);
		check(!ClickPredictions.outdated(5, 5, 3) && !ClickPredictions.outdated(5, -1, -1), "all answered");

		// the action number is a short that wraps
		ClickPredictions.clicked(5, Short.MAX_VALUE, List.of(1));
		ClickPredictions.clicked(5, Short.MIN_VALUE, List.of(2));
		ClickPredictions.answered(5, Short.MAX_VALUE);
		check(!ClickPredictions.outdated(5, 5, 1) && ClickPredictions.outdated(5, 5, 2), "wrapped action");

		ClickPredictions.clicked(6, (short) 1, List.of(1));
		check(!ClickPredictions.outdated(5, 5, 2) && ClickPredictions.outdated(6, 6, 1), "new window");
		ClickPredictions.windowSent();
		check(!ClickPredictions.outdated(6, 6, 1), "whole window sent");
		System.out.println("ClickPredictionsTest: PASS");
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
