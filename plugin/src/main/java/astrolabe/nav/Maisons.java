package astrolabe.nav;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/** Les maisons de chaque joueur, dans maisons.yml. */
public final class Maisons {

    private final File fichier;
    private final Logger log;
    private final Map<UUID, List<Maison>> parJoueur = new HashMap<>();

    public Maisons(File fichier, Logger log) {
        this.fichier = fichier;
        this.log = log;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(fichier);
        for (String id : y.getKeys(false)) {
            List<Maison> liste = new ArrayList<>();
            for (Map<?, ?> m : y.getMapList(id)) {
                World monde = Bukkit.getWorld(String.valueOf(m.get("monde")));
                if (monde == null) continue;
                Location l = new Location(monde, nombre(m, "x"), nombre(m, "y"), nombre(m, "z"),
                        (float) nombre(m, "yaw"), (float) nombre(m, "pitch"));
                Material icone = Material.matchMaterial(String.valueOf(m.get("icone")));
                liste.add(new Maison(String.valueOf(m.get("nom")), l, icone == null ? Material.RED_BED : icone));
            }
            parJoueur.put(UUID.fromString(id), liste);
        }
    }

    private static double nombre(Map<?, ?> m, String cle) {
        return m.get(cle) instanceof Number n ? n.doubleValue() : 0;
    }

    public List<Maison> de(UUID joueur) {
        return parJoueur.computeIfAbsent(joueur, k -> new ArrayList<>());
    }

    public void ajouter(UUID joueur, Maison m) {
        de(joueur).add(m);
        enregistrer();
    }

    public void remplacer(UUID joueur, int i, Maison m) {
        de(joueur).set(i, m);
        enregistrer();
    }

    public void retirer(UUID joueur, int i) {
        de(joueur).remove(i);
        enregistrer();
    }

    private void enregistrer() {
        YamlConfiguration y = new YamlConfiguration();
        parJoueur.forEach((id, liste) -> {
            List<Map<String, Object>> sortie = new ArrayList<>();
            for (Maison m : liste) {
                Location l = m.lieu();
                Map<String, Object> o = new HashMap<>();
                o.put("nom", m.nom());
                o.put("monde", l.getWorld().getName());
                o.put("x", l.getX());
                o.put("y", l.getY());
                o.put("z", l.getZ());
                o.put("yaw", l.getYaw());
                o.put("pitch", l.getPitch());
                o.put("icone", m.icone().getKey().toString());
                sortie.add(o);
            }
            if (!sortie.isEmpty()) y.set(id.toString(), sortie);
        });
        try {
            y.save(fichier);
        } catch (IOException e) {
            log.warning("maisons.yml non enregistré : " + e.getMessage());
        }
    }
}
