package net.minecraft.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class RailBlock extends Block {
	private final boolean alwaysStraight;

	public static final boolean isRail(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y, z);
		return i == Block.RAIL.id || i == Block.POWERED_RAIL.id || i == Block.DETECTOR_RAIL.id;
	}

	public static final boolean isRail(int id) {
		return id == Block.RAIL.id || id == Block.POWERED_RAIL.id || id == Block.DETECTOR_RAIL.id;
	}

	protected RailBlock(int id, int textureId, boolean alwaysStraight) {
		super(id, textureId, Material.PISTON_BREAKABLE);
		this.alwaysStraight = (boolean)alwaysStraight;
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
	}

	public boolean isAlwaysStraight() {
		return this.alwaysStraight;
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public HitResult raycast(World world, int x, int y, int z, Vec3d startPos, Vec3d endPos) {
		this.updateBoundingBox(world, x, y, z);
		return super.raycast(world, x, y, z, startPos, endPos);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z);
		if (i >= 2 && i <= 5) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.625F, 1.0F);
		} else {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
		}
	}

	@Override
	public int getTexture(int side, int meta) {
		if (this.alwaysStraight) {
			if (this.id == Block.POWERED_RAIL.id && (meta & 8) == 0) {
				return this.textureId - 16;
			}
		} else if (meta >= 6) {
			return this.textureId - 16;
		}

		return this.textureId;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 9;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 1;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return world.shouldSuffocate(x, y - 1, z);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		if (!world.isRemote) {
			this.updateShape(world, x, y, z, true);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			int j = i;
			if (this.alwaysStraight) {
				j &= 7;
			}

			int k = 0;
			if (!world.shouldSuffocate(x, y - 1, z)) {
				k = 1;
			}

			if (j == 2 && !world.shouldSuffocate(x + 1, y, z)) {
				k = 1;
			}

			if (j == 3 && !world.shouldSuffocate(x - 1, y, z)) {
				k = 1;
			}

			if (j == 4 && !world.shouldSuffocate(x, y, z - 1)) {
				k = 1;
			}

			if (j == 5 && !world.shouldSuffocate(x, y, z + 1)) {
				k = 1;
			}

			if (k != 0) {
				this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
				world.setBlock(x, y, z, 0);
			} else if (this.id == Block.POWERED_RAIL.id) {
				int l = !world.isPowered(x, y, z) && !world.isPowered(x, y + 1, z) ? 0 : 1;
				int var11 = l != 0 || this.isPoweredByConnectedRails(world, x, y, z, i, true, 0) || this.isPoweredByConnectedRails(world, x, y, z, i, false, 0);
				int m = 0;
				if (var11 && (i & 8) == 0) {
					world.setBlockMeta(x, y, z, j | 8);
					m = 1;
				} else if (!var11 && (i & 8) != 0) {
					world.setBlockMeta(x, y, z, j);
					m = 1;
				}

				if (m != 0) {
					world.notifyNeighbors(x, y - 1, z, this.id);
					if (j == 2 || j == 3 || j == 4 || j == 5) {
						world.notifyNeighbors(x, y + 1, z, this.id);
					}
				}
			} else if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower() && !this.alwaysStraight && new RailBlock.RailNode(world, x, y, z).countConnections() == 3) {
				this.updateShape(world, x, y, z, false);
			}
		}
	}

	private void updateShape(World world, int x, int y, int z, boolean force) {
		if (!world.isRemote) {
			new RailBlock.RailNode(world, x, y, z).updateState(world.isPowered(x, y, z), (boolean)force);
		}
	}

	private boolean isPoweredByConnectedRails(World world, int x, int y, int z, int meta, boolean towardsNegative, int depth) {
		if (depth >= 8) {
			return false;
		}

		int i = meta & 7;
		int j = 1;
		switch (i) {
			case 0:
				if (towardsNegative) {
					z++;
				} else {
					z--;
				}
				break;
			case 1:
				if (towardsNegative) {
					x--;
				} else {
					x++;
				}
				break;
			case 2:
				if (towardsNegative) {
					x--;
				} else {
					x++;
					y++;
					j = 0;
				}

				i = 1;
				break;
			case 3:
				if (towardsNegative) {
					x--;
					y++;
					j = 0;
				} else {
					x++;
				}

				i = 1;
				break;
			case 4:
				if (towardsNegative) {
					z++;
				} else {
					z--;
					y++;
					j = 0;
				}

				i = 0;
				break;
			case 5:
				if (towardsNegative) {
					z++;
					y++;
					j = 0;
				} else {
					z--;
				}

				i = 0;
		}

		return this.isPoweredByRail(world, x, y, z, (boolean)towardsNegative, depth, i)
			? true
			: j != 0 && this.isPoweredByRail(world, x, y - 1, z, (boolean)towardsNegative, depth, i);
	}

	private boolean isPoweredByRail(World world, int x, int y, int z, boolean towardsNegative, int depth, int shape) {
		int i = world.getBlockId(x, y, z);
		if (i == Block.POWERED_RAIL.id) {
			int j = world.getBlockMeta(x, y, z);
			int k = j & 7;
			if (shape == 1 && (k == 0 || k == 4 || k == 5)) {
				return false;
			}

			if (shape == 0 && (k == 1 || k == 2 || k == 3)) {
				return false;
			}

			if ((j & 8) != 0) {
				if (!world.isPowered(x, y, z) && !world.isPowered(x, y + 1, z)) {
					return this.isPoweredByConnectedRails(world, x, y, z, j, (boolean)towardsNegative, depth + 1);
				}

				return true;
			}
		}

		return false;
	}

	@Override
	public int getPistonBehavior() {
		return 0;
	}

	public class RailNode {
		private World world;
		private int x;
		private int y;
		private int z;
		private final boolean alwaysStraight;
		private List<BlockPos> connections = new ArrayList<>();

		public RailNode(World world, int x, int y, int z) {
			this.world = world;
			this.x = x;
			this.y = y;
			this.z = z;
			int i = world.getBlockId(x, y, z);
			int j = world.getBlockMeta(x, y, z);
			if (((RailBlock)Block.BLOCKS[i]).alwaysStraight) {
				this.alwaysStraight = true;
				j &= -9;
			} else {
				this.alwaysStraight = false;
			}

			this.updateConnections(j);
		}

		private void updateConnections(int meta) {
			this.connections.clear();
			if (meta == 0) {
				this.connections.add(new BlockPos(this.x, this.y, this.z - 1));
				this.connections.add(new BlockPos(this.x, this.y, this.z + 1));
			} else if (meta == 1) {
				this.connections.add(new BlockPos(this.x - 1, this.y, this.z));
				this.connections.add(new BlockPos(this.x + 1, this.y, this.z));
			} else if (meta == 2) {
				this.connections.add(new BlockPos(this.x - 1, this.y, this.z));
				this.connections.add(new BlockPos(this.x + 1, this.y + 1, this.z));
			} else if (meta == 3) {
				this.connections.add(new BlockPos(this.x - 1, this.y + 1, this.z));
				this.connections.add(new BlockPos(this.x + 1, this.y, this.z));
			} else if (meta == 4) {
				this.connections.add(new BlockPos(this.x, this.y + 1, this.z - 1));
				this.connections.add(new BlockPos(this.x, this.y, this.z + 1));
			} else if (meta == 5) {
				this.connections.add(new BlockPos(this.x, this.y, this.z - 1));
				this.connections.add(new BlockPos(this.x, this.y + 1, this.z + 1));
			} else if (meta == 6) {
				this.connections.add(new BlockPos(this.x + 1, this.y, this.z));
				this.connections.add(new BlockPos(this.x, this.y, this.z + 1));
			} else if (meta == 7) {
				this.connections.add(new BlockPos(this.x - 1, this.y, this.z));
				this.connections.add(new BlockPos(this.x, this.y, this.z + 1));
			} else if (meta == 8) {
				this.connections.add(new BlockPos(this.x - 1, this.y, this.z));
				this.connections.add(new BlockPos(this.x, this.y, this.z - 1));
			} else if (meta == 9) {
				this.connections.add(new BlockPos(this.x + 1, this.y, this.z));
				this.connections.add(new BlockPos(this.x, this.y, this.z - 1));
			}
		}

		private void removeSoftConnections() {
			for (int i = 0; i < this.connections.size(); i++) {
				RailBlock.RailNode railNode = this.getNeighborRail(this.connections.get(i));
				if (railNode != null && railNode.connectsTo(this)) {
					this.connections.set(i, new BlockPos(railNode.x, railNode.y, railNode.z));
				} else {
					this.connections.remove(i--);
				}
			}
		}

		private boolean couldConnectTo(int x, int y, int z) {
			if (RailBlock.isRail(this.world, x, y, z)) {
				return true;
			} else {
				return RailBlock.isRail(this.world, x, y + 1, z) ? true : RailBlock.isRail(this.world, x, y - 1, z);
			}
		}

		private RailBlock.RailNode getNeighborRail(BlockPos pos) {
			if (RailBlock.isRail(this.world, pos.x, pos.y, pos.z)) {
				return RailBlock.this.new RailNode(this.world, pos.x, pos.y, pos.z);
			} else if (RailBlock.isRail(this.world, pos.x, pos.y + 1, pos.z)) {
				return RailBlock.this.new RailNode(this.world, pos.x, pos.y + 1, pos.z);
			} else {
				return RailBlock.isRail(this.world, pos.x, pos.y - 1, pos.z) ? RailBlock.this.new RailNode(this.world, pos.x, pos.y - 1, pos.z) : null;
			}
		}

		private boolean connectsTo(RailBlock.RailNode railNode) {
			for (int i = 0; i < this.connections.size(); i++) {
				BlockPos blockPos = this.connections.get(i);
				if (blockPos.x == railNode.x && blockPos.z == railNode.z) {
					return true;
				}
			}

			return false;
		}

		private boolean hasConnection(int x, int y, int z) {
			for (int i = 0; i < this.connections.size(); i++) {
				BlockPos blockPos = this.connections.get(i);
				if (blockPos.x == x && blockPos.z == z) {
					return true;
				}
			}

			return false;
		}

		private int countConnections() {
			int i = 0;
			if (this.couldConnectTo(this.x, this.y, this.z - 1)) {
				i++;
			}

			if (this.couldConnectTo(this.x, this.y, this.z + 1)) {
				i++;
			}

			if (this.couldConnectTo(this.x - 1, this.y, this.z)) {
				i++;
			}

			if (this.couldConnectTo(this.x + 1, this.y, this.z)) {
				i++;
			}

			return i;
		}

		private boolean canConnectTo(RailBlock.RailNode railNode) {
			if (this.connectsTo(railNode)) {
				return true;
			}

			if (this.connections.size() == 2) {
				return false;
			}

			if (this.connections.size() == 0) {
				return true;
			}

			BlockPos blockPos = this.connections.get(0);
			return railNode.y == this.y && blockPos.y == this.y ? true : true;
		}

		private void addConnection(RailBlock.RailNode railNode) {
			this.connections.add(new BlockPos(railNode.x, railNode.y, railNode.z));
			int i = this.hasConnection(this.x, this.y, this.z - 1);
			int j = this.hasConnection(this.x, this.y, this.z + 1);
			int k = this.hasConnection(this.x - 1, this.y, this.z);
			int l = this.hasConnection(this.x + 1, this.y, this.z);
			int m = -1;
			if (i != 0 || j != 0) {
				m = 0;
			}

			if (k != 0 || l != 0) {
				m = 1;
			}

			if (!this.alwaysStraight) {
				if (j != 0 && l != 0 && i == 0 && k == 0) {
					m = 6;
				}

				if (j != 0 && k != 0 && i == 0 && l == 0) {
					m = 7;
				}

				if (i != 0 && k != 0 && j == 0 && l == 0) {
					m = 8;
				}

				if (i != 0 && l != 0 && j == 0 && k == 0) {
					m = 9;
				}
			}

			if (m == 0) {
				if (RailBlock.isRail(this.world, this.x, this.y + 1, this.z - 1)) {
					m = 4;
				}

				if (RailBlock.isRail(this.world, this.x, this.y + 1, this.z + 1)) {
					m = 5;
				}
			}

			if (m == 1) {
				if (RailBlock.isRail(this.world, this.x + 1, this.y + 1, this.z)) {
					m = 2;
				}

				if (RailBlock.isRail(this.world, this.x - 1, this.y + 1, this.z)) {
					m = 3;
				}
			}

			if (m < 0) {
				m = 0;
			}

			int n = m;
			if (this.alwaysStraight) {
				n = this.world.getBlockMeta(this.x, this.y, this.z) & 8 | m;
			}

			this.world.setBlockMeta(this.x, this.y, this.z, n);
		}

		private boolean hasNeighborRail(int x, int y, int z) {
			RailBlock.RailNode railNode = this.getNeighborRail(new BlockPos(x, y, z));
			if (railNode == null) {
				return false;
			}

			railNode.removeSoftConnections();
			return railNode.canConnectTo(this);
		}

		public void updateState(boolean powered, boolean force) {
			int i = this.hasNeighborRail(this.x, this.y, this.z - 1);
			int j = this.hasNeighborRail(this.x, this.y, this.z + 1);
			int k = this.hasNeighborRail(this.x - 1, this.y, this.z);
			int l = this.hasNeighborRail(this.x + 1, this.y, this.z);
			int m = -1;
			if ((i != 0 || j != 0) && k == 0 && l == 0) {
				m = 0;
			}

			if ((k != 0 || l != 0) && i == 0 && j == 0) {
				m = 1;
			}

			if (!this.alwaysStraight) {
				if (j != 0 && l != 0 && i == 0 && k == 0) {
					m = 6;
				}

				if (j != 0 && k != 0 && i == 0 && l == 0) {
					m = 7;
				}

				if (i != 0 && k != 0 && j == 0 && l == 0) {
					m = 8;
				}

				if (i != 0 && l != 0 && j == 0 && k == 0) {
					m = 9;
				}
			}

			if (m == -1) {
				if (i != 0 || j != 0) {
					m = 0;
				}

				if (k != 0 || l != 0) {
					m = 1;
				}

				if (!this.alwaysStraight) {
					if (powered) {
						if (j != 0 && l != 0) {
							m = 6;
						}

						if (k != 0 && j != 0) {
							m = 7;
						}

						if (l != 0 && i != 0) {
							m = 9;
						}

						if (i != 0 && k != 0) {
							m = 8;
						}
					} else {
						if (i != 0 && k != 0) {
							m = 8;
						}

						if (l != 0 && i != 0) {
							m = 9;
						}

						if (k != 0 && j != 0) {
							m = 7;
						}

						if (j != 0 && l != 0) {
							m = 6;
						}
					}
				}
			}

			if (m == 0) {
				if (RailBlock.isRail(this.world, this.x, this.y + 1, this.z - 1)) {
					m = 4;
				}

				if (RailBlock.isRail(this.world, this.x, this.y + 1, this.z + 1)) {
					m = 5;
				}
			}

			if (m == 1) {
				if (RailBlock.isRail(this.world, this.x + 1, this.y + 1, this.z)) {
					m = 2;
				}

				if (RailBlock.isRail(this.world, this.x - 1, this.y + 1, this.z)) {
					m = 3;
				}
			}

			if (m < 0) {
				m = 0;
			}

			this.updateConnections(m);
			int n = m;
			if (this.alwaysStraight) {
				n = this.world.getBlockMeta(this.x, this.y, this.z) & 8 | m;
			}

			if (force || this.world.getBlockMeta(this.x, this.y, this.z) != n) {
				this.world.setBlockMeta(this.x, this.y, this.z, n);

				for (int o = 0; o < this.connections.size(); o++) {
					RailBlock.RailNode railNode = this.getNeighborRail(this.connections.get(o));
					if (railNode != null) {
						railNode.removeSoftConnections();
						if (railNode.canConnectTo(this)) {
							railNode.addConnection(this);
						}
					}
				}
			}
		}
	}
}
