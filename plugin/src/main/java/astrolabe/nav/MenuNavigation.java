package astrolabe.nav;

import astrolabe.Astrolabe;
import astrolabe.pack.Image;
import astrolabe.pack.Mobile;
import astrolabe.pack.Pack;
import astrolabe.ui.Menu;
import astrolabe.ui.Titre;
import astrolabe.ui.Titre.Alignement;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Le menu « Navigation » : une roue sans fin autour d'un cadran. On la tourne à la molette, en cliquant
 * sur le cadran ou avec les touches 1 à 9 ; la ligne devant le repère est choisie et son objet tourne en 3D
 * au centre du cadran. Onglet Mondes : les mondes et serveurs. Onglet Homes : les homes du joueur.
 */
public final class MenuNavigation extends Menu {

    public record Images(Image fondMondes, Image fondHomes, Image[] cadran, Image[] eclat, Image reflet, Image bouton,
                         Map<Material, Mobile> icones) {
    }

    public static final int CX = 240, CY = 122, RHO = 92, CADRAN = 68, ECLAT = 34;
    public static final int HAUT = CY - 84, BAS = CY + 68;
    public static final int Y_BOUTON = 203;
    static final double ALPHA = 12;
    static final int CENTRE = caseCoffre(4, 3);
    static final int FX = 22, FL = 118;
    public static final int MARGE_X = 80, MARGE_Y = 45;
    public static final Material NOUVEAU = Material.OAK_SIGN;
    public static final List<Material> ICONES_HOMES = List.of(Material.LANTERN, Material.CAMPFIRE, Material.IRON_PICKAXE,
            Material.WHEAT, Material.CRIMSON_FUNGUS, Material.CHORUS_FLOWER, NOUVEAU);

    static final TextColor OR = TextColor.color(0xd8b25a), OR_CLAIR = TextColor.color(0xf4dd8e),
            GRIS = TextColor.color(0x9a9aa6), BLANC = TextColor.color(0xf0f0f4), ENCRE = TextColor.color(0x2a1f0c),
            TERNE = TextColor.color(0x74747f), ROUGE = TextColor.color(0x7a1c16);
    private static final int OUVERTURE = 20, ROTATION = 15, REVELE = 14;
    /** Pour filmer une démo image par image : -Dastrolabe.ralenti=N fait durer chaque image N ticks. */
    private static final int RALENTI = Integer.getInteger("astrolabe.ralenti", 1);

    enum Onglet { MONDES, HOMES }

    private record Ligne(Material icone, String nom) {
    }

    private final Astrolabe plugin;
    private Onglet onglet = Onglet.MONDES;
    private double pos, depart;
    private int cible, pas = -1, duree;
    private int calme = -1, apparition, rotation, centreVu = -1, image;

    public MenuNavigation(Astrolabe plugin, Player joueur) {
        super(joueur);
        this.plugin = plugin;
        List<Destination> d = plugin.destinations();
        for (int i = 0; i < d.size(); i++)
            if (!d.get(i).distante() && joueur.getWorld().getName().equals(d.get(i).monde())) cible = i;
        lancer();
    }

    private void lancer() {
        pos = cible - 4;
        depart = pos;
        duree = OUVERTURE;
        pas = 0;
        calme = -1;
    }

    private List<Ligne> lignes() {
        List<Ligne> l = new ArrayList<>();
        if (onglet == Onglet.MONDES) {
            for (Destination d : plugin.destinations()) l.add(new Ligne(d.icone(), d.nom()));
        } else {
            for (Maison m : homes()) l.add(new Ligne(m.icone(), m.nom()));
            if (homes().size() < plugin.limiteMaisons(joueur)) l.add(new Ligne(NOUVEAU, "Nouveau home"));
        }
        return l;
    }

    private List<Maison> homes() {
        return plugin.maisons().de(joueur.getUniqueId());
    }

    private int courant() {
        int n = lignes().size();
        return n == 0 ? 0 : Math.floorMod((int) Math.round(pos), n);
    }

    private static double ressort(double t) {
        double c = 1.6;
        return 1 + (c + 1) * Math.pow(t - 1, 3) + c * Math.pow(t - 1, 2);
    }

    public void tournerDe(int delta) {
        if (delta == 0 || lignes().isEmpty()) return;
        cible += delta;
        depart = pos;
        duree = ROTATION;
        pas = 0;
        calme = -1;
        joueur.playSound(joueur.getLocation(), Sound.UI_BUTTON_CLICK, 0.35f, 1.4f);
    }

    public void choisirDe(int i) {
        int n = lignes().size();
        if (n == 0) return;
        int d = Math.floorMod(i - courant(), n);
        tournerDe(d > n / 2 ? d - n : d);
    }

