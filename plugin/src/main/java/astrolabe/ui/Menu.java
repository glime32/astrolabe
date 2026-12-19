package astrolabe.ui;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Un menu de coffre à 4 rangs dont le titre dessine tout l'écran. Avec 4 rangs, le centre de l'écran, où le jeu
 * pose la souris à l'ouverture, tombe entre le coffre et le sac : aucune case n'est survolée.
 * Le sac du joueur est rangé pendant que le menu est ouvert : ses 36 cases deviennent des cases du menu
 * (cases 36 à 71 de la vue). Le contenu rangé est gardé dans les données du joueur jusqu'à la fermeture.
 * Changer le titre demande de rouvrir le menu : on garde le même objet et on recopie les cases.
 */
public abstract class Menu implements InventoryHolder {

    public static final int CASES = 36, TOUTES = 72, BARRE = CASES + 27;
    static final NamespacedKey RANGE = new NamespacedKey("astrolabe", "sac_range"), UI = new NamespacedKey("astrolabe", "ui");

    protected final Player joueur;
    private Inventory inventaire;
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
    private boolean reouverture;
    private boolean range;

    protected Menu(Player joueur) {
        this.joueur = joueur;
    }

    /** Remplit les cases et renvoie le titre de l'écran. */
    protected abstract Component dessiner();

    /** Appelé à chaque tick tant que le menu est ouvert. */
    protected void tick(int n) {
    }

    protected void ferme() {
    }

    /** Touche 1 à 9 appuyée au-dessus du menu (0 pour la touche 1). */
    protected void touche(int n) {
    }

    /** Un cran de molette au-dessus d'une case : +1 vers le bas, -1 vers le haut. */
    protected void molette(int sens) {
    }

    /** Clic sur une case sans action propre. */
    protected void clicLibre(int c) {
    }

    public final void ouvrir() {
        if (!range) ranger();
        actions.clear();
        Inventory ancien = inventaire;
        inventaire = Bukkit.createInventory(this, CASES, Component.empty());
        ItemStack[] bas = new ItemStack[TOUTES - CASES];
        this.bas = bas;
        Component titre = dessiner();
        if (molette) for (int c = 0; c < CASES; c++) if (inventaire.getItem(c) == null) inventaire.setItem(c, vide());
        Inventory neuf = Bukkit.createInventory(this, CASES, titre);
        neuf.setContents(inventaire.getContents());
        inventaire = neuf;
        PlayerInventory sac = joueur.getInventory();
        for (int i = 0; i < bas.length; i++) sac.setItem(indexSac(CASES + i), bas[i] == null && molette ? vide() : bas[i]);
        reouverture = ancien != null && joueur.getOpenInventory().getTopInventory().getHolder() == this;
        joueur.openInventory(inventaire);
        reouverture = false;
    }

    private ItemStack[] bas;

    public boolean enReouverture() {
        return reouverture;
    }

    /** Case de la vue (0 à 71) vers l'index du sac du joueur : 36 à 62 → 9 à 35, la barre 63 à 71 → 0 à 8. */
    static int indexSac(int c) {
        return c < BARRE ? c - CASES + 9 : c - BARRE;
    }

    protected void poser(int c, ItemStack objet, Consumer<ClickType> action) {
        marquer(objet);
        if (c < CASES) inventaire.setItem(c, objet);
        else bas[c - CASES] = objet;
        if (action != null) actions.put(c, action);
        else actions.remove(c);
    }

    /** Change une case du coffre sans rouvrir l'écran (aucun clignotement). */
    protected void changer(int c, ItemStack objet) {
        inventaire.setItem(c, marquer(objet));
    }

    void clic(int c, ClickType type) {
        Consumer<ClickType> a = actions.get(c);
        if (a != null) a.accept(type);
        else clicLibre(c);
    }

    void tickInterne(int n) {
        tick(n);
    }

    void toucheInterne(int n) {
        touche(n);
    }

    void moletteInterne(int sens) {
        molette(sens);
    }

