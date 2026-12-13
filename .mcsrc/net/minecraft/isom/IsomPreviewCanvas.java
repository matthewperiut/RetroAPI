package net.minecraft.isom;

import java.awt.Canvas;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferStrategy;
import java.io.File;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.storage.AlphaWorldStorage;

@Environment(EnvType.CLIENT)
public class IsomPreviewCanvas extends Canvas implements KeyListener, MouseListener, MouseMotionListener, Runnable {
	private int frames = 0;
	private int scale = 2;
	private boolean renderDebugInfo = true;
	private World world;
	private File workingDir;
	private boolean running = true;
	private List<IsomRenderChunk> chunksToRender = Collections.synchronizedList(new LinkedList<>());
	private IsomRenderChunk[][] chunks = new IsomRenderChunk[64][64];
	private int offsetX;
	private int offsetZ;
	private int mouseX;
	private int mouseY;

	public File getWorkingDirectory() {
		if (this.workingDir == null) {
			this.workingDir = this.getWorkingDirectory("minecraft");
		}

		return this.workingDir;
	}

	public File getWorkingDirectory(String name) {
		String string2 = System.getProperty("user.home", ".");
		File file3;
		switch (getOs()) {
			case LINUX:
			case SOLARIS:
				file3 = new File(string2, '.' + name + '/');
				break;
			case WINDOWS:
				String string8 = System.getenv("APPDATA");
				if (string8 != null) {
					file3 = new File(string8, "." + name + '/');
				} else {
					file3 = new File(string2, '.' + name + '/');
				}
				break;
			case MACOS:
				file3 = new File(string2, "Library/Application Support/" + name);
				break;
			default:
				file3 = new File(string2, name + '/');
		}

		if (!file3.exists() && !file3.mkdirs()) {
			throw new RuntimeException("The working directory could not be created: " + file3);
		} else {
			return file3;
		}
	}

	private static OS getOs() {
		String string = System.getProperty("os.name").toLowerCase();
		if (string.contains("win")) {
			return OS.WINDOWS;
		} else if (string.contains("mac")) {
			return OS.MACOS;
		} else if (string.contains("solaris")) {
			return OS.SOLARIS;
		} else if (string.contains("sunos")) {
			return OS.SOLARIS;
		} else if (string.contains("linux")) {
			return OS.LINUX;
		} else {
			return string.contains("unix") ? OS.LINUX : OS.UNKNOWN;
		}
	}

	public IsomPreviewCanvas() {
		this.workingDir = this.getWorkingDirectory();

		for (int i = 0; i < 64; i++) {
			for (int j = 0; j < 64; j++) {
				this.chunks[i][j] = new IsomRenderChunk(null, i, j);
			}
		}

		this.addMouseListener(this);
		this.addMouseMotionListener(this);
		this.addKeyListener(this);
		this.setFocusable(true);
		this.requestFocus();
		this.setBackground(Color.red);
	}

	public void openWorld(String saveName) {
		this.offsetX = this.offsetZ = 0;
		this.world = new World(new AlphaWorldStorage(new File(this.workingDir, "saves"), saveName, false), saveName, new Random().nextLong());
		this.world.ambientDarkness = 0;
		synchronized (this.chunksToRender) {
			this.chunksToRender.clear();

			for (int i = 0; i < 64; i++) {
				for (int k = 0; k < 64; k++) {
					this.chunks[i][k].init(this.world, i, k);
				}
			}
		}
	}

	private void setAmbientDarkness(int ambientDarkness) {
		synchronized (this.chunksToRender) {
			this.world.ambientDarkness = ambientDarkness;
			this.chunksToRender.clear();

			for (int i = 0; i < 64; i++) {
				for (int k = 0; k < 64; k++) {
					this.chunks[i][k].init(this.world, i, k);
				}
			}
		}
	}

