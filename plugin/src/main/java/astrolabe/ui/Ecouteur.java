package astrolabe.ui;

import io.papermc.paper.event.inventory.PlayerBundleItemSelectEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

/** Bloque les clics dans les menus, les transmet au menu, fait tourner leurs animations et protège le sac rangé. */
public final class Ecouteur implements Listener {

    private int ticks;

    public Ecouteur(Plugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            ticks++;
            for (Player p : Bukkit.getOnlinePlayers())
                if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m) m.tickInterne(ticks);
        }, 1, 1);
    }

    private static Menu menu(Player p) {
        return p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m ? m : null;
    }

    @EventHandler(ignoreCancelled = true)
    public void clic(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (e.getClick() == ClickType.NUMBER_KEY) m.toucheInterne(e.getHotbarButton());
        else if (e.getRawSlot() >= 0 && e.getRawSlot() < Menu.TOUTES) m.clic(e.getRawSlot(), e.getClick());
    }

    @EventHandler
    public void molette(PlayerBundleItemSelectEvent e) {
        Menu m = menu(e.getPlayer());
        if (m == null) return;
        int sens = switch (e.getDirection()) {
            case FORWARD -> 1;
            case BACKWARD -> -1;
            case UNKNOWN -> e.getSelectedIndex() == 0 ? 1 : -1;
        };
        m.moletteInterne(sens);
    }

    @EventHandler(ignoreCancelled = true)
    public void glisser(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    @EventHandler
    public void fermer(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Menu m && !m.enReouverture()) m.fermeInterne();
    }

    @EventHandler(ignoreCancelled = true)
    public void ramasser(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p && Menu.aRange(p)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void jeter(PlayerDropItemEvent e) {
        if (Menu.aRange(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void degats(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && menu(p) != null) p.closeInventory();
    }

    @EventHandler
    public void arrivee(PlayerJoinEvent e) {
        Menu.rendre(e.getPlayer());
    }
}
