package admin.build;

import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.*;

final class AdminPanel implements CommandExecutor, Listener {
    private static final class Panel implements InventoryHolder {
        final Map<Integer, Runnable> actions = new HashMap<>();
        Inventory inventory;
        public Inventory getInventory() { return inventory; }
    }

    private final Plugin plugin;
    private final Set<UUID> vanished = new HashSet<>();
    private final Set<UUID> frozen = new HashSet<>();

    AdminPanel(Plugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player p && p.hasPermission("adminbuild.admin")) main(p);
        return true;
    }

    private void main(Player p) {
        Panel panel = panel("Admin Powers", 45);
        button(p, panel, 10, Material.FEATHER, "Fly", p.getAllowFlight(), () -> {
            p.setAllowFlight(!p.getAllowFlight());
        });
        button(p, panel, 11, Material.TOTEM_OF_UNDYING, "God mode", p.isInvulnerable(),
                () -> p.setInvulnerable(!p.isInvulnerable()));
        button(p, panel, 12, Material.GLASS, "Vanish", vanished.contains(p.getUniqueId()), () -> vanish(p));
        button(p, panel, 13, Material.SUGAR, "Super speed", p.getWalkSpeed() > 0.3f, () -> {
            boolean fast = p.getWalkSpeed() > 0.3f;
            p.setWalkSpeed(fast ? 0.2f : 0.5f);
            p.setFlySpeed(fast ? 0.1f : 0.4f);
        });
        boolean sight = p.hasPotionEffect(PotionEffectType.NIGHT_VISION);
        button(p, panel, 14, Material.ENDER_EYE, "Night vision", sight, () -> {
            if (sight) p.removePotionEffect(PotionEffectType.NIGHT_VISION);
            else p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION,
                    PotionEffect.INFINITE_DURATION, 0, false, false));
        });
        boolean creative = p.getGameMode() == GameMode.CREATIVE;
        button(p, panel, 15, Material.GRASS_BLOCK, "Creative", creative,
                () -> p.setGameMode(creative ? GameMode.SURVIVAL : GameMode.CREATIVE));
        button(p, panel, 16, Material.GOLDEN_APPLE, "Heal and feed", false, () -> {
            p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
            p.setFoodLevel(20);
            p.setFireTicks(0);
        });
        button(p, panel, 20, Material.CLOCK, "Set day", false, () -> p.getWorld().setTime(1000));
        button(p, panel, 21, Material.SUNFLOWER, "Clear weather", false, () -> {
            p.getWorld().setStorm(false);
            p.getWorld().setThundering(false);
        });
        button(p, panel, 22, Material.PLAYER_HEAD, "Players", false, () -> players(p));
        button(p, panel, 23, Material.BRICKS, "Builder", false, () -> p.performCommand("build"));
        command(p, panel, 28, Material.ARROW, "Undo last build", "build undo");
        command(p, panel, 29, Material.BARRIER, "Stop builder bot", "build stop");
        command(p, panel, 30, Material.SHIELD, "Toggle build protection", "build protect");
        command(p, panel, 32, Material.LIME_DYE, "Bot speed: slow", "build speed 2");
        command(p, panel, 33, Material.LIGHT_BLUE_DYE, "Bot speed: normal", "build speed 10");
        command(p, panel, 34, Material.DIAMOND, "Bot speed: fast", "build speed 50");
        p.openInventory(panel.inventory);
    }

    private void command(Player p, Panel panel, int slot, Material icon, String name, String command) {
        panel.inventory.setItem(slot, item(icon, name));
        panel.actions.put(slot, () -> p.performCommand(command));
    }

    private void players(Player admin) {
        Panel panel = panel("Left: teleport | Right: freeze", 54);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(admin) || slot >= 53) continue;
            ItemStack head = item(Material.PLAYER_HEAD,
                    target.getName() + (frozen.contains(target.getUniqueId()) ? " (frozen)" : ""));
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(target);
            head.setItemMeta(meta);
            panel.inventory.setItem(slot, head);
            panel.actions.put(slot, () -> { if (target.isOnline()) admin.teleport(target); });
            panel.actions.put(slot + 100, () -> {
                if (!target.hasPermission("adminbuild.admin") && !frozen.remove(target.getUniqueId()))
                    frozen.add(target.getUniqueId());
                players(admin);
            });
            slot++;
        }
        panel.inventory.setItem(53, item(Material.ARROW, "Back"));
        panel.actions.put(53, () -> main(admin));
        admin.openInventory(panel.inventory);
    }

    private void vanish(Player p) {
        boolean hide = !vanished.remove(p.getUniqueId());
        if (hide) vanished.add(p.getUniqueId());
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(p)) continue;
            if (hide) other.hidePlayer(plugin, p);
            else other.showPlayer(plugin, p);
        }
    }

    private Panel panel(String title, int size) {
        Panel panel = new Panel();
        panel.inventory = Bukkit.createInventory(panel, size, Component.text(title, NamedTextColor.DARK_GREEN));
        for (int i = 0; i < size; i++) panel.inventory.setItem(i, item(Material.LIME_STAINED_GLASS_PANE, " "));
        return panel;
    }

    private void button(Player p, Panel panel, int slot, Material icon, String name, boolean on, Runnable action) {
        panel.inventory.setItem(slot, item(icon, on ? name + " [ON]" : name));
        boolean reopen = !name.equals("Players") && !name.equals("Builder");
        panel.actions.put(slot, () -> {
            action.run();
            if (reopen) main(p);
        });
    }

    private ItemStack item(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GREEN));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Panel panel)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !p.hasPermission("adminbuild.admin")) return;
        int slot = e.getRawSlot();
        Runnable action = panel.actions.get(e.isRightClick() && panel.actions.containsKey(slot + 100) ? slot + 100 : slot);
        // run next tick: menus must not be swapped inside the click event
        if (action != null) Bukkit.getScheduler().runTask(plugin, action);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Panel) e.setCancelled(true);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (frozen.contains(e.getPlayer().getUniqueId()) && e.hasChangedPosition()) e.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        for (UUID id : vanished) {
            Player hidden = Bukkit.getPlayer(id);
            if (hidden != null) e.getPlayer().hidePlayer(plugin, hidden);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        vanished.remove(p.getUniqueId());
        if (p.hasPermission("adminbuild.admin")) p.setInvulnerable(false);
    }
}
