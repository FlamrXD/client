package fClient.flamr.fr.am;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class Theme {
    static boolean mc() { return Mods.theme == 1; }
    static boolean lunar() { return Mods.theme == 2; }
    private static boolean light() { return Mods.theme == 0 && Mods.light; }

    static int panel() { return mc() ? 0xFFC6C6C6 : lunar() ? 0x90101014 : light() ? 0xF5F7F6FB : 0xF0121218; }
    static int side() { return mc() ? 0xFF8B8B8B : lunar() ? 0x50000000 : light() ? 0xFFE9E7F1 : 0xFF1B1B24; }
    static int text() { return mc() || light() ? 0xFF202028 : 0xFFEDEDF5; }
    static int card(boolean hover) {
        if (mc()) return hover ? 0xFFB4B4B4 : 0xFFA0A0A0;
        if (lunar()) return hover ? 0x50FFFFFF : 0x28FFFFFF;
        if (light()) return hover ? 0xFFD8D5E6 : 0xFFFFFFFF;
        return hover ? 0xFF2A2A38 : 0xFF1F1F2A;
    }

    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        if (mc()) {
            g.fill(x, y, x + w, y + h, 0xFF000000);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
            g.fill(x + 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
            g.fill(x + 2, y + 2, x + w - 2, y + h - 2, color);
            return;
        }
        for (int row = 0; row < h; row++) {
            int edge = Math.min(row, h - 1 - row);
            double d = r - edge - 0.5;
            int inset = edge < r ? (int) (r - Math.sqrt(r * r - d * d) + 0.5) : 0;
            int x0 = x + inset, x1 = x + w - inset, py = y + row;
            if (!lunar()) g.fill(x0, py, x1, py + 1, color);
            else if (edge == 0) g.fill(x0, py, x1, py + 1, 0x50FFFFFF);
            else { // thin glass outline, without stacking two translucent layers
                g.fill(x0, py, x0 + 1, py + 1, 0x50FFFFFF);
                g.fill(x0 + 1, py, x1 - 1, py + 1, color);
                g.fill(x1 - 1, py, x1, py + 1, 0x50FFFFFF);
            }
        }
    }

    // t runs from 0 (off) to 1 (on) so the switch can slide
    static void toggle(GuiGraphicsExtractor g, int x, int y, float t) {
        if (lunar()) {
            box(g, x, y, 30, 14, 4, Anim.mix(0xC0A8383F, 0xC02EA864, t));
            box(g, x + 2 + Math.round(t * 14), y + 2, 12, 10, 3, 0xFFFFFFFF);
            return;
        }
        box(g, x + 2, y, 28, 14, 7, Anim.mix(0xFF55555F, Mods.accent(), t));
        box(g, x + 4 + Math.round(t * 14), y + 2, 10, 10, 5, 0xFFFFFFFF);
    }
}