    void fermeInterne() {
        rendre(joueur);
        range = false;
        ferme();
    }

    public static int caseCoffre(int col, int rang) {
        return rang * 9 + col;
    }

    /** Centre d'une case de la vue, en pixels d'écran. */
    public static int xCase(int c) {
        return 168 + 18 * (c % 9);
    }

    public static int yCase(int c) {
        if (c < CASES) return Police.COFFRE_Y + 26 + 18 * (c / 9);
        if (c < BARRE) return Police.COFFRE_Y + 111 + 18 * ((c - CASES) / 9);
        return Police.COFFRE_Y + 169;
    }

    private void ranger() {
        rendre(joueur);
        PlayerInventory sac = joueur.getInventory();
        ItemStack[] contenu = sac.getStorageContents();
        for (int i = 0; i < contenu.length; i++) if (contenu[i] == null) contenu[i] = ItemStack.empty();
        joueur.getPersistentDataContainer().set(RANGE, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(contenu));
        sac.setStorageContents(new ItemStack[contenu.length]);
        range = true;
    }

    /** Remet le sac rangé ; ce qui est arrivé dans le sac entre-temps est ajouté par-dessus. */
    public static void rendre(Player p) {
        byte[] octets = p.getPersistentDataContainer().get(RANGE, PersistentDataType.BYTE_ARRAY);
        if (octets == null) return;
        PlayerInventory sac = p.getInventory();
        List<ItemStack> arrives = new ArrayList<>();
        for (ItemStack i : sac.getStorageContents())
            if (i != null && !i.isEmpty() && !i.getPersistentDataContainer().has(UI)) arrives.add(i);
        sac.setStorageContents(ItemStack.deserializeItemsFromBytes(octets));
        p.getPersistentDataContainer().remove(RANGE);
        for (ItemStack reste : sac.addItem(arrives.toArray(ItemStack[]::new)).values())
            p.getWorld().dropItemNaturally(p.getLocation(), reste);
    }

    public static boolean aRange(Player p) {
        return p.getPersistentDataContainer().has(RANGE);
    }

    private static ItemStack marquer(ItemStack i) {
        i.editPersistentDataContainer(d -> d.set(UI, PersistentDataType.BOOLEAN, true));
        return i;
    }

    /**
     * Avec la molette, chaque case porte un sac (bundle) invisible : le jeu envoie alors les crans de molette
     * au serveur, mais dessine la petite barre de remplissage du sac sous chaque case.
     */
    public static boolean molette;

    private static ItemStack vide() {
        ItemStack i = ItemStack.of(molette ? Material.BUNDLE : Material.PAPER);
        i.setData(DataComponentTypes.ITEM_MODEL, Key.key("astrolabe", "vide"));
        if (molette) i.setData(DataComponentTypes.BUNDLE_CONTENTS,
                BundleContents.bundleContents(Collections.nCopies(8, ItemStack.of(Material.PAPER))));
        return marquer(nomme(i, null));
    }

    /** Un objet du pack sans sac ni infobulle : pas de barre sous la case, mais pas de molette dessus. */
    public static ItemStack image(String modele) {
        ItemStack i = ItemStack.of(Material.PAPER);
        i.setData(DataComponentTypes.ITEM_MODEL, Key.key("astrolabe", modele));
        return marquer(nomme(i, null));
    }

    /** Un objet du pack (astrolabe:&lt;modele&gt;) avec un nom affiché au survol, ou sans infobulle. */
    public static ItemStack objet(String modele, Component nom) {
        ItemStack i = vide();
        i.setData(DataComponentTypes.ITEM_MODEL, Key.key("astrolabe", modele));
        return nomme(i, nom);
    }

    public static ItemStack nomme(ItemStack i, Component nom) {
        if (nom == null) {
            i.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        } else {
            i.setData(DataComponentTypes.ITEM_NAME, nom.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        return i;
    }

    @Override
    public Inventory getInventory() {
        return inventaire;
    }
}
