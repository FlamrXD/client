package fClient.flamr.fr.am;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ModSettings extends Screen {
    private final Screen parent;
    private final Mods.Mod mod;
    private final Anim anim = new Anim();

    public ModSettings(Screen parent, Mods.Mod mod) {
        super(Component.literal(mod.name));
        this.parent = parent;
        this.mod = mod;
    }

    private int left() { return (width - 220) / 2; }
    private int panelH() { return 56 + mod.opts.size() * 24; }
    private int top() { return (height - panelH()) / 2; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        anim.frame();
        int x = left(), y = top();
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - anim.to("open", 0, 1, 14)) * 14);
        int text = Theme.text();
        Theme.box(g, x, y, 220, panelH(), 10, Theme.panel());
        g.text(font, mod.name, x + 10, y + 10, text, false);

        for (int i = 0; i <= mod.opts.size(); i++) {
            int ry = y + 28 + i * 24;
            boolean hover = mouseX >= x + 8 && mouseX < x + 212 && mouseY >= ry && mouseY < ry + 20;
            Theme.box(g, x + 8, ry, 204, 20, 6,
                    Anim.mix(Theme.card(false), Theme.card(true), anim.to(i, 0, hover ? 1 : 0, 14)));
            if (i == mod.opts.size()) {
                g.text(font, "Back", x + 16, ry + 6, text, false);
            } else {
                Mods.Opt o = mod.opts.get(i);
                g.text(font, o.name, x + 16, ry + 6, text, false);
                g.text(font, o.text(), x + 204 - font.width(o.text()), ry + 6, text, false);
            }
        }
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (int i = 0; i <= mod.opts.size(); i++) {
            int ry = top() + 28 + i * 24;
            if (e.x() < left() + 8 || e.x() >= left() + 212 || e.y() < ry || e.y() >= ry + 20) continue;
            if (i == mod.opts.size()) onClose();
            else mod.opts.get(i).cycle(e.button() == InputConstants.MOUSE_BUTTON_RIGHT ? -1 : 1);
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public void onClose() {
        Mods.save();
        minecraft.gui.setScreen(parent);
    }
}
