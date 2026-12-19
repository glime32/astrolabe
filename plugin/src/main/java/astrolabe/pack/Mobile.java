package astrolabe.pack;

/** Une petite image qu'on peut poser à toute hauteur entre yMin et yMax : un caractère par hauteur. */
public record Mobile(String nom, int yMin, char[] parHauteur, int largeur, int hauteur) {

    public char a(int y) {
        int i = Math.clamp(y - yMin, 0, parHauteur.length - 1);
        return parHauteur[i];
    }

    public int avance() {
        return largeur + 1;
    }
}
