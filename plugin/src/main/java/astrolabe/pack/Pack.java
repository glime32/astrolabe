package astrolabe.pack;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import astrolabe.ui.Police;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Fabrique le pack de ressources à partir du dossier pack/ du jar.
 * pack/gui/*.png deviennent des caractères de la police astrolabe:images,
 * pack/item/*.png des modèles d'objet astrolabe:&lt;nom&gt; (avec leur .mcmeta s'il y en a).
 */
public final class Pack {

    public static final int LIGNE_MIN = Police.TITRE_Y - 1, LIGNE_MAX = 262;
    private static final int MAX = 256;
    private static final Gson GSON = new Gson();

    private final Map<String, byte[]> sources;
    private final Map<String, byte[]> fichiers = new LinkedHashMap<>();
    private final Map<String, Image> images = new LinkedHashMap<>();
    private final JsonArray glyphes = new JsonArray();
    private char prochain = '\uE000';
    private byte[] zip;
    private byte[] sha1;

    public Pack(File jar) throws IOException {
        Map<String, byte[]> sources = new LinkedHashMap<>();
        try (JarFile j = new JarFile(jar)) {
            Enumeration<JarEntry> e = j.entries();
            while (e.hasMoreElements()) {
                JarEntry entree = e.nextElement();
                if (entree.isDirectory() || !entree.getName().startsWith("pack/")) continue;
                try (InputStream in = j.getInputStream(entree)) {
                    sources.put(entree.getName().substring(5), in.readAllBytes());
                }
            }
        }
        for (var s : sources.entrySet()) {
            String chemin = s.getKey();
            if (chemin.startsWith("item/") && chemin.endsWith(".png")) objet(chemin.substring(5, chemin.length() - 4), s.getValue(), sources.get(chemin + ".mcmeta"));
            else if (chemin.startsWith("minecraft/")) fichiers.put("assets/" + chemin, s.getValue());
            else if (!chemin.startsWith("gui/") && !chemin.endsWith(".mcmeta")) fichiers.put("assets/astrolabe/" + chemin, s.getValue());
        }
        for (var s : sources.entrySet()) {
            String chemin = s.getKey();
            if (chemin.startsWith("gui/") && chemin.endsWith(".png")) fichiers.put("assets/astrolabe/textures/" + chemin, s.getValue());
        }
        this.sources = sources;
    }

    /** Déclare une image du dossier gui/ dont le haut sera à la hauteur y de l'écran. */
    public Image image(String nom, int y) throws IOException {
        return image(nom, y, 1);
    }

    /** Image agrandie e fois (pixels nets), haut à la hauteur y ; 256 px au plus avant agrandissement. */
    public Image image(String nom, int y, int e) throws IOException {
        if (e == 1) return imageTuilee(nom, y);
        String cle = nom + "@" + y + "x" + e;
        Image deja = images.get(cle);
        if (deja != null) return deja;
        byte[] png = sources.get("gui/" + nom + ".png");
        if (png == null) throw new IOException("image absente du pack : " + nom);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        int h = img.getHeight() * e, ascent = Police.TITRE_Y + 7 - y;
        if (ascent > h) throw new IOException(nom + " : trop haut pour y = " + y);
        char car = prochain++;
        JsonObject g = new JsonObject();
        g.addProperty("type", "bitmap");
        g.addProperty("file", "astrolabe:gui/" + nom + ".png");
        g.addProperty("height", h);
        g.addProperty("ascent", ascent);
        JsonArray chars = new JsonArray();
        chars.add(String.valueOf(car));
        g.add("chars", chars);
        glyphes.add(g);
        int w = largeurVisible(img) * e;
        Image i = new Image(nom, List.of(new Image.Tuile(car, 0, w + 1)), w, h, y);
        images.put(cle, i);
        return i;
    }

