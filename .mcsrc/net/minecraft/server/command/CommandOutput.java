package net.minecraft.server.command;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.ornithemc.osl.text.impl.MessageConsumerImpl;

@Environment(EnvType.SERVER)
public interface CommandOutput extends MessageConsumerImpl {
	void sendMessage(String message);

	String getName();
}
