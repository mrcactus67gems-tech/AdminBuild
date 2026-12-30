package admin.build;

import java.io.*;
import java.net.URI;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public class AdminBuild extends JavaPlugin implements Listener {
    private record Entry(Material icon, Consumer<Canvas> build) {}
    private final Map<String, Entry> builds = new LinkedHashMap<>();
    private final Map<UUID, Deque<List<Canvas.Saved>>> history = new HashMap<>();

    private final Map<UUID, BuilderBot> bots = new HashMap<>();

    private static final class Menu implements InventoryHolder {
        final String design; // null on the main page
        Inventory inventory;
        Menu(String design) { this.design = design; }
        public Inventory getInventory() { return inventory; }
    }
    private static final int[] SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
    private static final int[] STYLE_SLOTS = {11, 12, 13, 14, 15};

    @Override
    public void onEnable() {
        saveDefaultConfig();
        new java.io.File(getDataFolder(), "schematics").mkdirs();
        builds.put("cottage", new Entry(Material.OAK_DOOR, Builds::cottage));
        builds.put("villa", new Entry(Material.WHITE_CONCRETE, Builds::villa));
        builds.put("tower", new Entry(Material.STONE_BRICKS, Builds::tower));
        builds.put("castle", new Entry(Material.GOLD_BLOCK, Builds::castle));
        builds.put("fountain", new Entry(Material.WATER_BUCKET, Builds::fountain));
        builds.put("tree", new Entry(Material.CHERRY_SAPLING, Builds::tree));
        builds.put("well", new Entry(Material.BUCKET, Builds::well));
        builds.put("bridge", new Entry(Material.LANTERN, Builds::bridge));
        builds.put("pyramid", new Entry(Material.SANDSTONE, Builds::pyramid));
        builds.put("spawn", new Entry(Material.BEACON, Builds::spawn));
        getServer().getPluginManager().registerEvents(this, this);
        AdminPanel panel = new AdminPanel(this);
        getCommand("admin").setExecutor(panel);
        getServer().getPluginManager().registerEvents(panel, this);
    }

    @Override
    public void onDisable() {
        new ArrayList<>(bots.values()).forEach(BuilderBot::stop);
    }

    private void guard(Player p, Cancellable e) {
        if (getConfig().getBoolean("protect") && !p.hasPermission("adminbuild.admin")) e.setCancelled(true);
    }
    @EventHandler public void onBreak(BlockBreakEvent e) { guard(e.getPlayer(), e); }
    @EventHandler public void onPlace(BlockPlaceEvent e) { guard(e.getPlayer(), e); }
    @EventHandler public void onFill(PlayerBucketFillEvent e) { guard(e.getPlayer(), e); }
    @EventHandler public void onEmpty(PlayerBucketEmptyEvent e) { guard(e.getPlayer(), e); }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p) || !p.hasPermission("adminbuild.admin")) return false;
        if (args.length == 0) { openMenu(p); return true; }
        String name = args[0].toLowerCase(Locale.ROOT);
        if (name.equals("undo")) undo(p);
        else if (name.equals("stop")) stopBot(p);
        else if (name.equals("list")) p.sendMessage("Schematics: " + String.join(", ", schematics()));
        else if (name.equals("schem") && args.length >= 2)
            schem(p, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
        else if (name.equals("speed") && args.length == 2) speed(p, args[1]);
        else if (name.equals("protect")) {
            boolean on = !getConfig().getBoolean("protect");
            getConfig().set("protect", on);
            saveConfig();
            p.sendMessage("Build protection " + (on ? "ON" : "OFF"));
        } else if (name.equals("url") && args.length == 2) url(p, args[1]);
        else if (builds.containsKey(name)) {
            try {
                run(p, name, args.length > 1 ? Theme.valueOf(args[1].toUpperCase(Locale.ROOT)) : Theme.CLASSIC);
            } catch (IllegalArgumentException e) {
                p.sendMessage("Styles: classic, desert, nether, ice, cherry");
            }
        }
        else return false;
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("schem"))
            return schematics().stream().filter(n -> n.startsWith(args[1])).toList();
        if (args.length == 2 && builds.containsKey(args[0]))
            return Arrays.stream(Theme.values()).map(t -> t.name().toLowerCase(Locale.ROOT))
                    .filter(n -> n.startsWith(args[1])).toList();
        if (args.length != 1) return List.of();
        List<String> all = new ArrayList<>(builds.keySet());
        all.addAll(List.of("schem", "list", "speed", "stop", "undo", "url"));
        all.add("protect");
        return all.stream().filter(n -> n.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
    }

    private void run(Player p, String name, Theme theme) {
        Canvas canvas = new Canvas(p, theme);
        builds.get(name).build().accept(canvas);
        if (name.equals("spawn")) canvas.origin.getWorld().setSpawnLocation(canvas.origin.getLocation());
        send(p, canvas.plan);
    }

    private void send(Player p, Map<Block, BlockData> plan) {
        UUID id = p.getUniqueId();
        if (bots.containsKey(id)) { p.sendMessage("Your bot is busy. Use /build stop."); return; }
        List<Canvas.Saved> log = new ArrayList<>();
        history.computeIfAbsent(id, k -> new ArrayDeque<>()).push(log);
        BuilderBot bot = new BuilderBot(p, plan, log, getConfig().getInt("speed", 10), () -> bots.remove(id));
        bots.put(id, bot);
        bot.start(this);
        p.sendMessage("Builder Bot started (" + plan.size() + " blocks to check).");
    }

    private void stopBot(Player p) {
        BuilderBot bot = bots.get(p.getUniqueId());
        if (bot != null) bot.stop();
        p.sendMessage(bot == null ? "No bot running." : "Bot stopped.");
    }

    private void speed(Player p, String value) {
        try {
            int n = Math.max(1, Math.min(200, Integer.parseInt(value)));
            getConfig().set("speed", n);
            saveConfig();
            p.sendMessage("Speed: " + n + " blocks per tick (next build).");
        } catch (NumberFormatException e) {
            p.sendMessage("Speed must be a number from 1 to 200.");
        }
    }

    private List<String> schematics() {
        String[] files = new File(getDataFolder(), "schematics").list((dir, n) -> n.endsWith(".schem"));
        return files == null ? List.of() : Arrays.stream(files).sorted().toList();
    }

    private void schem(Player p, String name) {
        String file = name.endsWith(".schem") ? name : name + ".schem";
        // only names from the folder, so no paths like ../
        if (!schematics().contains(file)) { p.sendMessage("No such schematic. Try /build list."); return; }
        try {
            Schematic s = Schematic.read(new File(getDataFolder(), "schematics/" + file).toPath());
            BlockFace facing = p.getFacing();
            StructureRotation rotation = switch (facing) {
                case WEST -> StructureRotation.CLOCKWISE_90;
                case NORTH -> StructureRotation.CLOCKWISE_180;
                case EAST -> StructureRotation.COUNTERCLOCKWISE_90;
                default -> StructureRotation.NONE;
            };
            Block origin = p.getLocation().getBlock();
            Map<Block, BlockData> plan = new LinkedHashMap<>();
            Map<String, BlockData> cache = new HashMap<>();
            for (int i = 0; i < s.blocks().length; i++) {
                int x = i % s.width() - s.width() / 2;
                int z = i / s.width() % s.length() + 2;
                int y = i / (s.width() * s.length());
                BlockData data = cache.computeIfAbsent(s.blocks()[i], key -> {
                    BlockData d = Bukkit.createBlockData(key);
                    d.rotate(rotation);
                    return d;
                });
                Block b = switch (facing) {
                    case WEST -> origin.getRelative(-z, y, x);
                    case NORTH -> origin.getRelative(-x, y, -z);
                    case EAST -> origin.getRelative(z, y, -x);
                    default -> origin.getRelative(x, y, z);
                };
                plan.put(b, data);
            }
            send(p, plan);
        } catch (IOException | IllegalArgumentException e) {
            p.sendMessage("Could not load it: " + e.getMessage());
        }
    }

    private void openMenu(Player p) {
        Menu menu = page(null, "Admin Builder - 50 presets");
        int i = 0;
        for (var e : builds.entrySet()) menu.inventory.setItem(SLOTS[i++], icon(e.getValue().icon(), e.getKey()));
        p.openInventory(menu.inventory);
    }

    private void openStyles(Player p, String design) {
        Menu menu = page(design, "Pick a style: " + design);
        for (Theme t : Theme.values())
            menu.inventory.setItem(STYLE_SLOTS[t.ordinal()], icon(t.icon, t.name().toLowerCase(Locale.ROOT)));
        menu.inventory.setItem(31, icon(Material.ARROW, "back"));
        p.openInventory(menu.inventory);
    }

    private Menu page(String design, String title) {
        Menu menu = new Menu(design);
        menu.inventory = Bukkit.createInventory(menu, 36, Component.text(title, NamedTextColor.DARK_AQUA));
        for (int i = 0; i < 36; i++) // lime and light blue checkerboard
            menu.inventory.setItem(i, icon(i % 2 == 0 ? Material.LIME_STAINED_GLASS_PANE
                    : Material.LIGHT_BLUE_STAINED_GLASS_PANE, " "));
        return menu;
    }

    private ItemStack icon(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GREEN));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !p.hasPermission("adminbuild.admin")) return;
        int slot = e.getRawSlot();
        if (menu.design == null) {
            List<String> names = new ArrayList<>(builds.keySet());
            for (int i = 0; i < names.size(); i++)
                if (SLOTS[i] == slot) {
                    String design = names.get(i);
                    getServer().getScheduler().runTask(this, () -> openStyles(p, design));
                }
        } else if (slot == 31) {
            getServer().getScheduler().runTask(this, () -> openMenu(p));
        } else {
            for (Theme t : Theme.values())
                if (STYLE_SLOTS[t.ordinal()] == slot) {
                    getServer().getScheduler().runTask(this, () -> {
                        p.closeInventory();
                        run(p, menu.design, t);
                    });
                }
        }
    }

    /** Downloads a .schem from a direct https link and builds it. */
    private void url(Player p, String link) {
        URI uri;
        try {
            uri = URI.create(link);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) throw new IllegalArgumentException();
        } catch (IllegalArgumentException e) {
            p.sendMessage("Use a direct https link to a .schem file.");
            return;
        }
        p.sendMessage("Downloading...");
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            try {
                File folder = new File(getDataFolder(), "schematics");
                var connection = uri.toURL().openConnection();
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(10_000);
                byte[] data;
                try (InputStream in = connection.getInputStream()) {
                    data = in.readNBytes(5_000_001);
                }
                if (data.length > 5_000_000) throw new IOException("file is over 5 MB");
                String name = "web-" + System.currentTimeMillis() + ".schem";
                Files.write(new File(folder, name).toPath(), data);
                getServer().getScheduler().runTask(this, () -> {
                    if (p.isOnline()) schem(p, name);
                });
            } catch (IOException e) {
                getServer().getScheduler().runTask(this, () -> p.sendMessage("Download failed: " + e.getMessage()));
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    private void undo(Player p) {
        if (bots.containsKey(p.getUniqueId())) stopBot(p);
        Deque<List<Canvas.Saved>> stack = history.get(p.getUniqueId());
        if (stack == null || stack.isEmpty()) { p.sendMessage("Nothing to undo."); return; }
        List<Canvas.Saved> log = stack.pop();
        for (int i = log.size() - 1; i >= 0; i--) log.get(i).block().setBlockData(log.get(i).data(), false);
        p.sendMessage("Undone.");
    }
}
