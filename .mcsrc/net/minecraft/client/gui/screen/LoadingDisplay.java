package net.minecraft.client.gui.screen;

public interface LoadingDisplay {
	void progressStartNoAbort(String title);

	void progressStage(String stage);

	void progressStagePercentage(int percentage);
}
