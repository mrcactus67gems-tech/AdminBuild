package admin.build;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

/** A floating robot that places a plan block by block. */
final class BuilderBot extends BukkitRunnable {
    private final List<Map.Entry<Block, BlockData>> queue;
    private final List<Canvas.Saved> log;
    private final Player owner;
    private final int speed;
    private final Runnable done;
    private ArmorStand body;
    private int next;

    BuilderBot(Player owner, Map<Block, BlockData> plan, List<Canvas.Saved> log, int speed, Runnable done) {
        this.owner = owner;
        this.log = log;
        this.speed = speed;
        this.done = done;
        queue = new ArrayList<>(plan.entrySet());
        // clear from the top down, then build from the ground up
        queue.sort(Comparator.comparingInt((Map.Entry<Block, BlockData> e) ->
            e.getValue().getMaterial().isAir() ? -10000 - e.getKey().getY() : e.getKey().getY()));
    }

    void start(Plugin plugin) {
        body = owner.getWorld().spawn(owner.getLocation(), ArmorStand.class, a -> {
            a.setPersistent(false);
            a.setMarker(true);
            a.setGravity(false);
            a.setSmall(true);
            a.setArms(true);
            a.setCustomName("Builder Bot");
            a.setCustomNameVisible(true);
            a.getEquipment().setHelmet(new ItemStack(Material.CARVED_PUMPKIN));
            a.getEquipment().setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
            a.getEquipment().setItemInMainHand(new ItemStack(Material.BRICKS));
        });
        runTaskTimer(plugin, 1L, 1L);
    }

    @Override
    public void run() {
        Block last = null;
        for (int placed = 0; placed < speed && next < queue.size(); next++) {
            Block b = queue.get(next).getKey();
            BlockData data = queue.get(next).getValue();
            if (b.getState() instanceof TileState || b.getBlockData().equals(data)) continue;
            log.add(new Canvas.Saved(b, b.getBlockData()));
            b.setBlockData(data, false);
            last = b;
            placed++;
        }
        if (last != null) {
            body.teleport(last.getLocation().add(0.5, 1.5, 0.5));
            last.getWorld().playSound(last.getLocation(), Sound.BLOCK_STONE_PLACE, 0.6f, 1f);
        }
        if (next >= queue.size()) {
            stop();
            owner.sendMessage("Builder Bot finished.");
        }
    }

    void stop() {
        cancel();
        body.remove();
        done.run();
    }
}