	public void start() {
		(new Thread() {
			@Override
			public void run() {
				while (IsomPreviewCanvas.this.running) {
					IsomPreviewCanvas.this.update();

					try {
						Thread.sleep(1L);
					} catch (Exception exception) {
					}
				}
			}
		}).start();

		for (int i = 0; i < 8; i++) {
			new Thread(this).start();
		}
	}

	public void stop() {
		this.running = false;
	}

	private IsomRenderChunk getChunk(int x, int y) {
		int i = x & 63;
		int j = y & 63;
		IsomRenderChunk isomRenderChunk = this.chunks[i][j];
		if (isomRenderChunk.chunkX == x && isomRenderChunk.chunkZ == y) {
			return isomRenderChunk;
		}

		synchronized (this.chunksToRender) {
			this.chunksToRender.remove(isomRenderChunk);
		}

		isomRenderChunk.init(x, y);
		return isomRenderChunk;
	}

	@Override
	public void run() {
		IsomChunkRenderer isomChunkRenderer = new IsomChunkRenderer();

		while (this.running) {
			Object object2 = null;
			synchronized (this.chunksToRender) {
				if (this.chunksToRender.size() > 0) {
					object2 = this.chunksToRender.remove(0);
				}
			}

			if (object2 != null) {
				if (this.frames - ((IsomRenderChunk)object2).lastVisible < 2) {
					isomChunkRenderer.render((IsomRenderChunk)object2);
					this.repaint();
				} else {
					((IsomRenderChunk)object2).toBeRendered = false;
				}
			}

			try {
				Thread.sleep(2L);
			} catch (InterruptedException interruptedException) {
				interruptedException.printStackTrace();
			}
		}
	}

	@Override
	public void update(Graphics graphics) {
	}

	@Override
	public void paint(Graphics graphics) {
	}

	public void update() {
		BufferStrategy bufferStrategy = this.getBufferStrategy();
		if (bufferStrategy == null) {
			this.createBufferStrategy(2);
		} else {
			this.render((Graphics2D)bufferStrategy.getDrawGraphics());
			bufferStrategy.show();
		}
	}

	public void render(Graphics2D graphics) {
		this.frames++;
		AffineTransform affineTransform = graphics.getTransform();
		graphics.setClip(0, 0, this.getWidth(), this.getHeight());
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.translate(this.getWidth() / 2, this.getHeight() / 2);
		graphics.scale(this.scale, this.scale);
		graphics.translate(this.offsetX, this.offsetZ);
		if (this.world != null) {
			Vec3i vec3i = this.world.getSpawnPos();
			graphics.translate(-(vec3i.x + vec3i.z), -(-vec3i.x + vec3i.z) + 64);
		}

		Rectangle rectangle = graphics.getClipBounds();
		graphics.setColor(new Color(-15724512));
		graphics.fillRect(rectangle.x, rectangle.y, rectangle.width, rectangle.height);
		int i = 16;
		int j = 3;
		int k = rectangle.x / i / 2 - 2 - j;
		int l = (rectangle.x + rectangle.width) / i / 2 + 1 + j;
		int m = rectangle.y / i - 1 - j * 2;
		int n = (rectangle.y + rectangle.height + 16 + 128) / i + 1 + j * 2;

		for (int o = m; o <= n; o++) {
			for (int p = k; p <= l; p++) {
				int q = p - (o >> 1);
				int r = p + (o + 1 >> 1);
				IsomRenderChunk isomRenderChunk = this.getChunk(q, r);
				isomRenderChunk.lastVisible = this.frames;
				if (!isomRenderChunk.rendered) {
					if (!isomRenderChunk.toBeRendered) {
						isomRenderChunk.toBeRendered = true;
						this.chunksToRender.add(isomRenderChunk);
					}
				} else {
					isomRenderChunk.toBeRendered = false;
					if (!isomRenderChunk.empty) {
						int s = p * i * 2 + (o & 1) * i;
						int t = o * i - 128 - 16;
						graphics.drawImage(isomRenderChunk.image, s, t, null);
					}
				}
			}
		}

		if (this.renderDebugInfo) {
			graphics.setTransform(affineTransform);
			int var18 = this.getHeight() - 32 - 4;
			graphics.setColor(new Color(Integer.MIN_VALUE, true));
			graphics.fillRect(4, this.getHeight() - 32 - 4, this.getWidth() - 8, 32);
			graphics.setColor(Color.WHITE);
			String string = "F1 - F5: load levels   |   0-9: Set time of day   |   Space: return to spawn   |   Double click: zoom   |   Escape: hide this text";
			graphics.drawString(string, this.getWidth() / 2 - graphics.getFontMetrics().stringWidth(string) / 2, var18 + 20);
		}

		graphics.dispose();
	}

