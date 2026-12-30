package admin.build;

import static org.bukkit.Material.*;
import java.util.Map;
import org.bukkit.Material;

/** Five styles. 10 designs x 5 styles = 50 presets. */
enum Theme {
    CLASSIC(OAK_PLANKS, Map.of()),
    DESERT(SANDSTONE, of(SMOOTH_SANDSTONE, CUT_SANDSTONE, SANDSTONE, STRIPPED_ACACIA_LOG, ACACIA_STAIRS, ACACIA_DOOR, ACACIA_PLANKS)),
    NETHER(NETHER_BRICKS, of(CRIMSON_PLANKS, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE, CRIMSON_STEM, CRIMSON_STAIRS, CRIMSON_DOOR, NETHER_BRICKS)),
    ICE(PACKED_ICE, of(SNOW_BLOCK, PACKED_ICE, CALCITE, STRIPPED_SPRUCE_LOG, PRISMARINE_STAIRS, SPRUCE_DOOR, BLUE_ICE)),
    CHERRY(CHERRY_PLANKS, of(CHERRY_PLANKS, STONE_BRICKS, WHITE_TERRACOTTA, CHERRY_LOG, CHERRY_STAIRS, CHERRY_DOOR, PINK_TERRACOTTA));

    final Material icon;
    private final Map<Material, Material> swaps;

    Theme(Material icon, Map<Material, Material> swaps) {
        this.icon = icon;
        this.swaps = swaps;
    }

    Material apply(Material m) { return swaps.getOrDefault(m, m); }

    private static Map<Material, Material> of(Material planks, Material bricks, Material rough,
            Material log, Material stairs, Material door, Material roof) {
        return Map.ofEntries(
            Map.entry(OAK_PLANKS, planks), Map.entry(SPRUCE_PLANKS, roof),
            Map.entry(DARK_OAK_PLANKS, roof), Map.entry(DEEPSLATE_TILES, roof),
            Map.entry(GRAY_CONCRETE, roof), Map.entry(STONE_BRICKS, bricks),
            Map.entry(DEEPSLATE_BRICKS, bricks), Map.entry(COBBLESTONE, rough),
            Map.entry(SMOOTH_STONE, rough), Map.entry(WHITE_CONCRETE, planks),
            Map.entry(QUARTZ_BLOCK, bricks), Map.entry(SPRUCE_LOG, log),
            Map.entry(OAK_LOG, log), Map.entry(DARK_OAK_STAIRS, stairs),
            Map.entry(OAK_DOOR, door), Map.entry(SPRUCE_DOOR, door), Map.entry(DARK_OAK_DOOR, door));
    }
}
