package com.pandemic;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A 1000 x 1000 ruined city. Every block is a pure function of the world seed and its
 * position, so each chunk can be generated on its own.
 */
public class CityFeature extends Feature<NoneFeatureConfiguration> {
	private static final int REGION = 3072;
	private static final int SIZE = 1000;
	private static final int CELL = 48;
	private static final int LOTS = 20;
	private static final int BASE = 70;
	private static final int W = 30;

	private static final BlockState AIR = block("air");
	private static final BlockState ASPHALT = block("gray_concrete");
	private static final BlockState CRACK = block("blackstone");
	private static final BlockState LINE = block("yellow_concrete");
	private static final BlockState WHITE = block("white_concrete");
	private static final BlockState LIGHT = block("light_gray_concrete");
	private static final BlockState DARK = block("black_concrete");
	private static final BlockState RED = block("red_concrete");
	private static final BlockState BLUE = block("blue_concrete");
	private static final BlockState PAVE = block("smooth_stone");
	private static final BlockState MOSS = block("moss_block");
	private static final BlockState COBBLE = block("mossy_cobblestone");
	private static final BlockState RUBBLE = block("cobblestone");
	private static final BlockState GRAVEL = block("tuff");
	private static final BlockState STONE = block("stone");
	private static final BlockState BRICKS = block("bricks");
	private static final BlockState STONEBRICK = block("stone_bricks");
	private static final BlockState CRACKED = block("cracked_stone_bricks");
	private static final BlockState SANDSTONE = block("smooth_sandstone");
	private static final BlockState TERRA = block("terracotta");
	private static final BlockState QUARTZ = block("smooth_quartz");
	private static final BlockState ANDESITE = block("polished_andesite");
	private static final BlockState DEEP = block("deepslate_tiles");
	private static final BlockState GLASS = block("glass");
	private static final BlockState BLUEGLASS = block("light_blue_stained_glass");
	private static final BlockState GRAYGLASS = block("gray_stained_glass");
	private static final BlockState CYANGLASS = block("cyan_stained_glass");
	private static final BlockState BLACKGLASS = block("black_stained_glass");
	private static final BlockState IRON = block("iron_bars");
	private static final BlockState FENCE = block("oak_fence");
	private static final BlockState PLATE = block("oak_pressure_plate");
	private static final BlockState PLANKS = block("oak_planks");
	private static final BlockState SLAB = block("stone_brick_slab");
	private static final BlockState STAIRS = block("oak_stairs");
	private static final BlockState WOOL = block("red_wool");
	private static final BlockState PILLOW = block("white_wool");
	private static final BlockState BARREL = block("barrel");
	private static final BlockState BOOKS = block("bookshelf");
	private static final BlockState FURNACE = block("furnace");
	private static final BlockState CAULDRON = block("cauldron");
	private static final BlockState COMPOSTER = block("composter");
	private static final BlockState BREW = block("brewing_stand");
	private static final BlockState COBWEB = block("cobweb");
	private static final BlockState LANTERN = block("soul_lantern");
	private static final BlockState LADDER = block("ladder");
	private static final BlockState LOG = block("oak_log");
	private static final BlockState CHEST = block("chest");
	private static final String[] LOOT = {"food", "medical", "weapons", "tools", "valuables", "misc"};

