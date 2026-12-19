package astrolabe.ui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/**
 * Mesure et place du texte dans le titre d'un menu.
 * Le titre d'un coffre est dessiné à (8, 6) du coin du coffre ; tout le reste se fait
 * avec des espaces négatifs (police astrolabe:espace) et des polices décalées en hauteur.
 */
public final class Police {

    public static final Key ESPACE = Key.key("astrolabe", "espace");
    public static final Key IMAGES = Key.key("astrolabe", "images");

    /** Coin haut gauche du coffre de 4 rangs, en pixels de GUI, sur un écran de 480 × 270. */
    public static final int COFFRE_X = 152, COFFRE_Y = 42;
    /** Origine du titre sur l'écran de référence. */
    public static final int TITRE_X = COFFRE_X + 8, TITRE_Y = COFFRE_Y + 6;

    /** Avances disponibles dans la police d'espaces : ±1, ±2, ±4 … ±1024. */
    static final int PUISSANCES = 11;

    private final Map<Integer, Integer> avances = new HashMap<>();
    private final TreeSet<Integer> lignes = new TreeSet<>();

    public Police() {
        try (InputStream in = Police.class.getResourceAsStream("/largeurs.txt")) {
            if (in == null) throw new IllegalStateException("largeurs.txt absent du jar");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String l; (l = r.readLine()) != null; ) {
                String[] p = l.split(" ");
                avances.put(Integer.parseInt(p[0], 16), Integer.parseInt(p[1]));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public int largeur(String texte) {
        int w = 0;
        for (int i = 0; i < texte.length(); ) {
            int cp = texte.codePointAt(i);
            w += avances.getOrDefault(cp, 6);
            i += Character.charCount(cp);
        }
        return w;
    }

    /** Caractère de la police d'espaces pour l'avance 2^k (positive) ou -2^k (négative). */
    static char espace(int k, boolean negatif) {
        return (char) ((negatif ? 0xF800 : 0xF820) + k);
    }

    public Component decalage(int px) {
        if (px == 0) return Component.empty();
        StringBuilder s = new StringBuilder();
        int reste = Math.abs(px);
        for (int k = PUISSANCES - 1; k >= 0; k--) {
            while (reste >= 1 << k) {
                s.append(espace(k, px < 0));
                reste -= 1 << k;
            }
        }
        return Component.text(s.toString()).font(ESPACE);
    }

    /** Police du texte ordinaire dont le haut des lettres tombe à la hauteur y de l'écran. */
    public Key ligne(int y) {
        lignes.add(y);
        return Key.key("astrolabe", "ligne_" + y);
    }

    public Iterable<Integer> lignesUtilisees() {
        return lignes;
    }

    public Component texte(String s, int y, TextColor couleur) {
        return Component.text(s).font(ligne(y)).color(couleur == null ? NamedTextColor.WHITE : couleur);
    }
}
