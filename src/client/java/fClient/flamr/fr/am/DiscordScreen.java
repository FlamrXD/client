package fClient.flamr.fr.am;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class DiscordScreen extends Screen {
    private static final String[][] FIELDS = {
            {"id", "Application ID"}, {"line1", "Line 1"}, {"line2", "Line 2"},
            {"image", "Image key"}, {"button", "Button text"}, {"url", "Button link"}};
    private final Screen parent;

    public DiscordScreen(Screen parent) {
        super(Component.literal("Discord RPC"));
        this.parent = parent;
    }

    private int left() { return (width - 300) / 2; }
    private int top() { return (height - 226) / 2; }

    @Override
    protected void init() {
        for (int i = 0; i < FIELDS.length; i++) {
            String key = FIELDS[i][0];
            var box = new EditBox(font, left() + 96, top() + 26 + i * 25, 192, 18, Component.literal(FIELDS[i][1]));
            box.setMaxLength(key.equals("button") ? 32 : 128);
            box.setValue(DiscordRpc.get(key));
            box.setResponder(value -> DiscordRpc.CONFIG.setProperty(key, value));
            addRenderableWidget(box);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = left(), y = top();
        Theme.box(g, x, y, 300, 226, 10, Theme.panel());
        g.text(font, "Discord RPC", x + 12, y + 10, Theme.text(), false);
        for (int i = 0; i < FIELDS.length; i++) {
            g.text(font, FIELDS[i][1], x + 12, y + 31 + i * 25, Theme.text(), false);
        }
        g.text(font, "Show timer", x + 12, y + 182, Theme.text(), false);
        Theme.toggle(g, x + 96, y + 179, DiscordRpc.get("timer").equals("true") ? 1f : 0f);
        g.text(font, "Use {mode}, {player} or {fps}. Esc saves.", x + 12, y + 206, Theme.text(), false);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.x() >= left() + 96 && e.x() < left() + 126 && e.y() >= top() + 179 && e.y() < top() + 193) {
            DiscordRpc.CONFIG.setProperty("timer", "" + !DiscordRpc.get("timer").equals("true"));
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public void onClose() {
        DiscordRpc.save();
        minecraft.gui.setScreen(parent);
    }
}