    @Override
    protected void molette(int sens) {
        tournerDe(sens);
    }

    @Override
    protected void touche(int n) {
        if (n < lignes().size()) choisirDe(n);
    }

    @Override
    protected void clicLibre(int c) {
        int dx = xCase(c) - CX, dy = yCase(c) - CY;
        int sens;
        if (dx > 30 && Math.abs(dy) < dx * 1.4) sens = (int) Math.round(Math.toDegrees(Math.atan2(dy, dx)) / ALPHA);
        else sens = dy != 0 ? Integer.signum(dy) : dx < 0 ? -1 : 1;
        tournerDe(sens);
    }

    @Override
    protected void tick(int n) {
        if (n % RALENTI != 0) return;
        image++;
        boolean redessiner = false;
        if (pas >= 0) {
            pas++;
            double avant = pos;
            pos = pas >= duree ? cible : depart + (cible - depart) * ressort((double) pas / duree);
            if (Math.round(avant) != Math.round(pos))
                joueur.playSound(joueur.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.3f, 1.9f);
            if (pas >= duree) {
                pas = -1;
                calme = 0;
                joueur.playSound(joueur.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.5f);
            }
            redessiner = true;
        } else if (calme >= 0 && calme < REVELE) {
            calme++;
            redessiner = true;
        }
        int c = courant();
        if (c != centreVu) {
            centreVu = c;
            apparition = 0;
        } else {
            apparition++;
        }
        rotation += apparition < Pack.TAILLES.length ? 2 : image % 2;
        if (redessiner || apparition <= plugin.images().eclat().length) ouvrir();
        else changer(CENTRE, objetCentre());
    }

    private ItemStack objetCentre() {
        List<Ligne> l = lignes();
        if (l.isEmpty()) return objet("vide", null);
        Material m = affichable(l.get(courant()).icone());
        int s = Math.min(apparition, Pack.TAILLES.length - 1);
        String modele = "tourne/" + m.getKey().getKey() + "_" + s + "_" + Math.floorMod(rotation, Pack.ROTATIONS);
        return image(modele);
    }

    private Material affichable(Material m) {
        return plugin.images().icones().containsKey(m) ? m : Material.LANTERN;
    }

    @Override
    protected Component dessiner() {
        Images img = plugin.images();
        Titre t = new Titre(plugin.police());
        if (!Boolean.getBoolean("astrolabe.sansfond"))
            t.image(onglet == Onglet.MONDES ? img.fondMondes() : img.fondHomes(), -MARGE_X);
        Image[] cadran = img.cadran();
        t.image(cadran[Math.floorMod((int) Math.round(-pos * ALPHA), cadran.length)], CX - CADRAN);
        if (apparition < img.eclat().length) t.image(img.eclat()[apparition], CX - ECLAT);
        if (calme >= 0 && calme < 12) t.image(img.reflet(), CX + RHO - 18 + calme * 11);
        roue(t, img);
        t.texte("Mondes", 171, 63, onglet == Onglet.MONDES ? OR_CLAIR : GRIS, Alignement.CENTRE);
        t.texte("Homes", 171, 183, onglet == Onglet.HOMES ? OR_CLAIR : GRIS, Alignement.CENTRE);
        for (int c = 0; c < 3; c++) {
            poser(caseCoffre(c, 0), objet("vide", null), k -> changerOnglet(Onglet.MONDES));
            poser(CASES + 18 + c, objet("vide", null), k -> changerOnglet(Onglet.HOMES));
        }
        if (!lignes().isEmpty()) {
            if (onglet == Onglet.MONDES) mondes(t, img);
            else homes(t, img);
        }
        return t.construire();
    }

    private void roue(Titre t, Images img) {
        List<Ligne> l = lignes();
        int n = l.size();
        if (n == 0) return;
        int base = (int) Math.floor(pos);
        for (int k = base - 5; k <= base + 5; k++) {
            double d = k - pos;
            if (d < -n / 2.0 || d >= n / 2.0 || Math.abs(d) > 3.6) continue;
            double a = Math.toRadians(d * ALPHA);
            double f = Math.max(0.35, 1 - 0.18 * Math.abs(d));
            int x = (int) Math.round(CX + RHO * Math.cos(a) + 5 * Math.max(0, 1 - Math.abs(d)));
            int y = (int) Math.round(CY + RHO * Math.sin(a)) - 8;
            Ligne ligne = l.get(Math.floorMod(k, n));
            t.mobile(img.icones().get(affichable(ligne.icone())), x, y, teinte(NamedTextColor.WHITE, f));
            boolean choisi = Math.abs(d) < 0.5;
            t.texte(ligne.nom(), x + 20, y + 5, choisi ? OR_CLAIR : teinte(BLANC, f));
        }
    }

