package astrolabe;

import astrolabe.nav.Destination;
import astrolabe.nav.Maisons;
import astrolabe.nav.MenuNavigation;
import astrolabe.nav.Voyage;
import astrolabe.pack.Image;
import astrolabe.pack.Mobile;
import astrolabe.pack.Pack;
import astrolabe.pack.ServeurPack;
import astrolabe.ui.Ecouteur;
import astrolabe.ui.Menu;
import astrolabe.ui.Police;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

public final class Astrolabe extends JavaPlugin implements Listener {

    private static final UUID ID_PACK = UUID.nameUUIDFromBytes("astrolabe".getBytes());

    private final Police police = new Police();
    private final List<Destination> destinations = new ArrayList<>();
    private Pack pack;
    private ServeurPack serveurPack;
    private MenuNavigation.Images images;
    private Maisons maisons;
    private Voyage voyage;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        lireDestinations();
        Menu.molette = getConfig().getBoolean("molette", true);
        try {
            pack = new Pack(getFile());
            int cy = MenuNavigation.CY;
            List<Image> cadran = new ArrayList<>();
            while (pack.contient("cadran_" + cadran.size()))
                cadran.add(pack.image("cadran_" + cadran.size(), cy - MenuNavigation.CADRAN));
            List<Image> eclat = new ArrayList<>();
            while (pack.contient("eclat_" + eclat.size()))
                eclat.add(pack.image("eclat_" + eclat.size(), cy - MenuNavigation.ECLAT));
            Set<Material> objets = new LinkedHashSet<>(MenuNavigation.ICONES_HOMES);
            for (Destination d : destinations) objets.add(d.icone());
            Map<Material, Mobile> icones = new HashMap<>();
            for (Material m : objets) {
                String cle = m.getKey().getKey();
                icones.put(m, pack.mobileVanilla(cle, MenuNavigation.HAUT, MenuNavigation.BAS));
                pack.tournant(cle);
            }
            int marge = -MenuNavigation.MARGE_Y;
            images = new MenuNavigation.Images(pack.image("fond_mondes", marge), pack.image("fond_homes", marge),
                    cadran.toArray(Image[]::new), eclat.toArray(Image[]::new), pack.image("reflet", cy - 8),
                    pack.image("bouton_long", MenuNavigation.Y_BOUTON), icones);
            if (Menu.molette) pack.sansBarres();
            pack.construire();
            serveurPack = new ServeurPack(pack, getConfig().getInt("pack.port", 8163));
        } catch (IOException e) {
            getLogger().severe("Pack de ressources impossible : " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getLogger().info("Pack prêt (" + pack.zip().length / 1024 + " Kio, sha1 " + pack.sha1Hex() + ")");

        maisons = new Maisons(new File(getDataFolder(), "maisons.yml"), getLogger());
        voyage = new Voyage(this, getConfig().getInt("maisons.attente", 3));
        getServer().getPluginManager().registerEvents(new Ecouteur(this), this);
        getServer().getPluginManager().registerEvents(voyage, this);
        getServer().getPluginManager().registerEvents(this, this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, e -> e.registrar().register(
                "astrolabe", "Ouvre le menu de navigation", List.of("warp", "nav", "menu"), new BasicCommand() {
                    @Override
                    public void execute(io.papermc.paper.command.brigadier.CommandSourceStack source, String[] args) {
                        if (!(source.getExecutor() instanceof Player p)) return;
                        if (args.length > 1 && p.getOpenInventory().getTopInventory().getHolder() instanceof MenuNavigation ouvert) {
                            try {
                                int n = Integer.parseInt(args[1]);
                                if (args[0].equalsIgnoreCase("choisir")) ouvert.choisirDe(n - 1);
                                if (args[0].equalsIgnoreCase("tourner")) ouvert.tournerDe(n);
                            } catch (NumberFormatException ignore) {
                            }
                            return;
                        }
                        MenuNavigation m = new MenuNavigation(Astrolabe.this, p);
                        if (args.length > 0 && args[0].equalsIgnoreCase("homes")) m.allerAuxHomes();
                        m.ouvrir();
                    }

                    @Override
                    public java.util.Collection<String> suggest(io.papermc.paper.command.brigadier.CommandSourceStack source, String[] args) {
                        return args.length <= 1 ? List.of("mondes", "homes") : List.of();
                    }

                    @Override
                    public String permission() {
                        return "astrolabe.menu";
                    }
                }));

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Destination d : destinations) if (d.distante()) voyage.demanderJoueurs(d.serveur());
        }, 40, 200);
    }

    @Override
    public void onDisable() {
        if (serveurPack != null) serveurPack.arreter();
        for (Player p : Bukkit.getOnlinePlayers())
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof MenuNavigation) {
                p.closeInventory();
                Menu.rendre(p);
            }
    }

    private void lireDestinations() {
        ConfigurationSection s = getConfig().getConfigurationSection("destinations");
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            ConfigurationSection d = s.getConfigurationSection(id);
            if (d == null) continue;
            Material icone = Material.matchMaterial(d.getString("icone", "minecraft:grass_block"));
            destinations.add(new Destination(id, d.getString("nom", id), d.getString("sous-titre"), d.getString("description"),
                    icone == null ? Material.GRASS_BLOCK : icone, d.getString("monde"), d.getString("serveur"),
                    d.getInt("joueurs-demo", 0)));
        }
    }

    public void ouvrir(Player p) {
        new MenuNavigation(this, p).ouvrir();
    }

    public int limiteMaisons(Player p) {
        if (p.hasPermission("astrolabe.maisons.illimite")) return Integer.MAX_VALUE;
        int limite = getConfig().getInt("maisons.limite", 5);
        for (PermissionAttachmentInfo i : p.getEffectivePermissions()) {
            String n = i.getPermission();
            if (i.getValue() && n.startsWith("astrolabe.maisons.")) {
                try {
                    limite = Math.max(limite, Integer.parseInt(n.substring(17)));
                } catch (NumberFormatException ignore) {
                }
            }
        }
        return limite;
    }

    @EventHandler
    public void arrivee(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        String hote = getConfig().getString("pack.adresse", "");
        if (hote.isBlank()) {
            InetSocketAddress v = p.getVirtualHost();
            hote = v != null ? v.getHostString() : "localhost";
        }
        URI uri = URI.create("http://" + hote + ":" + getConfig().getInt("pack.port", 8163) + serveurPack.chemin());
        p.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(ResourcePackInfo.resourcePackInfo(ID_PACK, uri, pack.sha1Hex()))
                .required(getConfig().getBoolean("pack.obligatoire", true))
                .prompt(Component.text(getConfig().getString("pack.message", "")))
                .replace(false)
                .build());
    }

    @EventHandler
    public void clicBoussole(PlayerInteractEvent e) {
        if (!getConfig().getBoolean("boussole-en-main", true)) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getItem() == null || e.getItem().getType() != Material.COMPASS) return;
        if (!e.getPlayer().hasPermission("astrolabe.menu")) return;
        e.setCancelled(true);
        ouvrir(e.getPlayer());
    }

    public Police police() {
        return police;
    }

    public MenuNavigation.Images images() {
        return images;
    }

    public List<Destination> destinations() {
        return destinations;
    }

    public Maisons maisons() {
        return maisons;
    }

    public Voyage voyage() {
        return voyage;
    }
}
