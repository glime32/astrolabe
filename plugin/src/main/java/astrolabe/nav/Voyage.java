package astrolabe.nav;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitTask;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Téléportations avec un court compte à rebours, et passage vers un autre serveur du réseau. */
public final class Voyage implements Listener, PluginMessageListener {

    private static final String CANAL = "BungeeCord";

    private final Plugin plugin;
    private final int attente;
    private final Map<UUID, BukkitTask> enCours = new HashMap<>();
    private final Map<String, Integer> joueursDistants = new HashMap<>();

    public Voyage(Plugin plugin, int attente) {
        this.plugin = plugin;
        this.attente = attente;
        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, CANAL);
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, CANAL, this);
    }

    public boolean enRoute(Player p) {
        return enCours.containsKey(p.getUniqueId());
    }

    /** Part vers le lieu après le compte à rebours ; bouger ou être blessé annule. */
    public void partir(Player p, String vers, Supplier<Location> lieu) {
        annuler(p, false);
        Location depart = p.getLocation();
        int[] reste = {attente * 20};
        BukkitTask t = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!p.isOnline()) { annuler(p, false); return; }
            if (p.getLocation().getWorld() != depart.getWorld() || p.getLocation().distanceSquared(depart) > 0.25) {
                annuler(p, true);
                return;
            }
            if (reste[0] % 20 == 0 && reste[0] > 0) {
                p.sendActionBar(Component.text(vers + " dans " + reste[0] / 20 + " s", NamedTextColor.GOLD));
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 1.4f);
            }
            if (reste[0]-- <= 0) {
                enCours.remove(p.getUniqueId()).cancel();
                Location l = lieu.get();
                if (l == null) return;
                p.teleportAsync(l).thenAccept(ok -> {
                    if (ok) p.playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 1.2f);
                });
                p.sendActionBar(Component.empty());
            }
        }, 0, 1);
        enCours.put(p.getUniqueId(), t);
    }

    public void annuler(Player p, boolean dire) {
        BukkitTask t = enCours.remove(p.getUniqueId());
        if (t == null) return;
        t.cancel();
        if (dire) p.sendActionBar(Component.text("Voyage annulé : tu as bougé.", NamedTextColor.RED));
    }

    public void serveur(Player p, String serveur) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Connect");
        out.writeUTF(serveur);
        p.sendPluginMessage(plugin, CANAL, out.toByteArray());
    }

    /** Dernier nombre de joueurs connu d'un serveur distant (-1 tant qu'on ne sait pas). */
    public int joueurs(String serveur) {
        return joueursDistants.getOrDefault(serveur, -1);
    }

    public void demanderJoueurs(String serveur) {
        Player p = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
        if (p == null) return;
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("PlayerCount");
        out.writeUTF(serveur);
        p.sendPluginMessage(plugin, CANAL, out.toByteArray());
    }

    @Override
    public void onPluginMessageReceived(String canal, Player p, byte[] message) {
        if (!CANAL.equals(canal)) return;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            if (!"PlayerCount".equals(in.readUTF())) return;
            joueursDistants.put(in.readUTF(), in.readInt());
        } catch (IOException ignore) {
        }
    }

    @EventHandler
    public void blesse(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && enRoute(p)) {
            annuler(p, false);
            p.sendActionBar(Component.text("Voyage annulé : tu as été touché.", NamedTextColor.RED));
        }
    }

    @EventHandler
    public void quitte(PlayerQuitEvent e) {
        annuler(e.getPlayer(), false);
    }
}
