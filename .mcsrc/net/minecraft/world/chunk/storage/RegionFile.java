package net.minecraft.world.chunk.storage;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

public class RegionFile {
	private static final byte[] BLOCK_BUFFER = new byte[4096];
	private final File file;
	private RandomAccessFile randomAccessFile;
	private final int[] chunkBlockInfo;
	private final int[] chunkSaveTimes;
	private ArrayList<Boolean> blockEmptyFlags;
	private int bytesWritten;
	private long lastModifiedTime = 0L;

	public RegionFile(File file) {
		this.chunkBlockInfo = new int[1024];
		this.chunkSaveTimes = new int[1024];
		this.file = file;
		this.println("REGION LOAD " + this.file);
		this.bytesWritten = 0;

		try {
			if (file.exists()) {
				this.lastModifiedTime = file.lastModified();
			}

			this.randomAccessFile = new RandomAccessFile(file, "rw");
			if (this.randomAccessFile.length() < 4096L) {
				for (int i = 0; i < 1024; i++) {
					this.randomAccessFile.writeInt(0);
				}

				for (int var7 = 0; var7 < 1024; var7++) {
					this.randomAccessFile.writeInt(0);
				}

				this.bytesWritten += 8192;
			}

			if ((this.randomAccessFile.length() & 4095L) != 0L) {
				for (int j = 0; j < (this.randomAccessFile.length() & 4095L); j++) {
					this.randomAccessFile.write(0);
				}
			}

			int k = (int)this.randomAccessFile.length() / 4096;
			this.blockEmptyFlags = new ArrayList<>(k);

			for (int l = 0; l < k; l++) {
				this.blockEmptyFlags.add(true);
			}

			this.blockEmptyFlags.set(0, false);
			this.blockEmptyFlags.set(1, false);
			this.randomAccessFile.seek(0L);

			for (int var10 = 0; var10 < 1024; var10++) {
				int m = this.randomAccessFile.readInt();
				this.chunkBlockInfo[var10] = m;
				if (m != 0 && (m >> 8) + (m & 0xFF) <= this.blockEmptyFlags.size()) {
					for (int o = 0; o < (m & 0xFF); o++) {
						this.blockEmptyFlags.set((m >> 8) + o, false);
					}
				}
			}

			for (int var11 = 0; var11 < 1024; var11++) {
				int n = this.randomAccessFile.readInt();
				this.chunkSaveTimes[var11] = n;
			}
		} catch (IOException iOException) {
			iOException.printStackTrace();
		}
	}

	public synchronized int resetBytesWritten() {
		int i = this.bytesWritten;
		this.bytesWritten = 0;
		return i;
	}

	private void print(String s) {
	}

	private void println(String s) {
		this.print(s + "\n");
	}

	private void print(String action, int chunkX, int chunkZ, String s) {
		this.print("REGION " + action + " " + this.file.getName() + "[" + chunkX + "," + chunkZ + "] = " + s);
	}

	private void print(String action, int chunkX, int chunkZ, int size, String s) {
		this.print("REGION " + action + " " + this.file.getName() + "[" + chunkX + "," + chunkZ + "] " + size + "B = " + s);
	}

	private void println(String action, int chunkX, int chunkZ, String s) {
		this.print(action, chunkX, chunkZ, s + "\n");
	}

