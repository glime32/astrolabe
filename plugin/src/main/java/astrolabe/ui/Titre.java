package astrolabe.ui;

import astrolabe.pack.Image;
import astrolabe.pack.Mobile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Assemble le titre d'un menu : des images et des textes placés en coordonnées d'écran
 * (480 × 270 pixels de GUI). Le curseur suit l'avance de chaque morceau.
 */
public final class Titre {

    public enum Alignement { GAUCHE, CENTRE, DROITE }

    private final Police police;
    private final TextComponent.Builder morceaux = Component.text();
    private int curseur = Police.TITRE_X;

    public Titre(Police police) {
        this.police = police;
    }

    private void allerA(int x) {
        morceaux.append(police.decalage(x - curseur));
        curseur = x;
    }

    public Titre image(Image image, int x) {
        for (Image.Tuile t : image.tuiles()) {
            allerA(x + t.dx());
            morceaux.append(Component.text(t.caractere()).font(Police.IMAGES).color(NamedTextColor.WHITE));
            curseur += t.avance();
        }
        return this;
    }

    /** Pose une image mobile avec son coin haut gauche en (x, y). */
    public Titre mobile(Mobile m, int x, int y) {
        return mobile(m, x, y, NamedTextColor.WHITE);
    }

    /** La couleur multiplie l'image : du gris l'assombrit. */
    public Titre mobile(Mobile m, int x, int y, TextColor teinte) {
        allerA(x);
        morceaux.append(Component.text(m.a(y)).font(Police.IMAGES).color(teinte));
        curseur += m.avance();
        return this;
    }

    public Titre texte(String s, int x, int y, TextColor couleur, Alignement a) {
        int w = police.largeur(s);
        int depart = switch (a) {
            case GAUCHE -> x;
            case CENTRE -> x - w / 2;
            case DROITE -> x - w;
        };
        allerA(depart);
        morceaux.append(police.texte(s, y, couleur));
        curseur += w;
        return this;
    }

    public Titre texte(String s, int x, int y, TextColor couleur) {
        return texte(s, x, y, couleur, Alignement.GAUCHE);
    }

    public Component construire() {
        allerA(Police.TITRE_X);
        return morceaux.build();
    }
}
