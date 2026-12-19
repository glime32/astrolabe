package astrolabe.ui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PoliceTest {

    private final Police police = new Police();

    private static int avance(Component c) {
        int total = 0;
        for (char ch : ((TextComponent) c).content().toCharArray()) {
            int k = ch >= 0xF820 ? ch - 0xF820 : ch - 0xF800;
            total += (ch >= 0xF820 ? 1 : -1) << k;
        }
        return total;
    }

    @Test
    void largeursDeLaPoliceVanilla() {
        assertEquals(6, police.largeur("A"));
        assertEquals(2, police.largeur("i"));
        assertEquals(4, police.largeur(" "));
        assertEquals(6 + 2 + 6, police.largeur("AiA"));
    }

    @Test
    void decalagesExacts() {
        for (int px : new int[]{1, -1, 7, -160, 333, -1023, 1500})
            assertEquals(px, avance(police.decalage(px)));
    }
}