	public CityFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	private static BlockState block(String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name)).defaultBlockState();
	}

	private static long hash(long... values) {
		long h = 0x9E3779B97F4A7C15L;
		for (long v : values) {
			h ^= v + 0x632BE59BD9B4E019L + (h << 6) + (h >>> 2);
			h *= 0xBF58476D1CE4E5B9L;
			h ^= h >>> 29;
		}
		return h;
	}

	private static int rand(int bound, long... values) {
		return (int) Math.floorMod(hash(values) >>> 8, (long) bound);
	}

	/** Centre of the city belonging to a region. The first one is always near spawn. */
	private static int[] center(long seed, int rx, int rz) {
		if (rx == 0 && rz == 0) return new int[] {700, 0};
		return new int[] {rx * REGION + rand(1800, seed, rx, rz, 1) - 900, rz * REGION + rand(1800, seed, rx, rz, 2) - 900};
	}

	public static String describeNearest(long seed, int x, int z) {
		int rx = Math.floorDiv(x + REGION / 2, REGION);
		int rz = Math.floorDiv(z + REGION / 2, REGION);
		int[] best = null;
		double distance = Double.MAX_VALUE;
		for (int i = -1; i <= 1; i++) {
			for (int j = -1; j <= 1; j++) {
				int[] c = center(seed, rx + i, rz + j);
				double d = Math.hypot(c[0] - x, c[1] - z);
				if (d < distance) {
					distance = d;
					best = c;
				}
			}
		}
		return "Thành phố gần nhất: X " + best[0] + ", Z " + best[1] + " (cách " + (int) distance + " ô). Thử: /tp @s "
				+ best[0] + " 318 " + best[1];
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		long seed = level.getSeed();
		int startX = context.origin().getX() & ~15;
		int startZ = context.origin().getZ() & ~15;
		int rx = Math.floorDiv(startX + 8 + REGION / 2, REGION);
		int rz = Math.floorDiv(startZ + 8 + REGION / 2, REGION);
		int[] c = center(seed, rx, rz);
		int minX = c[0] - SIZE / 2;
		int minZ = c[1] - SIZE / 2;
		if (startX + 15 < minX || startX >= minX + SIZE || startZ + 15 < minZ || startZ >= minZ + SIZE) return false;

		long city = hash(seed, rx, rz);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		// Columns belonging to one of the mod's structures are left untouched.
		List<BoundingBox> keep = new ArrayList<>();
		ChunkAccess chunk = level.getChunk(startX >> 4, startZ >> 4);
		for (var entry : chunk.getAllReferences().entrySet()) {
			Structure structure = entry.getKey();
			Identifier name = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure);
			if (name == null || !name.getNamespace().equals("pandemic")) continue;
			for (long reference : entry.getValue()) {
				StructureStart start = level.getChunk((int) reference, (int) (reference >>> 32), ChunkStatus.STRUCTURE_STARTS)
						.getStartForStructure(structure);
				if (start != null && start.isValid()) keep.add(start.getBoundingBox());
			}
		}

		for (int x = startX; x < startX + 16; x++) {
			for (int z = startZ; z < startZ + 16; z++) {
				int dx = x - minX;
				int dz = z - minZ;
				if (dx < 0 || dz < 0 || dx >= SIZE || dz >= SIZE) continue;
				boolean occupied = false;
				for (BoundingBox box : keep) {
					occupied |= x >= box.minX() - 4 && x <= box.maxX() + 4 && z >= box.minZ() - 4 && z <= box.maxZ() + 4;
				}
				if (!occupied) column(level, pos, city, x, z, dx, dz);
			}
		}
		return true;
	}

	private void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, long city, int x, int z, int dx, int dz) {
		// Flatten: clear everything above street level and fill the hollows below it.
		int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
		for (int y = BASE + 1; y <= Math.min(318, surface + 8); y++) {
			pos.set(x, y, z);
			if (!level.getBlockState(pos).isAir()) level.setBlock(pos, AIR, 2);
		}
		for (int y = BASE - 1; y > BASE - 40; y--) {
			pos.set(x, y, z);
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && state.getFluidState().isEmpty()) break;
			level.setBlock(pos, STONE, 2);
		}

		int i = dx / CELL;
		int j = dz / CELL;
		int u = dx % CELL;
		int v = dz % CELL;
		boolean road = u < 10 || v < 10 || i >= LOTS || j >= LOTS;
		BlockState ground = road ? (rand(14, city, x, z) == 0 ? CRACK : ASPHALT)
				: (rand(9, city, x, z, 3) == 0 ? MOSS : PAVE);
		if (road && ((u == 4 && v % 6 < 3) || (v == 4 && u % 6 < 3))) ground = LINE;
		if (road && ((u < 10 && v >= 11 && v <= 14 && u % 2 == 1) || (v < 10 && u >= 11 && u <= 14 && v % 2 == 1))) ground = WHITE;
		pos.set(x, BASE, z);
		level.setBlock(pos, ground, 2);

		for (int y = 1; y <= 244; y++) {
			BlockState state = null;
			int lootType = -1;
			// Own lot first, then lots to the west whose towers lean or have fallen this way.
			for (int back = 0; back <= 2 && state == null; back++) {
				int li = i - back;
				if (li < 0 || li >= LOTS || j >= LOTS) continue;
				Lot lot = lot(city, li, j);
				state = sample(lot, u + back * CELL, y, v);
				if (state == CHEST) lootType = lot.loot(y);
			}
			if (state == null && road) state = street(city, x, y, z, u, v);
			if (state == null || state == AIR) continue;
			pos.set(x, BASE + y, z);
			level.setBlock(pos, state, 2);
			if (state == CHEST && level.getBlockEntity(pos) instanceof RandomizableContainer container) {
				String table = "chests/" + LOOT[lootType < 0 ? 5 : lootType];
				container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("pandemic", table)));
				container.setLootTableSeed(hash(city, x, y, z));
			}
		}
	}

	private BlockState street(long city, int x, int y, int z, int u, int v) {
		// Street lamps.
		boolean post = (u == 9 && v % 16 == 12) || (v == 9 && u % 16 == 12);
		if (post) {
			if (y <= 6) return IRON;
			if (y == 7) return PAVE;
			if (y == 8 && rand(3, city, x, z, 4) != 0) return LANTERN;
			return null;
		}
		// Abandoned cars in 6 x 3 slots along the streets.
		if (y <= 3 && u >= 5 && u <= 7 && v >= 16) {
			int slot = Math.floorDiv(z, 14);
			int along = Math.floorMod(z, 14);
			if (rand(3, city, x - u, slot, 5) == 0 && along < 6) {
				BlockState[] paints = {RED, BLUE, WHITE, LINE, LIGHT};
				BlockState paint = paints[rand(5, city, x - u, slot, 6)];
				if (y == 1) return u != 6 && (along == 0 || along == 5) ? CRACK : paint;
				if (along == 0 || along == 5) return null;
				return y == 2 ? (rand(4, city, x, z, 7) == 0 ? COBWEB : GLASS) : paint;
			}
		}
		int roll = rand(100, city, x, y, z);
		if (y == 1 && roll < 2) return SLAB;
		if (y == 1 && roll < 3) return RUBBLE;
		return null;
	}

	/** Everything about one building, derived from its lot. */
	private record Lot(long id, int style, int height, int fate) {
		int loot(int y) {
			return switch (style) {
				case 8 -> 1;
				case 16 -> 2;
				case 9 -> (y / 5) % 2 == 0 ? 0 : 5;
				case 2, 6, 14 -> rand(3, id, y) == 0 ? 5 : 0;
				case 15, 17 -> 3;
				default -> rand(12, id, y) == 0 ? 4 : rand(2, id, y, 1) == 0 ? 5 : rand(4, id, y, 2);
			};
		}
	}

	private static Lot lot(long city, int i, int j) {
		long id = hash(city, i, j, 77);
		double fromCentre = Math.hypot(i - 9.5, j - 9.5) / 10.0;
		int tallest = fromCentre < 0.35 ? 240 : fromCentre < 0.7 ? 140 : 60;
		int roll = rand(100, id, 1);
		int style;
		if (fromCentre < 0.35) style = roll < 85 ? roll % 8 : 11;
		else style = roll < 55 ? roll % 10 : 10 + (roll % 9);
		int height = 30 + rand(tallest - 29, id, 2);
		// Some towers reach right up into the clouds.
		if (fromCentre < 0.35 && rand(5, id, 3) == 0) height = 200 + rand(41, id, 4);
		int fateRoll = rand(100, id, 5);
		// 0 standing, 1 broken top, 2 leaning, 3 toppled
		int fate = style >= 10 ? 0 : fateRoll < 50 ? 0 : fateRoll < 78 ? 1 : fateRoll < 90 && height <= 150 ? 2 : fateRoll < 97 ? 3 : 1;
		if (style == 9) {
			height = 15 + 5 * rand(3, id, 6);
			fate = 0;
		}
		return new Lot(id, style, height, fate);
	}

	private BlockState sample(Lot lot, int u, int y, int v) {
		int x = u - 14;
		int z = v - 14;
		if (lot.style() >= 10) return y <= 60 ? special(lot, x, y, z) : null;
		if (lot.fate() == 2) {
			return y > lot.height() ? null : tower(lot, x - (int) (y * 0.18), y, z);
		}
		if (lot.fate() == 3) {
			int stump = 10 + rand(10, lot.id(), 8);
			if (x >= 0 && x < W) return y <= stump - rand(7, lot.id(), x / 3, z / 3) ? tower(lot, x, y, z) : null;
			// The rest of the tower lies across the street, floors now standing on edge.
			int along = x - W - 3;
			int length = Math.min(lot.height(), 66);
			if (along < 0 || along >= length || y > 22) return null;
			if (rand(100, lot.id(), along / 4, y / 4, z / 4) < 18) return y <= 2 ? RUBBLE : null;
			return tower(lot, y + 3, along + 1, z);
		}
		int top = lot.height();
		if (lot.fate() == 1) top -= rand(22, lot.id(), Math.floorDiv(x, 4), Math.floorDiv(z, 4));
		if (y > top) {
			// Roof furniture on intact towers.
			if (lot.fate() == 0 && y <= lot.height() + 14 && x == 15 && z == 15) return IRON;
			return null;
		}
		return tower(lot, x, y, z);
	}

	private BlockState tower(Lot lot, int x, int y, int z) {
		if (x < 0 || z < 0 || x >= W || z >= W) return null;
		int style = lot.style();
		long id = lot.id();
		// Setbacks make the silhouettes differ.
		int inset = 0;
		if (style == 1) inset = Math.min(9, 3 * (y * 4 / Math.max(1, lot.height())));
		if (style == 3 && y > lot.height() * 2 / 3) inset = 4;
		if (style == 6 && y > 20) inset = 5;
		int lo = inset;
		int hi = W - 1 - inset;
		boolean inside = x >= lo && z >= lo && x <= hi && z <= hi;
		boolean edge = x == lo || z == lo || x == hi || z == hi;
		if (style == 4) {
			double r = Math.hypot(x - 14.5, z - 14.5);
			inside = r <= 14.5;
			edge = r > 13.3;
		}
		int ly = (y - 1) % 5;
		int floor = (y - 1) / 5;
		if (style == 7) {
			// Twin towers joined by sky bridges.
			boolean west = x <= 11;
			boolean east = x >= 18;
			if (!west && !east) {
				if (floor % 9 != 6 || z < 12 || z > 17) return null;
				if (ly == 4 || ly == 0 && floor > 0) return ANDESITE;
				return z == 12 || z == 17 ? GLASS : null;
			}
			edge = x == 0 || x == 11 || x == 18 || x == W - 1 || z == 0 || z == W - 1;
			inside = true;
		}
		if (!inside) return null;

		// Central ladder shaft.
		if (x == (style == 7 ? 5 : 14) && z == 15) return ANDESITE;
		if (x == (style == 7 ? 5 : 14) && z == 14) return LADDER;
		if (style == 7 && x == 24 && z == 15) return ANDESITE;
		if (style == 7 && x == 24 && z == 14) return LADDER;

		// Holes blown through the structure.
		if (y > 6 && rand(100, id, x / 5, y / 6, z / 5) < 5) return null;

		if (ly == 4) return edge ? trim(style) : (rand(30, id, x, y, z) == 0 ? null : floorBlock(style));
		if (edge) return wall(style, id, x, y, z, ly);
		return interior(lot, x, y, z, ly, floor);
	}

	private static BlockState trim(int style) {
		return switch (style) {
			case 0, 8 -> WHITE;
			case 1 -> SANDSTONE;
			case 2 -> STONEBRICK;
			case 4 -> ANDESITE;
			case 5 -> DEEP;
			case 6 -> TERRA;
			default -> LIGHT;
		};
	}

	private static BlockState floorBlock(int style) {
		return style == 2 || style == 6 ? PLANKS : PAVE;
	}

	private BlockState wall(int style, long id, int x, int y, int z, int ly) {
		if (y <= 3 && ((x >= 13 && x <= 16) || (z >= 13 && z <= 16))) return null;
		int along = (x == 0 || x == W - 1) ? z : x;
		boolean pillar = along % 5 == 0 || along == W - 1;
		boolean broken = rand(100, id, x, y, z) < 16;
		BlockState solid;
		BlockState window = null;
		switch (style) {
			case 0, 7 -> {
				solid = pillar ? WHITE : null;
				window = BLUEGLASS;
			}
			case 1 -> {
				solid = pillar || ly == 0 ? STONEBRICK : null;
				window = GRAYGLASS;
			}
			case 2 -> {
				solid = pillar || ly == 0 || ly == 3 ? BRICKS : null;
				window = GLASS;
			}
			case 3 -> {
				solid = ly <= 1 ? LIGHT : null;
				window = GRAYGLASS;
			}
			case 4 -> {
				solid = (x + z) % 7 == 0 ? ANDESITE : null;
				window = CYANGLASS;
			}
			case 5 -> {
				solid = pillar ? DARK : null;
				window = BLACKGLASS;
			}
			case 6 -> {
				solid = pillar || ly == 0 || ly == 3 ? SANDSTONE : null;
				window = GLASS;
			}
			case 8 -> {
				// A red cross on the front of the hospital.
				boolean cross = z == 0 && y >= 12 && y <= 24 && ((x >= 13 && x <= 16) || (y >= 16 && y <= 20 && x >= 9 && x <= 20));
				if (cross) return RED;
				solid = pillar || ly == 0 || ly == 3 ? QUARTZ : null;
				window = GLASS;
			}
			default -> {
				solid = ly == 3 || pillar ? (y > 10 ? RED : LIGHT) : null;
				window = GLASS;
			}
		}
		if (solid != null) return rand(14, id, x, y, z, 9) == 0 ? (y < 8 ? COBBLE : CRACKED) : solid;
		return broken ? null : window;
	}

	private BlockState interior(Lot lot, int x, int y, int z, int ly, int floor) {
		long id = lot.id();
		if (ly == 0) {
			if ((x == 2 && z == 2) || (x == 27 && z == 27) || (x == 7 && z == 22)) {
				return rand(100, id, x, floor, z) < 32 ? CHEST : BARREL;
			}
		}
		if (ly == 3 && rand(40, id, x, y, z) == 0) return COBWEB;
		if (ly == 0 && rand(45, id, x, y, z, 2) == 0) return SLAB;
		// Room walls with doorways.
		if (lot.style() != 9 && (z == 10 || z == 20)) {
			boolean door = ly < 3 && (x % 9 == 4 || x % 9 == 5);
			return door || rand(20, id, x, y, z, 3) == 0 ? null : (lot.style() == 2 || lot.style() == 6 ? PLANKS : WHITE);
		}
		int gx = x % 6;
		int gz = z % 6;
		switch (lot.style()) {
			case 2, 6 -> {
				// Homes: beds, tables, kitchens.
				if (ly == 0 && (z == 3 || z == 4) && (gx == 2 || gx == 3)) return z == 3 ? PILLOW : WOOL;
				if (ly <= 2 && z == 1 && gx == 5) return BOOKS;
				if (z == 15 && gx == 3) return ly == 0 ? FENCE : ly == 1 ? PLATE : null;
				if (ly == 0 && z == 15 && gx == 2) return STAIRS;
				if (ly == 0 && z == 28) return gx == 1 ? FURNACE : gx == 2 ? CAULDRON : gx == 3 ? BARREL : null;
			}
			case 8 -> {
				if (ly == 0 && gx == 2 && (gz == 2 || gz == 3)) return SLAB;
				if (ly <= 1 && gx == 3 && gz == 2) return IRON;
				if (ly == 0 && x == 20 && z == 15) return BREW;
			}
			case 9 -> {
				if (gx == 3 && z > 4 && z < 25) return ly == 0 ? (rand(2, id, x, z) == 0 ? BARREL : COMPOSTER) : ly == 1 ? FENCE : ly == 2 ? SLAB : null;
			}
			default -> {
				// Offices: desks, screens, chairs, shelves.
				if (ly == 0 && gx == 2 && gz == 3) return SLAB;
				if (gx == 3 && gz == 3) return ly == 0 ? BARREL : ly == 1 && rand(3, id, x, y, z) != 0 ? DARK : null;
				if (ly == 0 && gx == 2 && gz == 4) return STAIRS;
				if (ly <= 2 && x == 28 && gz == 1) return BOOKS;
			}
		}
		if (ly == 0 && x == 12 && z == 12 && rand(3, id, floor) == 0) return LANTERN;
		return null;
	}

	/** Low buildings and open places. x and z are relative to the lot footprint. */
	private BlockState special(Lot lot, int x, int y, int z) {
		if (x < 0 || z < 0 || x >= W || z >= W) return null;
		long id = lot.id();
		double r = Math.hypot(x - 14.5, z - 14.5);
		switch (lot.style()) {
			case 10 -> {
				// Overgrown park with a dry fountain.
				boolean trunk = (x == 5 || x == 24) && (z == 5 || z == 24);
				if (trunk && y <= 7) return LOG;
				if (y >= 6 && y <= 9 && Math.min(Math.abs(x - 5), Math.abs(x - 24)) + Math.min(Math.abs(z - 5), Math.abs(z - 24)) + Math.abs(y - 7) <= 4) {
					return rand(5, id, x, y, z) == 0 ? COBWEB : MOSS;
				}
				if (y == 1 && r > 5 && r < 6.5) return STONEBRICK;
				if (y <= 5 && r < 1.5) return COBBLE;
				if (y == 1 && rand(9, id, x, z) == 0) return MOSS;
			}
			case 11 -> {
				// Plaza with a broken monument.
				if (y <= 2 && r < 9 - y * 2) return QUARTZ;
				if (r < 2.6 && y <= 40 - (int) (r * 3) - rand(6, id, x, z)) return SANDSTONE;
				if (y == 1 && r > 11 && r < 12) return STAIRS;
			}
			case 12 -> {
				// Cathedral.
				boolean tower = x >= 10 && x <= 19 && z <= 8;
				if (tower) {
					if (y <= 36) return x == 10 || x == 19 || z == 0 || z == 8 ? (y % 9 > 4 && (x + z) % 4 == 0 ? CYANGLASS : DEEP) : null;
					int in = (y - 36) / 2;
					return y <= 46 && x >= 10 + in && x <= 19 - in && z >= in && z <= 8 - in ? CRACK : null;
				}
				if (x >= 6 && x <= 23 && z >= 8) {
					int roof = 16 + Math.min(x - 6, 23 - x);
					if (y == roof) return CRACK;
					if (y < roof && (x == 6 || x == 23 || z == W - 1)) {
						return z % 4 == 2 && y > 3 && y < 13 ? (rand(4, id, x, y, z) == 0 ? null : CYANGLASS) : STONEBRICK;
					}
					if (y == 1 && z % 3 == 0 && z > 10 && z < 25 && (x < 13 || x > 16)) return STAIRS;
					if (y == 1 && x == 8 && z == 27) return CHEST;
				}
			}
			case 13 -> {
				// Gas station.
				if (z < 14) {
					if (y == 6) return RED;
					if (y < 6 && (x == 3 || x == 26) && (z == 2 || z == 11)) return ANDESITE;
					if ((x == 9 || x == 15 || x == 21) && z == 7) return y <= 2 ? BRICKS : y == 3 ? DARK : null;
				} else if (z >= 16) {
					if (y == 6) return PAVE;
					if (y < 6 && (x == 2 || x == 27 || z == 16 || z == W - 1)) return z == 16 && x > 4 && x < 25 ? (y <= 3 && Math.abs(x - 15) > 2 ? GLASS : null) : WHITE;
					if (y == 1 && x == 4 && z == 27) return CHEST;
					if (y <= 2 && z % 4 == 0 && x > 5 && x < 24) return BARREL;
				}
			}
			case 14 -> {
				// Four small houses.
				int hx = x % 16;
				int hz = z % 16;
				if (hx > 11 || hz > 11) return y == 1 && rand(6, id, x, z) == 0 ? MOSS : null;
				int roof = 6 + Math.min(hz, 11 - hz);
				if (y == roof) return rand(12, id, x, z) == 0 ? null : BRICKS;
				if (y > roof) return null;
				boolean edge = hx == 0 || hx == 11 || hz == 0 || hz == 11;
				if (edge) {
					if (hz == 0 && hx >= 5 && hx <= 6 && y <= 2) return null;
					return (y == 2 || y == 3) && (hx + hz) % 4 == 2 ? GLASS : y > 5 ? PLANKS : TERRA;
				}
				if (y == 1 && hx == 2 && hz == 9) return CHEST;
				if (y == 1 && hz == 9 && (hx == 8 || hx == 9)) return WOOL;
				if (y == 1 && hx == 9 && hz == 2) return FURNACE;
			}
			case 15 -> {
				// Factory with chimneys.
				if ((x == 4 || x == 12) && z == 4) return y <= 44 ? (y % 8 == 0 ? RED : BRICKS) : null;
				if (z >= 8) {
					if (y == 14 + (x % 8) / 2) return DEEP;
					if (y < 14 && (x == 0 || x == W - 1 || z == 8 || z == W - 1)) {
						if (z == 8 && x >= 12 && x <= 18 && y <= 7) return null;
						return y >= 9 && y <= 11 && x % 3 != 0 ? GRAYGLASS : ANDESITE;
					}
					if (y <= 3 && x % 7 == 3 && z % 6 < 3 && z > 11 && z < 27) return y == 1 && x == 3 && z == 12 ? CHEST : y == 3 ? IRON : FURNACE;
				}
			}
			case 16 -> {
				// Police station behind a fence.
				if (x == 0 || x == W - 1 || z == 0 || z == W - 1) return y <= 3 && Math.abs(x - 15) > 3 ? IRON : null;
				if (x >= 5 && x <= 24 && z >= 8 && z <= 24) {
					if (y == 11 || y == 6) return PAVE;
					if (y < 11 && (x == 5 || x == 24 || z == 8 || z == 24)) return z == 8 && x >= 13 && x <= 16 && y <= 3 ? null : (y % 5 == 3 && x % 3 == 0 ? GLASS : BLUE);
					if (y < 5 && z == 18) return x % 4 == 0 || y < 4 ? IRON : null;
					if (y == 1 && z == 23 && (x == 7 || x == 22)) return CHEST;
				}
			}
			case 17 -> {
				// Construction site with a tower crane.
				if ((x == 2 || x == 3) && (z == 2 || z == 3)) return y <= 52 ? IRON : null;
				if (y == 52 && z == 2) return LINE;
				if (y > 40 && y < 52 && x == 24 && z == 2) return IRON;
				if (x >= 8 && z >= 8) {
					int built = 10 + rand(20, id, 9);
					if (y <= built && x % 7 == 1 && z % 7 == 1) return RED;
					if (y <= built && y % 5 == 0 && (x % 7 == 1 || z % 7 == 1)) return rand(5, id, x, y, z) == 0 ? null : PAVE;
					if (y == 1 && x == 10 && z == 10) return CHEST;
				}
			}
			default -> {
				// The remains of something that came down.
				int pile = (int) (14 - r) + rand(5, id, x / 2, z / 2) - 2;
				if (y <= pile) {
					BlockState[] mix = {RUBBLE, COBBLE, CRACKED, GRAVEL, BRICKS};
					return mix[rand(5, id, x, y, z)];
				}
				if (y == pile + 1 && rand(14, id, x, z) == 0) return IRON;
			}
		}
		return null;
	}
}
