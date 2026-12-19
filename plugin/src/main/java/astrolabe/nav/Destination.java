package astrolabe.nav;

import org.bukkit.Material;

/** Un monde de ce serveur (monde) ou un autre serveur du réseau (serveur). joueursDemo &gt; 0 force le nombre affiché. */
public record Destination(String id, String nom, String sousTitre, String description, Material icone,
                          String monde, String serveur, int joueursDemo) {

    public boolean distante() {
        return serveur != null && !serveur.isBlank();
    }
}
