package astrolabe.pack;

import java.util.List;

/**
 * Une image du pack dessinée comme du texte, son haut à la hauteur y de l'écran.
 * Une police n'accepte pas d'image de plus de 256 px : les grandes sont coupées en tuiles.
 */
public record Image(String nom, List<Tuile> tuiles, int largeur, int hauteur, int y) {

    /** Un caractère de la police, décalé de dx depuis le bord gauche de l'image. */
    public record Tuile(char caractere, int dx, int avance) {
    }
}