    private Image imageTuilee(String nom, int y) throws IOException {
        String cle = nom + "@" + y;
        Image deja = images.get(cle);
        if (deja != null) return deja;
        byte[] png = sources.get("gui/" + nom + ".png");
        if (png == null) throw new IOException("image absente du pack : " + nom);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        int w = img.getWidth(), h = img.getHeight();
        int colonnes = (w + MAX - 1) / MAX, rangs = (h + MAX - 1) / MAX;
        int tw = (w + colonnes - 1) / colonnes, th = (h + rangs - 1) / rangs;
        List<Image.Tuile> tuiles = new ArrayList<>();
        for (int r = 0; r < rangs; r++) {
            for (int c = 0; c < colonnes; c++) {
                BufferedImage t = img.getSubimage(c * tw, r * th, Math.min(tw, w - c * tw), Math.min(th, h - r * th));
                int visible = largeurVisible(t);
                if (visible == 0) continue;
                String fichier = colonnes * rangs == 1 ? nom : nom + "." + r + "." + c;
                if (colonnes * rangs > 1) {
                    fichiers.remove("assets/astrolabe/textures/gui/" + nom + ".png");
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    ImageIO.write(t, "png", out);
                    fichiers.put("assets/astrolabe/textures/gui/" + fichier + ".png", out.toByteArray());
                }
                int ascent = Police.TITRE_Y + 7 - (y + r * th);
                if (ascent > t.getHeight()) throw new IOException(nom + " : trop haut pour y = " + y + " (ajouter du vide en bas)");
                char car = prochain++;
                JsonObject g = new JsonObject();
                g.addProperty("type", "bitmap");
                g.addProperty("file", "astrolabe:gui/" + fichier + ".png");
                g.addProperty("height", t.getHeight());
                g.addProperty("ascent", ascent);
                JsonArray chars = new JsonArray();
                chars.add(String.valueOf(car));
                g.add("chars", chars);
                glyphes.add(g);
                tuiles.add(new Image.Tuile(car, c * tw, visible + 1));
            }
        }
        Image i = new Image(nom, List.copyOf(tuiles), largeurVisible(img), h, y);
        images.put(cle, i);
        return i;
    }

    /** Déclare une image du dossier gui/ (256 px au plus) qu'on pourra poser à toute hauteur de yMin à yMax. */
    public Mobile mobile(String nom, int yMin, int yMax) throws IOException {
        byte[] png = sources.get("gui/" + nom + ".png");
        if (png == null) throw new IOException("image absente du pack : " + nom);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        int h = img.getHeight();
        yMin = Math.max(yMin, Police.TITRE_Y + 7 - h);
        char[] chars = new char[yMax - yMin + 1];
        for (int y = yMin; y <= yMax; y++) {
            char car = prochain++;
            if (car >= '\uF800') throw new IOException("trop d'images dans la police");
            JsonObject g = new JsonObject();
            g.addProperty("type", "bitmap");
            g.addProperty("file", "astrolabe:gui/" + nom + ".png");
            g.addProperty("height", h);
            g.addProperty("ascent", Police.TITRE_Y + 7 - y);
            JsonArray c = new JsonArray();
            c.add(String.valueOf(car));
            g.add("chars", c);
            glyphes.add(g);
            chars[y - yMin] = car;
        }
        return new Mobile(nom, yMin, chars, largeurVisible(img), h);
    }

    /** L'icône plate d'un objet du jeu (sa texture vanilla, 16 × 16), posable à toute hauteur de yMin à yMax. */
    public Mobile mobileVanilla(String objet, int yMin, int yMax) throws IOException {
        String chemin = (vanilla("/textures-objet.txt").contains(objet) ? "item/" : "block/") + objet;
        String fichier = "minecraft:" + chemin + ".png";
        Integer avance = avancesVanilla().get(chemin);
        if (avance == null) throw new IOException("texture inconnue du jeu : " + chemin);
        yMin = Math.max(yMin, Police.TITRE_Y + 7 - 16);
        char[] chars = new char[yMax - yMin + 1];
        for (int y = yMin; y <= yMax; y++) {
            char car = prochain++;
            if (car >= '\uF800') throw new IOException("trop d'images dans la police");
            JsonObject g = new JsonObject();
            g.addProperty("type", "bitmap");
            g.addProperty("file", fichier);
            g.addProperty("height", 16);
            g.addProperty("ascent", Police.TITRE_Y + 7 - y);
            JsonArray c = new JsonArray();
            c.add(String.valueOf(car));
            g.add("chars", c);
            glyphes.add(g);
            chars[y - yMin] = car;
        }
        return new Mobile(objet, yMin, chars, avance - 1, 16);
    }

    private Map<String, Integer> avancesVanilla;

