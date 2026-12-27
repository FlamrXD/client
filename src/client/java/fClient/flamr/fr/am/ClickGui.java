package fClient.flamr.fr.am;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ClickGui extends Screen {
    private static final int MODS = 0, PERF = 1, SETTINGS = 2;
    private static final String[] TABS = {"Mods", "Performance", "Settings"};
    private static final String[] FILTERS = {"All", "HUD", "Gameplay", "Enabled"};
    private static int tab = MODS, filter = 0;
    private static float scroll = 0; // target, in pixels
    private final Anim anim = new Anim();
    private boolean draggingBar;
    private static String query = "";
    private EditBox search;

    public ClickGui() {
        super(Component.literal("fClient"));
    }

    // Grows with the screen, up to a comfortable maximum
    private int w() { return Math.min(460, width - 10); }
    private int h() { return Math.min(270, height - 6); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int cardW() { return (w() - 130) / 2; }
    private int viewTop() { return top() + 60; }
    private int viewH() { return h() - 70; }
    private int contentH(int count) { return (count + 1) / 2 * 58 - 8; }
    private int maxScroll(int count) { return Math.max(0, contentH(count) - viewH()); }
    private int thumbH(int count) { return Math.max(24, viewH() * viewH() / Math.max(1, contentH(count))); }

    @Override
    protected void init() {
        search = new EditBox(font, left() + 112, top() + 12, w() - 124, 18, Component.literal("Search"));
        search.setHint(Component.literal("Search mods"));
        search.setValue(query);
        search.setResponder(text -> { query = text; scroll = 0; });
        if (tab != SETTINGS) addRenderableWidget(search);
    }

    private List<Mods.Mod> shown() {
        return Mods.ALL.stream()
                .filter(m -> m.perf == (tab == PERF))
                .filter(m -> tab == PERF || filter == 0 || filter == 1 && m.hud
                        || filter == 2 && !m.hud || filter == 3 && m.on)
                .filter(m -> m.name.toLowerCase().contains(query.toLowerCase().trim()))
                .toList();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, Anim.mix(0, 0x88000000, anim.to("fade", 0, 1, 10)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        anim.frame();
        int x = left(), y = top(), mx = mouseX, my = mouseY;
        float open = anim.to("open", 0, 1, 14);
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - open) * 18);

        Theme.box(g, x, y, w(), h(), 12, Theme.panel());
        Theme.box(g, x + 8, y + 8, 92, h() - 16, 9, Theme.side());
        g.text(font, "fClient", x + 36, y + 20, Mods.accent(), true);
        // Highlight that slides between tabs
        float selected = anim.to("tab", tab, tab, 18);
        Theme.box(g, x + 16, y + 44 + Math.round(selected * 28), 76, 19, 6, Mods.accent());
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 44 + i * 28;
            g.text(font, TABS[i], x + 54 - font.width(TABS[i]) / 2, ty + 6,
                    tab == i ? 0xFFFFFFFF : inside(mx, my, x + 16, ty, 76, 19) ? Mods.accent() : Theme.text(), false);
        }
        pill(g, "Edit HUD", x + 16, y + h() - 38, 76, false, mx, my);

        if (tab == SETTINGS) {
            label(g, "Theme", x + 114, y + 16);
            for (int i = 0; i < Mods.THEMES.length; i++) {
                pill(g, Mods.THEMES[i], x + 114 + i * 82, y + 30, 74, Mods.theme == i, mx, my);
            }
            label(g, "Accent color", x + 114, y + 66);
            float ring = anim.to("accent", Mods.accent, Mods.accent, 18);
            Theme.box(g, x + 111 + Math.round(ring * 32), y + 77, 26, 26, 9, Theme.text());
            for (int i = 0; i < Mods.ACCENTS.length; i++) {
                Theme.box(g, x + 114 + i * 32, y + 80, 20, 20, 6, Mods.ACCENTS[i]);
            }
            Theme.box(g, x + 114, y + 118, w() - 128, 30, 7, Theme.card(false));
            label(g, "Light mode (Modern theme)", x + 124, y + 129);
            Theme.toggle(g, x + w() - 54, y + 126, anim.to("light", Mods.light ? 1 : 0, Mods.light ? 1 : 0, 16));
        } else {
            if (tab == MODS) {
                for (int i = 0; i < FILTERS.length; i++) pill(g, FILTERS[i], x + 112 + i * 68, y + 36, 62, filter == i, mx, my);
            } else {
                label(g, "Client performance features", x + 114, y + 40);
            }
            drawCards(g, mx, my);
        }
        super.extractRenderState(g, mouseX, mouseY, delta); // draws the search box on top
        g.pose().popMatrix();
    }

    private void drawCards(GuiGraphicsExtractor g, int mx, int my) {
        List<Mods.Mod> mods = shown();
        if (mods.isEmpty()) label(g, "No mods match your search.", left() + 114, top() + 80);
        scroll = Math.clamp(scroll, 0, maxScroll(mods.size()));
        float offset = anim.to("scroll", scroll, scroll, 18);
        boolean inView = my >= viewTop() && my < viewTop() + viewH();

        g.enableScissor(left() + 110, viewTop(), left() + w() - 14, viewTop() + viewH());
        for (int i = 0; i < mods.size(); i++) {
            Mods.Mod m = mods.get(i);
            int cx = cardX(i), cy = cardY(i, offset);
            if (cy + 50 < viewTop() || cy > viewTop() + viewH()) continue;
            float hover = anim.to(m, 0, inView && inside(mx, my, cx, cy, cardW(), 50) ? 1 : 0, 14);
            float on = anim.to(m.name, m.on ? 1 : 0, m.on ? 1 : 0, 16);
            Theme.box(g, cx, cy, cardW(), 50, 8, Anim.mix(Theme.card(false), Theme.card(true), hover));
            g.fill(cx + 3, cy + 12, cx + 5, cy + 12 + Math.round(on * 26), Mods.accent()); // enabled marker
            label(g, m.name, cx + 10, cy + 10);
            Theme.toggle(g, cx + cardW() - 40, cy + 29, on);
            if (!m.opts.isEmpty() || m == Mods.DISCORD) pill(g, "Options", cx + 9, cy + 28, 54, false, mx, inView ? my : -1);
        }
        g.disableScissor();

        if (maxScroll(mods.size()) > 0) {
            int bx = left() + w() - 11, thumb = thumbH(mods.size());
            int ty = viewTop() + Math.round((viewH() - thumb) * offset / maxScroll(mods.size()));
            boolean hot = draggingBar || inside(mx, my, bx - 3, viewTop(), 11, viewH());
            Theme.box(g, bx, viewTop(), 5, viewH(), 2, Theme.card(false));
            Theme.box(g, bx, ty, 5, thumb, 2, hot ? Mods.accent() : 0xFF808090);
        }
    }

    private void dragBar(int my) {
        int count = shown().size(), thumb = thumbH(count);
        float at = (my - viewTop() - thumb / 2f) / Math.max(1, viewH() - thumb);
        scroll = Math.clamp(at, 0, 1) * maxScroll(count);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!draggingBar) return super.mouseDragged(e, dx, dy);
        dragBar((int) e.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        draggingBar = false;
        return super.mouseReleased(e);
    }

    private void label(GuiGraphicsExtractor g, String text, int x, int y) {
        g.text(font, text, x, y, Theme.text(), false);
    }

    private int cardX(int i) { return left() + 112 + (i % 2) * (cardW() + 8); }
    private int cardY(int i, float offset) { return viewTop() + (i / 2) * 58 - Math.round(offset); }

    private void pill(GuiGraphicsExtractor g, String name, int x, int y, int w, boolean active, int mx, int my) {
        Theme.box(g, x, y, w, 19, 6, active ? Mods.accent() : Theme.card(inside(mx, my, x, y, w, 19)));
        g.text(font, name, x + (w - font.width(name)) / 2, y + 6, active ? 0xFFFFFFFF : Theme.text(), false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        int mx = (int) e.x(), my = (int) e.y(), x = left(), y = top();
        boolean leftClick = e.button() == InputConstants.MOUSE_BUTTON_LEFT;
        boolean rightClick = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;

        for (int i = 0; leftClick && i < TABS.length; i++) {
            if (inside(mx, my, x + 16, y + 44 + i * 28, 76, 19)) {
                tab = i;
                scroll = 0;
                rebuildWidgets();
                return true;
            }
        }
        if (leftClick && inside(mx, my, x + 16, y + h() - 38, 76, 19)) {
            minecraft.gui.setScreen(new HudEditor());
            return true;
        }
        if (tab == SETTINGS && leftClick) {
            for (int i = 0; i < Mods.THEMES.length; i++) {
                if (inside(mx, my, x + 114 + i * 82, y + 30, 74, 19)) Mods.theme = i;
            }
            for (int i = 0; i < Mods.ACCENTS.length; i++) {
                if (inside(mx, my, x + 114 + i * 32, y + 80, 20, 20)) Mods.accent = i;
            }
            if (inside(mx, my, x + 114, y + 118, w() - 128, 30)) Mods.light ^= true;
            Mods.save();
            return true;
        }
        for (int i = 0; tab == MODS && leftClick && i < FILTERS.length; i++) {
            if (inside(mx, my, x + 112 + i * 68, y + 36, 62, 19)) {
                filter = i;
                scroll = 0;
                return true;
            }
        }
        List<Mods.Mod> mods = tab == SETTINGS ? List.of() : shown();
        if (leftClick && !mods.isEmpty() && maxScroll(mods.size()) > 0
                && inside(mx, my, x + w() - 14, viewTop(), 11, viewH())) {
            draggingBar = true;
            dragBar(my);
            return true;
        }
        for (int i = 0; my >= viewTop() && my < viewTop() + viewH() && i < mods.size(); i++) {
            Mods.Mod m = mods.get(i);
            int cy = cardY(i, scroll);
            if (!inside(mx, my, cardX(i), cy, cardW(), 50)) continue;
            boolean options = rightClick || inside(mx, my, cardX(i) + 9, cy + 28, 54, 19);
            if (options && m == Mods.DISCORD) {
                minecraft.gui.setScreen(new DiscordScreen(this));
            } else if (options && !m.opts.isEmpty()) {
                minecraft.gui.setScreen(new ModSettings(this, m));
            } else if (leftClick) {
                m.on = !m.on;
                Mods.save();
            }
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == SETTINGS) return false;
        scroll = Math.clamp(scroll - (float) sy * 29, 0, maxScroll(shown().size()));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (ClickGuiKey.key.matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}