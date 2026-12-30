package admin.build;

import static org.bukkit.Material.*;
import org.bukkit.Material;
import org.bukkit.block.data.type.Leaves;

final class Builds {
    static void cottage(Canvas c) {
        c.fill(-5, 0, 2, 5, 10, 12, AIR);
        c.fill(-4, -1, 3, 4, -1, 11, COBBLESTONE);
        c.walls(-4, 0, 3, 4, 3, 11, OAK_PLANKS);
        for (int s : new int[]{-4, 4}) for (int d : new int[]{3, 11}) c.fill(s, 0, d, s, 3, d, SPRUCE_LOG);
        for (int s : new int[]{-2, 2}) { c.fill(s, 1, 3, s, 2, 3, GLASS); c.fill(s, 1, 11, s, 2, 11, GLASS); }
        for (int s : new int[]{-4, 4}) c.fill(s, 1, 6, s, 2, 8, GLASS);
        for (int i = 0; i <= 4; i++) {
            for (int d = 2; d <= 12; d++) {
                c.stairs(-5 + i, 4 + i, d, DARK_OAK_STAIRS, c.right);
                c.stairs(5 - i, 4 + i, d, DARK_OAK_STAIRS, c.left);
            }
            for (int d : new int[]{3, 11}) c.fill(-4 + i, 4 + i, d, 4 - i, 4 + i, d, OAK_PLANKS);
        }
        c.fill(0, 9, 2, 0, 9, 12, DARK_OAK_PLANKS);
        c.door(0, 0, 3, OAK_DOOR);
        c.set(-3, 0, 10, CRAFTING_TABLE);
        for (int s : new int[]{-3, 3}) c.set(s, 0, 4, LANTERN);
    }

    static void villa(Canvas c) {
        c.fill(-8, 0, 2, 8, 10, 16, AIR);
        c.fill(-8, -1, 2, 8, -1, 16, SMOOTH_STONE);
        c.walls(-7, 0, 5, 3, 3, 14, WHITE_CONCRETE);
        c.fill(-6, 0, 5, 2, 2, 5, GLASS);
        c.fill(-7, 4, 4, 4, 4, 15, GRAY_CONCRETE);
        c.walls(-4, 5, 7, 7, 7, 14, WHITE_CONCRETE);
        c.fill(-3, 5, 7, 6, 6, 7, LIGHT_BLUE_STAINED_GLASS);
        c.fill(-5, 8, 6, 8, 8, 15, GRAY_CONCRETE);
        c.door(-2, 0, 5, DARK_OAK_DOOR);
        c.fill(5, -1, 4, 7, -1, 12, WATER);
        for (int d = 6; d <= 12; d += 3) { c.set(-5, 3, d, SEA_LANTERN); c.set(1, 3, d, SEA_LANTERN); }
    }

    static void tower(Canvas c) {
        int mid = 8;
        c.fill(-6, 0, 2, 6, 24, 14, AIR);
        for (int y = -1; y <= 18; y++)
            for (int s = -5; s <= 5; s++)
                for (int d = -5; d <= 5; d++) {
                    double r = Math.hypot(s, d);
                    boolean floor = y == -1 || y == 6 || y == 12 || y == 18;
                    double max = y >= 17 ? 5.3 : 4.3;
                    if (r > max) continue;
                    if (floor) c.set(s, y, mid + d, SPRUCE_PLANKS);
                    else if (r > 3.3 && y < 18) c.set(s, y, mid + d, y % 6 == 3 && (s == 0 || d == 0) ? GLASS : STONE_BRICKS);
                }
        for (int i = 0; i <= 5; i++)
            for (int s = -5; s <= 5; s++)
                for (int d = -5; d <= 5; d++)
                    if (Math.hypot(s, d) <= 5.3 - i) c.set(s, 19 + i, mid + d, DEEPSLATE_TILES);
        for (int y = 0; y <= 18; y++) c.stairs(0, y, mid + 3, LADDER, c.forward.getOppositeFace());
        c.door(0, 0, mid - 4, SPRUCE_DOOR);
    }

    static void castle(Canvas c) {
        c.fill(-14, 0, 2, 14, 18, 30, AIR);
        c.fill(-14, -1, 2, 14, -1, 30, STONE);
        c.walls(-12, 0, 4, 12, 6, 28, STONE_BRICKS);
        for (int i = -12; i <= 12; i += 2) {
            c.set(i, 7, 4, STONE_BRICKS); c.set(i, 7, 28, STONE_BRICKS);
            c.set(-12, 7, 16 + i, STONE_BRICKS); c.set(12, 7, 16 + i, STONE_BRICKS);
        }
        for (int s : new int[]{-12, 12}) for (int d : new int[]{4, 28}) {
            c.walls(s - 2, 0, d - 2, s + 2, 11, d + 2, COBBLESTONE);
            c.fill(s - 2, 12, d - 2, s + 2, 12, d + 2, STONE_BRICKS);
            for (int a = -2; a <= 2; a += 2) for (int b = -2; b <= 2; b += 2)
                if (a != 0 || b != 0) c.set(s + a, 13, d + b, STONE_BRICKS);
            c.set(s, 13, d, GLOWSTONE);
        }
        c.fill(-2, 0, 4, 2, 4, 4, AIR);
        c.fill(-1, -1, 2, 1, -1, 18, GRAVEL);
        c.walls(-6, 0, 18, 6, 8, 26, DEEPSLATE_BRICKS);
        c.fill(-6, 9, 18, 6, 9, 26, DARK_OAK_PLANKS);
        for (int s : new int[]{-4, 4}) c.fill(s, 2, 18, s, 4, 18, RED_STAINED_GLASS);
        c.door(0, 0, 18, DARK_OAK_DOOR);
        c.fill(0, 0, 19, 0, 0, 24, RED_CARPET);
        c.set(0, 0, 25, GOLD_BLOCK);
    }