    /** Le jeu mesure un glyphe jusqu'à sa dernière colonne visible : tools/largeurs-objet.py. */
    private Map<String, Integer> avancesVanilla() throws IOException {
        if (avancesVanilla != null) return avancesVanilla;
        avancesVanilla = new HashMap<>();
        try (InputStream in = Pack.class.getResourceAsStream("/largeurs-objet.txt")) {
            if (in == null) throw new IOException("largeurs-objet.txt absent du jar");
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = l.split(" ");
                if (p.length == 2) avancesVanilla.put(p[0], Integer.parseInt(p[1]));
            }
        }
        return avancesVanilla;
    }

    public static final int ROTATIONS = 30;
    public static final double[] TAILLES = {0.4, 1.2, 1.9, 2.3, 2.0};

    /**
     * Les modèles astrolabe:tourne/&lt;objet&gt;_&lt;taille&gt;_&lt;rotation&gt; : l'objet du jeu en 3D dans une case,
     * agrandi et tourné autour de l'axe vertical.
     */
    public void tournant(String objet) throws IOException {
        boolean plat = vanilla("/modeles-objet.txt").contains(objet);
        String parent = "minecraft:" + (plat ? "item/" : "block/") + objet;
        for (int s = 0; s < TAILLES.length; s++) {
            double e = TAILLES[s] * (plat ? 1 : 0.625);
            for (int r = 0; r < ROTATIONS; r++) {
                String nom = "tourne/" + objet + "_" + s + "_" + r;
                JsonObject gui = new JsonObject();
                JsonArray rot = new JsonArray();
                rot.add(plat ? 0 : 30);
                rot.add((plat ? 0 : 225) + 360.0 * r / ROTATIONS);
                rot.add(0);
                gui.add("rotation", rot);
                JsonArray tr = new JsonArray();
                tr.add(0); tr.add(0); tr.add(0);
                gui.add("translation", tr);
                JsonArray ech = new JsonArray();
                ech.add(e); ech.add(e); ech.add(e);
                gui.add("scale", ech);
                JsonObject display = new JsonObject();
                display.add("gui", gui);
                JsonObject modele = new JsonObject();
                modele.addProperty("parent", parent);
                modele.add("display", display);
                json("assets/astrolabe/models/item/" + nom + ".json", modele);
                JsonObject def = new JsonObject();
                JsonObject m = new JsonObject();
                m.addProperty("type", "minecraft:model");
                m.addProperty("model", "astrolabe:item/" + nom);
                def.add("model", m);
                def.addProperty("oversized_in_gui", true);
                json("assets/astrolabe/items/" + nom + ".json", def);
            }
        }
    }

    private final Map<String, java.util.Set<String>> listes = new java.util.HashMap<>();

    private java.util.Set<String> vanilla(String liste) throws IOException {
        java.util.Set<String> deja = listes.get(liste);
        if (deja != null) return deja;
        try (InputStream in = Pack.class.getResourceAsStream(liste)) {
            if (in == null) throw new IOException("liste absente : " + liste);
            java.util.Set<String> s = new java.util.HashSet<>(List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")));
            listes.put(liste, s);
            return s;
        }
    }

    public boolean contient(String nom) {
        return sources.containsKey("gui/" + nom + ".png");
    }

    private static int largeurVisible(BufferedImage img) {
        for (int x = img.getWidth() - 1; x >= 0; x--)
            for (int y = 0; y < img.getHeight(); y++)
                if ((img.getRGB(x, y) >>> 24) != 0) return x + 1;
        return 0;
    }

    private void objet(String nom, byte[] png, byte[] mcmeta) {
        fichiers.put("assets/astrolabe/textures/item/" + nom + ".png", png);
        if (mcmeta != null) fichiers.put("assets/astrolabe/textures/item/" + nom + ".png.mcmeta", mcmeta);
        JsonObject modele = new JsonObject();
        modele.addProperty("parent", "minecraft:item/generated");
        JsonObject tex = new JsonObject();
        tex.addProperty("layer0", "astrolabe:item/" + nom);
        modele.add("textures", tex);
        json("assets/astrolabe/models/item/" + nom + ".json", modele);
        JsonObject def = new JsonObject();
        JsonObject m = new JsonObject();
        m.addProperty("type", "minecraft:model");
        m.addProperty("model", "astrolabe:item/" + nom);
        def.add("model", m);
        json("assets/astrolabe/items/" + nom + ".json", def);
    }

    private void json(String chemin, JsonObject o) {
        fichiers.put(chemin, GSON.toJson(o).getBytes(StandardCharsets.UTF_8));
    }

    private boolean sansBarres;

    /**
     * Remplace le shader des aplats de l'interface pour ne plus dessiner la barre de remplissage des sacs.
     * Vaut pour tous les écrans du jeu : le fond noir des barres d'usure des outils disparaît aussi.
     * Seulement pour les versions dont on connaît le shader (formats 97 à 104).
     */
    public void sansBarres() {
        sansBarres = true;
    }

    public void construire() throws IOException {
        JsonObject meta = new JsonObject();
        JsonObject p = new JsonObject();
        p.addProperty("description", "Astrolabe : menu du serveur");
        JsonArray min = new JsonArray(); min.add(97); min.add(0);
        JsonArray max = new JsonArray(); max.add(999); max.add(0);
        p.add("min_format", min);
        p.add("max_format", max);
        meta.add("pack", p);
        if (sansBarres) {
            JsonArray entrees = new JsonArray();
            int[][] versions = {{97, 103}, {104, 104}};
            for (int[] v : versions) {
                String dossier = "barres_" + v[0];
                try (InputStream in = Pack.class.getResourceAsStream("/shaders/gui_" + v[0] + ".fsh")) {
                    if (in == null) throw new IOException("shader absent : gui_" + v[0]);
                    fichiers.put(dossier + "/assets/minecraft/shaders/core/gui.fsh", in.readAllBytes());
                }
                JsonObject e = new JsonObject();
                JsonArray de = new JsonArray(); de.add(v[0]); de.add(0);
                JsonArray a = new JsonArray(); a.add(v[1]); a.add(0);
                e.add("min_format", de);
                e.add("max_format", a);
                e.addProperty("directory", dossier);
                entrees.add(e);
            }
            JsonObject overlays = new JsonObject();
            overlays.add("entries", entrees);
            meta.add("overlays", overlays);
        }
        json("pack.mcmeta", meta);

        JsonObject police = new JsonObject();
        police.add("providers", glyphes);
        json("assets/astrolabe/font/images.json", police);

        JsonObject espace = new JsonObject();
        espace.addProperty("type", "space");
        JsonObject avances = new JsonObject();
        for (int k = 0; k < 11; k++) {
            avances.addProperty(String.valueOf((char) (0xF800 + k)), -(1 << k));
            avances.addProperty(String.valueOf((char) (0xF820 + k)), 1 << k);
        }
        espace.add("advances", avances);
        JsonObject pe = new JsonObject();
        JsonArray le = new JsonArray();
        le.add(espace);
        pe.add("providers", le);
        json("assets/astrolabe/font/espace.json", pe);

        JsonObject vanilla;
        try (InputStream in = Pack.class.getResourceAsStream("/polices-vanilla.json")) {
            vanilla = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
        }
        for (int y = LIGNE_MIN; y <= LIGNE_MAX; y++) {
            JsonArray fournis = new JsonArray();
            JsonObject espaceRef = new JsonObject();
            espaceRef.addProperty("type", "reference");
            espaceRef.addProperty("id", "minecraft:include/space");
            fournis.add(espaceRef);
            for (String n : new String[]{"nonlatin_european", "accented", "ascii"}) {
                JsonObject v = vanilla.getAsJsonObject(n);
                JsonObject b = new JsonObject();
                b.addProperty("type", "bitmap");
                b.addProperty("file", v.get("file").getAsString());
                b.addProperty("height", v.get("height").getAsInt());
                b.addProperty("ascent", v.get("ascent").getAsInt() + Police.TITRE_Y - y);
                b.add("chars", v.get("chars"));
                fournis.add(b);
            }
            JsonObject f = new JsonObject();
            f.add("providers", fournis);
            json("assets/astrolabe/font/ligne_" + y + ".json", f);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            for (var f : fichiers.entrySet()) {
                ZipEntry e = new ZipEntry(f.getKey());
                e.setTime(0);
                z.putNextEntry(e);
                z.write(f.getValue());
                z.closeEntry();
            }
        }
        zip = out.toByteArray();
        try {
            sha1 = MessageDigest.getInstance("SHA-1").digest(zip);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public byte[] zip() {
        return zip;
    }

    public byte[] sha1() {
        return sha1;
    }

    public String sha1Hex() {
        StringBuilder s = new StringBuilder();
        for (byte b : sha1) s.append(String.format("%02x", b));
        return s.toString();
    }
}
