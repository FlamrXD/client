package fClient.flamr.fr.am;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class HudEditor extends Screen {
    private Mods.Mod dragging;
    private int grabX, grabY;
    private int guideX = -1, guideY = -1;

    public HudEditor() {
        super(Component.literal("HUD editor"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String help = "Drag to move. Hold Shift to stop snapping. Esc to finish.";
        g.text(font, help, (width - font.width(help)) / 2, height / 2, 0xFFFFFFFF, true);
        if (guideX >= 0) g.fill(guideX, 0, guideX + 1, height, Mods.accent());
        if (guideY >= 0) g.fill(0, guideY, width, guideY + 1, Mods.accent());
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
        int x = (int) e.x() - grabX, y = (int) e.y() - grabY;
        guideX = guideY = -1;
        if (!e.hasShiftDown()) {
            int[] snappedX = snap(x, true), snappedY = snap(y, false);
            x = snappedX[0];
            guideX = snappedX[1];
            y = snappedY[0];
            guideY = snappedY[1];
        }
        dragging.x = Math.clamp(x, 0, Math.max(0, width - dragging.width()));
        dragging.y = Math.clamp(y, 0, Math.max(0, height - dragging.height()));
        return true;
    }

    private int[] snap(int value, boolean horizontal) {
        int screen = horizontal ? width : height;
        int size = horizontal ? dragging.width() : dragging.height();
        List<int[]> targets = new ArrayList<>();
        targets.add(new int[]{4, 4});                                    // near edge
        targets.add(new int[]{screen - size - 4, screen - 5});           // far edge
        targets.add(new int[]{(screen - size) / 2, screen / 2});         // middle
        for (Mods.Mod o : Mods.ALL) {
            if (o == dragging || !o.hud || !o.on) continue;
            int start = horizontal ? o.x : o.y;
            int end = start + (horizontal ? o.width() : o.height());
            targets.add(new int[]{start, start});                        // line up starts
            targets.add(new int[]{end - size, end - 1});                 // line up ends
            targets.add(new int[]{end + 2, end});                        // sit after
            targets.add(new int[]{start - size - 2, start - 1});         // sit before
        }
        int[] best = {value, -1};
        int distance = 6;
        for (int[] target : targets) {
            int d = Math.abs(value - target[0]);
            if (d < distance) {
                distance = d;
                best = target;
            }
        }
        return best;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        guideX = guideY = -1;
        return super.mouseReleased(e);
    }

    @Override
    public void onClose() {
        Mods.save();
        super.onClose();
    }
}