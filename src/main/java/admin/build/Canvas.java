package admin.build;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.block.*;
import org.bukkit.block.data.*;
import org.bukkit.entity.Player;

/** Draws relative to the player: s = sideways (+ right), y = up, d = forward. */
final class Canvas {
    record Saved(Block block, BlockData data) {}
    final Map<Block, BlockData> plan = new LinkedHashMap<>();
    final Block origin;
    final BlockFace forward, right, left;

    final Theme theme;

    Canvas(Player p, Theme theme) {
        this.theme = theme;
        origin = p.getLocation().getBlock();
        forward = p.getFacing();
        BlockFace[] ring = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
        int i = Arrays.asList(ring).indexOf(forward);
        right = ring[(i + 1) % 4];
        left = ring[(i + 3) % 4];
    }

    Block at(int s, int y, int d) {
        return origin.getRelative(
            forward.getModX() * d + right.getModX() * s, y,
            forward.getModZ() * d + right.getModZ() * s);
    }

    void set(int s, int y, int d, BlockData data) {
        plan.put(at(s, y, d), data);
    }

    void set(int s, int y, int d, Material m) { set(s, y, d, theme.apply(m).createBlockData()); }

    void fill(int s1, int y1, int d1, int s2, int y2, int d2, Material m) {
        for (int s = s1; s <= s2; s++)
            for (int y = y1; y <= y2; y++)
                for (int d = d1; d <= d2; d++) set(s, y, d, m);
    }

    /** Hollow walls, no floor or ceiling. */
    void walls(int s1, int y1, int d1, int s2, int y2, int d2, Material m) {
        fill(s1, y1, d1, s2, y2, d1, m);
        fill(s1, y1, d2, s2, y2, d2, m);
        fill(s1, y1, d1, s1, y2, d2, m);
        fill(s2, y1, d1, s2, y2, d2, m);
    }

    void stairs(int s, int y, int d, Material m, BlockFace facing) {
        Directional data = (Directional) theme.apply(m).createBlockData();
        data.setFacing(facing);
        set(s, y, d, data);
    }

    void door(int s, int y, int d, Material m) {
        for (int h = 0; h < 2; h++) {
            org.bukkit.block.data.type.Door door = (org.bukkit.block.data.type.Door) theme.apply(m).createBlockData();
            door.setFacing(forward);
            door.setHalf(h == 0 ? Bisected.Half.BOTTOM : Bisected.Half.TOP);
            set(s, y + h, d, door);
        }
    }
}