	public synchronized DataInputStream getChunkInputStream(int chunkX, int chunkZ) {
		if (this.isOutsideRegion(chunkX, chunkZ)) {
			this.println("READ", chunkX, chunkZ, "out of bounds");
			return null;
		}

		try {
			int i = this.getChunkBlockInfo(chunkX, chunkZ);
			if (i == 0) {
				return null;
			} else {
				int j = i >> 8;
				int k = i & 0xFF;
				if (j + k > this.blockEmptyFlags.size()) {
					this.println("READ", chunkX, chunkZ, "invalid sector");
					return null;
				} else {
					this.randomAccessFile.seek(j * 4096);
					int l = this.randomAccessFile.readInt();
					if (l > 4096 * k) {
						this.println("READ", chunkX, chunkZ, "invalid length: " + l + " > 4096 * " + k);
						return null;
					} else {
						int m = this.randomAccessFile.readByte();
						if (m == 1) {
							byte[] bs = new byte[l - 1];
							this.randomAccessFile.read(bs);
							return new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(bs)));
						} else if (m == 2) {
							byte[] cs = new byte[l - 1];
							this.randomAccessFile.read(cs);
							return new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(cs)));
						} else {
							this.println("READ", chunkX, chunkZ, "unknown version " + m);
							return null;
						}
					}
				}
			}
		} catch (IOException iOException) {
			this.println("READ", chunkX, chunkZ, "exception");
			return null;
		}
	}

	public DataOutputStream getChunkOutputStream(int chunkX, int chunkZ) {
		return this.isOutsideRegion(chunkX, chunkZ) ? null : new DataOutputStream(new DeflaterOutputStream(new RegionFile.ChunkOutputStream(chunkX, chunkZ)));
	}

	protected synchronized void writeChunkData(int chunkX, int chunkZ, byte[] data, int size) {
		try {
			int i = this.getChunkBlockInfo(chunkX, chunkZ);
			int j = i >> 8;
			int k = i & 0xFF;
			int l = (size + 5) / 4096 + 1;
			if (l >= 256) {
				return;
			}

			if (j != 0 && k == l) {
				this.print("SAVE", chunkX, chunkZ, size, "rewrite");
				this.writeChunkData(j, data, size);
			} else {
				for (int m = 0; m < k; m++) {
					this.blockEmptyFlags.set(j + m, true);
				}

				int var15 = this.blockEmptyFlags.indexOf(true);
				int n = 0;
				if (var15 != -1) {
					for (int o = var15; o < this.blockEmptyFlags.size(); o++) {
						if (n != 0) {
							if (this.blockEmptyFlags.get(o)) {
								n++;
							} else {
								n = 0;
							}
						} else if (this.blockEmptyFlags.get(o)) {
							var15 = o;
							n = 1;
						}

						if (n >= l) {
							break;
						}
					}
				}

				if (n >= l) {
					this.print("SAVE", chunkX, chunkZ, size, "reuse");
					j = var15;
					this.writeChunkBlockInfo(chunkX, chunkZ, j << 8 | l);

					for (int p = 0; p < l; p++) {
						this.blockEmptyFlags.set(j + p, false);
					}

					this.writeChunkData(j, data, size);
				} else {
					this.print("SAVE", chunkX, chunkZ, size, "grow");
					this.randomAccessFile.seek(this.randomAccessFile.length());
					j = this.blockEmptyFlags.size();

					for (int q = 0; q < l; q++) {
						this.randomAccessFile.write(BLOCK_BUFFER);
						this.blockEmptyFlags.add(false);
					}

					this.bytesWritten += 4096 * l;
					this.writeChunkData(j, data, size);
					this.writeChunkBlockInfo(chunkX, chunkZ, j << 8 | l);
				}
			}

			this.writeChunkSaveTime(chunkX, chunkZ, (int)(System.currentTimeMillis() / 1000L));
		} catch (IOException iOException) {
			iOException.printStackTrace();
		}
	}

	private void writeChunkData(int blockOffset, byte[] data, int size) throws IOException {
		this.println(" " + blockOffset);
		this.randomAccessFile.seek(blockOffset * 4096);
		this.randomAccessFile.writeInt(size + 1);
		this.randomAccessFile.writeByte(2);
		this.randomAccessFile.write(data, 0, size);
	}

	private boolean isOutsideRegion(int chunkX, int chunkZ) {
		return chunkX < 0 || chunkX >= 32 || chunkZ < 0 || chunkZ >= 32;
	}

	private int getChunkBlockInfo(int chunkX, int chunkZ) {
		return this.chunkBlockInfo[chunkX + chunkZ * 32];
	}

	public boolean hasChunkData(int chunkX, int chunkZ) {
		return this.getChunkBlockInfo(chunkX, chunkZ) != 0;
	}

	private void writeChunkBlockInfo(int chunkX, int chunkZ, int blockInfo) throws IOException {
		this.chunkBlockInfo[chunkX + chunkZ * 32] = blockInfo;
		this.randomAccessFile.seek((chunkX + chunkZ * 32) * 4);
		this.randomAccessFile.writeInt(blockInfo);
	}

	private void writeChunkSaveTime(int chunkX, int chunkZ, int seconds) throws IOException {
		this.chunkSaveTimes[chunkX + chunkZ * 32] = seconds;
		this.randomAccessFile.seek(4096 + (chunkX + chunkZ * 32) * 4);
		this.randomAccessFile.writeInt(seconds);
	}

	public void close() throws IOException {
		this.randomAccessFile.close();
	}

	class ChunkOutputStream extends ByteArrayOutputStream {
		private int chunkX;
		private int chunkZ;

		public ChunkOutputStream(int chunkX, int chunkZ) {
			super(8096);
			this.chunkX = chunkX;
			this.chunkZ = chunkZ;
		}

		@Override
		public void close() {
			RegionFile.this.writeChunkData(this.chunkX, this.chunkZ, this.buf, this.count);
		}
	}
}