    static void fountain(Canvas c) {
        c.fill(-5, 0, 2, 5, 7, 12, AIR);
        c.fill(-5, -1, 2, 5, -1, 12, PRISMARINE_BRICKS);
        c.walls(-4, 0, 3, 4, 0, 11, QUARTZ_BLOCK);
        c.fill(-3, 0, 4, 3, 0, 10, WATER);
        c.fill(0, 0, 7, 0, 3, 7, QUARTZ_PILLAR);
        c.fill(-1, 3, 6, 1, 3, 8, QUARTZ_BLOCK);
        c.set(0, 4, 7, SEA_LANTERN);
        c.set(0, 5, 7, WATER);
    }

    static void tree(Canvas c) {
        int mid = 9;
        for (int s = -6; s <= 6; s++)
            for (int y = 7; y <= 17; y++)
                for (int d = -6; d <= 6; d++)
                    if (s * s + d * d + (y - 12) * (y - 12) * 1.6 <= 38) {
                        Leaves leaf = (Leaves) CHERRY_LEAVES.createBlockData();
                        leaf.setPersistent(true);
                        c.set(s, y, mid + d, leaf);
                    }
        c.fill(-1, 0, mid - 1, 0, 9, mid, CHERRY_LOG);
        c.fill(-3, 0, mid, 1, 0, mid, CHERRY_LOG);
        c.fill(0, 0, mid - 3, 0, 0, mid + 2, CHERRY_LOG);
    }

    static void well(Canvas c) {
        c.fill(-3, 0, 2, 3, 6, 8, AIR);
        c.fill(-2, -1, 3, 2, -1, 7, COBBLESTONE);
        c.walls(-2, 0, 3, 2, 0, 7, STONE_BRICKS);
        c.fill(-1, 0, 4, 1, 0, 6, WATER);
        for (int s : new int[]{-2, 2}) for (int d : new int[]{3, 7}) c.fill(s, 1, d, s, 3, d, SPRUCE_LOG);
        c.fill(-2, 4, 3, 2, 4, 7, SPRUCE_PLANKS);
        c.fill(-1, 5, 4, 1, 5, 6, SPRUCE_PLANKS);
    }

    static void bridge(Canvas c) {
        for (int d = 2; d <= 26; d++) {
            int y = Math.min(3, Math.min(d - 2, 26 - d) / 2);
            c.fill(-3, y, d, 3, y + 4, d, AIR);
            c.fill(-3, y - 1, d, 3, y - 1, d, STONE_BRICKS);
            for (int s : new int[]{-3, 3}) {
                c.set(s, y, d, COBBLESTONE);
                if (d % 6 == 2) { c.set(s, y + 1, d, SPRUCE_LOG); c.set(s, y + 2, d, LANTERN); }
            }
        }
    }

    static void pyramid(Canvas c) {
        for (int i = 0; i <= 10; i++) c.walls(-10 + i, i, 2 + i, 10 - i, i, 22 - i, SMOOTH_STONE);
        c.fill(-10, -1, 2, 10, -1, 22, COBBLESTONE);
        c.fill(-1, 0, 2, 1, 2, 7, AIR);
        c.set(0, 0, 12, GOLD_BLOCK);
        c.set(0, 11, 12, GLOWSTONE);
    }

    static void spawn(Canvas c) {
        for (int s = -12; s <= 12; s++)
            for (int d = -12; d <= 12; d++) {
                double r = Math.hypot(s, d);
                if (r > 12.4) continue;
                Material m = r > 11 ? POLISHED_BLACKSTONE : (s == 0 || d == 0) ? CHISELED_STONE_BRICKS
                        : (int) r % 4 == 0 ? POLISHED_ANDESITE : SMOOTH_STONE;
                c.set(s, -1, d, m);
                c.fill(s, 0, d, s, 9, d, AIR);
            }
        for (int s : new int[]{-8, 8}) for (int d : new int[]{-8, 8}) {
            c.fill(s, 0, d, s, 4, d, QUARTZ_PILLAR);
            c.set(s, 5, d, SEA_LANTERN);
        }
        for (int d : new int[]{-11, 11}) {
            for (int s : new int[]{-3, 3}) c.fill(s, 0, d, s, 5, d, STONE_BRICKS);
            c.fill(-3, 6, d, 3, 6, d, STONE_BRICKS);
            c.set(0, 6, d, GLOWSTONE);
        }
    }
}
