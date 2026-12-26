package fClient.flamr.fr.am;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditor extends Screen {
    private Mods.Mod dragging;
    private int grabX, grabY;

    public HudEditor() {
        super(Component.literal("HUD editor"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        String help = "Drag to move. Right-click for options. Esc to finish.";
        g.text(font, help, (width - font.width(help)) / 2, height / 2, 0xFFFFFFFF, true);
        for (Mods.Mod m : Mods.ALL) {
            if (!m.hud || !m.on) continue;
            Mods.draw(g, m);
            int c = Mods.accent();
            g.fill(m.x - 1, m.y - 1, m.x + m.width() + 1, m.y, c);
            g.fill(m.x - 1, m.y + m.height(), m.x + m.width() + 1, m.y + m.height() + 1, c);
            g.fill(m.x - 1, m.y, m.x, m.y + m.height(), c);
            g.fill(m.x + m.width(), m.y, m.x + m.width() + 1, m.y + m.height(), c);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (Mods.Mod m : Mods.ALL) {
            if (m.hud && m.on && e.x() >= m.x && e.x() < m.x + m.width() && e.y() >= m.y && e.y() < m.y + m.height()) {
                if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
                    minecraft.gui.setScreen(new ModSettings(this, m));
                    return true;
                }
                dragging = m;
                grabX = (int) e.x() - m.x;
                grabY = (int) e.y() - m.y;
                return true;
            }
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.x = snap((int) e.x() - grabX, Math.max(0, width - dragging.width()));
        dragging.y = snap((int) e.y() - grabY, Math.max(0, height - dragging.height()));
        return true;
    }

    private static int snap(int value, int max) {
        for (int line : new int[]{4, max / 2, max - 4}) {
            if (Math.abs(value - line) <= 4) value = line;
        }
        return Math.clamp(value, 0, max);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return super.mouseReleased(e);
    }

    @Override
    public void onClose() {
        Mods.save();
        super.onClose();
    }
}