    private static TextColor teinte(TextColor c, double f) {
        return TextColor.color((int) (c.red() * f), (int) (c.green() * f), (int) (c.blue() * f));
    }

    /** Les lignes de la fiche s'affichent une à une quand la roue s'arrête. */
    private final class Fiche {
        private final Titre t;
        private int n, visibles;

        Fiche(Titre t) {
            this.t = t;
            visibles = calme < 0 ? 2 : 2 + calme / 2;
        }

        Fiche texte(String s, int y, TextColor c, int x, Alignement a) {
            if (s != null && n++ < visibles) t.texte(s, x, y, c, a);
            return this;
        }

        Fiche texte(String s, int y, TextColor c) {
            return texte(s, y, c, FX, Alignement.GAUCHE);
        }

        Fiche paragraphe(String s, int y) {
            if (s != null) for (String l : couper(s, FL)) texte(l, (y += 10) - 10, GRIS);
            return this;
        }

        void valeur(String cle, String valeur) {
            if (cle != null && texte(cle, 146, TERNE).n <= visibles) t.texte(valeur, FX + FL, 146, BLANC, Alignement.DROITE);
        }
    }

    private void bouton(Titre t, Images img, int col, String texte, TextColor c, Runnable action) {
        int gauche = 160 + 18 * col - 1 + 3 * (col - 3);
        t.image(img.bouton(), gauche);
        t.texte(texte, gauche + 27, Y_BOUTON + 5, c, Alignement.CENTRE);
        for (int k = 0; k < 3; k++) poser(BARRE + col + k, objet("vide", null), x -> action.run());
    }

    private void mondes(Titre t, Images img) {
        Destination d = plugin.destinations().get(courant());
        boolean ici = !d.distante() && joueur.getWorld().getName().equals(d.monde());
        int n = joueurs(d);
        new Fiche(t).texte(d.nom(), 68, BLANC).texte(d.sousTitre() == null ? null : d.sousTitre().toUpperCase(Locale.ROOT), 80, OR)
                .paragraphe(d.description(), 104).valeur(n >= 0 ? "Joueurs" : null, nombre(n));
        Runnable rejoindre = ici ? () -> { } : () -> rejoindre(d);
        poser(CENTRE, objetCentre(), k -> rejoindre.run());
        bouton(t, img, 3, ici ? "Tu es ici" : "Rejoindre", ENCRE, rejoindre);
    }

    private static String nombre(int n) {
        return String.format(Locale.ROOT, "%,d", n).replace(',', ' ');
    }

    private void homes(Titre t, Images img) {
        List<Maison> liste = homes();
        int i = courant();
        if (i >= liste.size()) {
            int limite = plugin.limiteMaisons(joueur);
            new Fiche(t).texte("Nouveau home", 68, BLANC).texte("ICI", 80, OR)
                    .paragraphe("Enregistre ta position pour y revenir d'un clic.", 104)
                    .valeur("Homes", liste.size() + " / " + (limite == Integer.MAX_VALUE ? "∞" : limite));
            poser(CENTRE, objetCentre(), k -> nouveau());
            bouton(t, img, 3, "Créer ici", ENCRE, this::nouveau);
            return;
        }
        Maison m = liste.get(i);
        Location l = m.lieu();
        String monde = plugin.destinations().stream().filter(d -> l.getWorld().getName().equals(d.monde()))
                .map(Destination::nom).findFirst().orElse(l.getWorld().getName());
        new Fiche(t).texte(m.nom(), 68, BLANC).texte(monde.toUpperCase(Locale.ROOT), 80, OR)
                .texte("X " + l.getBlockX() + "   Y " + l.getBlockY() + "   Z " + l.getBlockZ(), 104, GRIS)
                .valeur("Distance", distance(l));
        Runnable aller = () -> {
            joueur.closeInventory();
            plugin.voyage().partir(joueur, m.nom(), m::lieu);
        };
        poser(CENTRE, objetCentre(), k -> aller.run());
        bouton(t, img, 0, "Renommer", ENCRE, () -> renommer(i));
        bouton(t, img, 3, "Y aller", ENCRE, aller);
        bouton(t, img, 6, "Supprimer", ROUGE, () -> supprimer(i));
    }

    public void allerAuxHomes() {
        onglet = Onglet.HOMES;
        cible = 0;
        lancer();
    }

