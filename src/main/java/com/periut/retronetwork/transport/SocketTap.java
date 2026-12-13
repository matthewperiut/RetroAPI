package com.periut.retronetwork.transport;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Sits between Connection's 5 KB BufferedOutputStream and the socket, so the timing log can tell when a
 * packet's bytes really reached the socket (a flush, or the buffer filling), not just when they were
 * buffered. Pass-through otherwise.
 */
public final class SocketTap extends FilterOutputStream {

	private final Runnable onSocketWrite;

	public SocketTap(OutputStream out, Runnable onSocketWrite) {
		super(out);
		this.onSocketWrite = onSocketWrite;
	}

	@Override
	public void write(int b) throws IOException {
		this.out.write(b);
		this.onSocketWrite.run();
	}

	@Override
	public void write(byte[] b, int off, int len) throws IOException {
		this.out.write(b, off, len);
		this.onSocketWrite.run();
	}
}
