package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class ChatMessagePacket extends Packet {
	public String chatMessage;

	public ChatMessagePacket() {
	}

	public ChatMessagePacket(String chatMessage) {
		if (chatMessage.length() > 119) {
			chatMessage = chatMessage.substring(0, 119);
		}

		this.chatMessage = chatMessage;
	}

	@Override
	public void read(DataInputStream stream) {
		this.chatMessage = readString(stream, 119);
	}

	@Override
	public void write(DataOutputStream stream) {
		writeString(this.chatMessage, stream);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onChatMessage(this);
	}

	@Override
	public int size() {
		return this.chatMessage.length();
	}
}