	@Override
	public void mouseDragged(MouseEvent mouseEvent) {
		int i = mouseEvent.getX() / this.scale;
		int j = mouseEvent.getY() / this.scale;
		this.offsetX = this.offsetX + (i - this.mouseX);
		this.offsetZ = this.offsetZ + (j - this.mouseY);
		this.mouseX = i;
		this.mouseY = j;
		this.repaint();
	}

	@Override
	public void mouseMoved(MouseEvent mouseEvent) {
	}

	@Override
	public void mouseClicked(MouseEvent mouseEvent) {
		if (mouseEvent.getClickCount() == 2) {
			this.scale = 3 - this.scale;
			this.repaint();
		}
	}

	@Override
	public void mouseEntered(MouseEvent mouseEvent) {
	}

	@Override
	public void mouseExited(MouseEvent mouseEvent) {
	}

	@Override
	public void mousePressed(MouseEvent mouseEvent) {
		int i = mouseEvent.getX() / this.scale;
		int j = mouseEvent.getY() / this.scale;
		this.mouseX = i;
		this.mouseY = j;
	}

	@Override
	public void mouseReleased(MouseEvent mouseEvent) {
	}

	@Override
	public void keyPressed(KeyEvent keyEvent) {
		if (keyEvent.getKeyCode() == 48) {
			this.setAmbientDarkness(11);
		}

		if (keyEvent.getKeyCode() == 49) {
			this.setAmbientDarkness(10);
		}

		if (keyEvent.getKeyCode() == 50) {
			this.setAmbientDarkness(9);
		}

		if (keyEvent.getKeyCode() == 51) {
			this.setAmbientDarkness(7);
		}

		if (keyEvent.getKeyCode() == 52) {
			this.setAmbientDarkness(6);
		}

		if (keyEvent.getKeyCode() == 53) {
			this.setAmbientDarkness(5);
		}

		if (keyEvent.getKeyCode() == 54) {
			this.setAmbientDarkness(3);
		}

		if (keyEvent.getKeyCode() == 55) {
			this.setAmbientDarkness(2);
		}

		if (keyEvent.getKeyCode() == 56) {
			this.setAmbientDarkness(1);
		}

		if (keyEvent.getKeyCode() == 57) {
			this.setAmbientDarkness(0);
		}

		if (keyEvent.getKeyCode() == 112) {
			this.openWorld("World1");
		}

		if (keyEvent.getKeyCode() == 113) {
			this.openWorld("World2");
		}

		if (keyEvent.getKeyCode() == 114) {
			this.openWorld("World3");
		}

		if (keyEvent.getKeyCode() == 115) {
			this.openWorld("World4");
		}

		if (keyEvent.getKeyCode() == 116) {
			this.openWorld("World5");
		}

		if (keyEvent.getKeyCode() == 32) {
			this.offsetX = this.offsetZ = 0;
		}

		if (keyEvent.getKeyCode() == 27) {
			this.renderDebugInfo = !this.renderDebugInfo;
		}

		this.repaint();
	}

	@Override
	public void keyReleased(KeyEvent keyEvent) {
	}

	@Override
	public void keyTyped(KeyEvent keyEvent) {
	}
}