    private void changerOnglet(Onglet o) {
        if (onglet == o) return;
        onglet = o;
        cible = 0;
        centreVu = -1;
        lancer();
        joueur.playSound(joueur.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.5f, 1.2f);
        ouvrir();
    }

    private List<String> couper(String texte, int largeur) {
        List<String> lignes = new ArrayList<>();
        StringBuilder l = new StringBuilder();
        for (String mot : texte.split(" ")) {
            String essai = l.isEmpty() ? mot : l + " " + mot;
            if (plugin.police().largeur(essai) > largeur && !l.isEmpty()) {
                lignes.add(l.toString());
                l = new StringBuilder(mot);
            } else {
                l = new StringBuilder(essai);
            }
        }
        if (!l.isEmpty()) lignes.add(l.toString());
        return lignes.subList(0, Math.min(3, lignes.size()));
    }

    private int joueurs(Destination d) {
        if (d.joueursDemo() > 0) return d.joueursDemo();
        if (d.distante()) return plugin.voyage().joueurs(d.serveur());
        World w = Bukkit.getWorld(d.monde());
        return w == null ? -1 : w.getPlayers().size();
    }

    private void rejoindre(Destination d) {
        joueur.closeInventory();
        if (d.distante()) {
            plugin.voyage().serveur(joueur, d.serveur());
            return;
        }
        plugin.voyage().partir(joueur, d.nom(), () -> {
            World w = Bukkit.getWorld(d.monde());
            return w == null ? null : w.getSpawnLocation().add(0.5, 0, 0.5);
        });
    }

    private String distance(Location l) {
        if (l.getWorld() != joueur.getWorld()) return "autre monde";
        int d = (int) Math.round(l.distance(joueur.getLocation()));
        return d < 1000 ? d + " m" : String.format(Locale.FRANCE, "%.1f km", d / 1000.0);
    }

    private void nouveau() {
        demanderNom("Nouveau home", "Home", nom -> {
            plugin.maisons().ajouter(joueur.getUniqueId(), new Maison(nom, joueur.getLocation(), iconeDuLieu()));
            choisirDe(homes().size() - 1);
            joueur.playSound(joueur.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
            ouvrir();
        });
    }

    private Material iconeDuLieu() {
        return switch (joueur.getWorld().getEnvironment()) {
            case NETHER -> Material.CRIMSON_FUNGUS;
            case THE_END -> Material.CHORUS_FLOWER;
            default -> Material.LANTERN;
        };
    }

    private void renommer(int i) {
        Maison m = homes().get(i);
        demanderNom("Renommer « " + m.nom() + " »", m.nom(), nom -> {
            plugin.maisons().remplacer(joueur.getUniqueId(), i, new Maison(nom, m.lieu(), m.icone()));
            ouvrir();
        });
    }

    private void supprimer(int i) {
        Maison m = homes().get(i);
        Dialog d = Dialog.create(b -> b.empty()
                .base(DialogBase.builder(Component.text("Supprimer « " + m.nom() + " » ?"))
                        .body(List.of(DialogBody.plainMessage(Component.text("Le home sera oublié. Le lieu ne change pas."))))
                        .build())
                .type(DialogType.confirmation(
                        ActionButton.builder(Component.text("Supprimer", NamedTextColor.RED))
                                .action(rappel(() -> {
                                    plugin.maisons().retirer(joueur.getUniqueId(), i);
                                    centreVu = -1;
                                    ouvrir();
                                })).build(),
                        ActionButton.builder(Component.text("Garder")).action(rappel(this::ouvrir)).build())));
        joueur.showDialog(d);
    }

    private void demanderNom(String titre, String initial, Consumer<String> suite) {
        Dialog d = Dialog.create(b -> b.empty()
                .base(DialogBase.builder(Component.text(titre))
                        .inputs(List.of(DialogInput.text("nom", Component.text("Nom")).initial(initial).maxLength(24).build()))
                        .build())
                .type(DialogType.confirmation(
                        ActionButton.builder(Component.text("Valider")).action(DialogAction.customClick((vue, qui) -> {
                            String nom = vue.getText("nom");
                            if (nom == null || nom.isBlank()) nom = initial;
                            String n = nom.strip();
                            Bukkit.getScheduler().runTask(plugin, () -> suite.accept(n));
                        }, ClickCallback.Options.builder().build())).build(),
                        ActionButton.builder(Component.text("Annuler")).action(rappel(this::ouvrir)).build())));
        joueur.showDialog(d);
    }

    private DialogAction rappel(Runnable r) {
        return DialogAction.customClick((vue, qui) -> Bukkit.getScheduler().runTask(plugin, r), ClickCallback.Options.builder().build());
    }
}
