package fClient.flamr.fr.am;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class Mods {
    public static final class Opt {
        public final String name;
        public final String[] values;
        public int value;

        Opt(String name, String... values) { this.name = name; this.values = values; }
        public String text() { return values[value]; }
        public boolean yes() { return value == 0; }
        public void cycle(int step) { value = Math.floorMod(value + step, values.length); }
    }

    private static Opt style() { return new Opt("Style", "Modern", "Minecraft", "Brackets", "Just text"); }
    private static Opt color() { return new Opt("Text color", "White", "Accent", "Yellow", "Green", "Red"); }
    private static Opt scale() { return new Opt("Size", "100%", "125%", "150%", "75%"); }
    private static Opt yesNo(String name) { return new Opt(name, "Yes", "No"); }

    public static final class Mod {
        public final String name;
        public final boolean hud;
        public final List<Opt> opts = new ArrayList<>();
        public boolean on, perf;
        public int x, y;
        private int textW = 52, lines = 1; // measured while drawing

        Mod(String name, boolean hud, int x, int y, Opt... extra) {
            this.name = name; this.hud = hud; this.x = x; this.y = y;
            if (hud && !name.equals("Armor")) opts.addAll(List.of(style(), color()));
            if (hud) opts.add(scale());
            opts.addAll(List.of(extra));
        }

        public Opt opt(String n) {
            for (Opt o : opts) if (o.name.equals(n)) return o;
            return null;
        }

        public boolean beyond(double distanceSqr) {
            int blocks = Integer.parseInt(opt("Distance").text().split(" ")[0]);
            return distanceSqr > blocks * blocks;
        }

        public float scaling() {
            return hud ? Integer.parseInt(opt("Size").text().replace("%", "")) / 100f : 1;
        }

        // Unscaled size, which depends on the chosen options
        private int baseW() {
            if (this == KEYS) return 62;
            if (this == ARMOR) return opt("Layout").value == 0 ? 72 : 18;
            return this == COMPASS ? 120 : textW;
        }

        private int baseH() {
            if (this == ARMOR) return opt("Layout").value == 0 ? 18 : 72;
            if (this == COMPASS) return 22;
            if (this != KEYS) return lines * 15;
            int h = 41;
            if (opt("Mouse buttons").yes()) h += 21;
            if (opt("Space bar").yes()) h += 14;
            return h;
        }

        public int width() { return Math.round(baseW() * scaling()); }
        public int height() { return Math.round(baseH() * scaling()); }
    }

    public static final Mod FPS = new Mod("FPS", true, 4, 4);
    public static final Mod CPS = new Mod("CPS", true, 4, 28, yesNo("Right click"));
    public static final Mod COORDS = new Mod("Coordinates", true, 4, 52, yesNo("Show height"));
    public static final Mod KEYS = new Mod("Keystrokes", true, 4, 76, yesNo("Mouse buttons"), yesNo("Space bar"));
    public static final Mod ARMOR = new Mod("Armor", true, 4, 180,
            new Opt("Layout", "Horizontal", "Vertical"), yesNo("Durability bar"));
    public static final Mod FULLBRIGHT = new Mod("Fullbright", false, 0, 0);
    public static final Mod ZOOM = new Mod("Zoom (hold C)", false, 0, 0, new Opt("Zoom FOV", "30", "40", "50"));
    public static final Mod CLOCK = new Mod("Clock", true, 140, 4);
    public static final Mod PING = new Mod("Ping", true, 140, 28);
    public static final Mod DIRECTION = new Mod("Direction", true, 140, 52);
    public static final Mod MEMORY = new Mod("Memory", true, 140, 76);
    public static final Mod SERVER = new Mod("Server address", true, 140, 100);
    public static final Mod POTIONS = new Mod("Potion effects", true, 140, 124);

    public static final Mod COMPASS = new Mod("Compass", true, 200, 4);

    public static final Mod CULL = perfMod("Entity culler", new Opt("Distance", "48 blocks", "32 blocks", "64 blocks"));
    public static final Mod PARTICLES = perfMod("Particle limiter", new Opt("Keep", "25%", "50%", "None"));
    public static final Mod IDLE = perfMod("Idle FPS limit", new Opt("Limit", "30", "10", "60"));

    public static final Mod DISCORD = plain("Discord RPC", false);
    static { DISCORD.on = true; }
    public static final Mod SPRINT = plain("Toggle sprint", false);
    public static final Mod SNEAK = plain("Toggle sneak", false);
    public static final Mod NO_BOB = plain("No view bobbing", false);
    public static final Mod NO_FOV = plain("No FOV effects", false);

    public static final Mod BLOCKS = perfMod("Block entity culler", new Opt("Distance", "32 blocks", "16 blocks", "48 blocks"));
    public static final Mod ITEMS = perfMod("Item culler", new Opt("Distance", "16 blocks", "8 blocks", "32 blocks"));
    public static final Mod ANIMATIONS = plain("Static textures", true);
    public static final Mod MENU = perfMod("Menu FPS limit", new Opt("Limit", "60", "30", "120"));

    public static final List<Mod> ALL = List.of(FPS, CPS, COORDS, KEYS, ARMOR, CLOCK, PING, DIRECTION,
            MEMORY, SERVER, POTIONS, COMPASS, CULL, PARTICLES, IDLE, FULLBRIGHT, ZOOM, SPRINT, SNEAK, NO_BOB, NO_FOV,
            BLOCKS, ITEMS, ANIMATIONS, MENU, DISCORD);

    private static Mod perfMod(String name, Opt option) {
        Mod m = new Mod(name, false, 0, 0, option);
        m.perf = true;
        return m;
    }

    private static Mod plain(String name, boolean perf) {
        Mod m = new Mod(name, false, 0, 0);
        m.perf = perf;
        return m;
    }

    public static final int[] ACCENTS = {0xFF8B7CFF, 0xFF4DA3FF, 0xFF3DDC97, 0xFFFF6B8B, 0xFFFFB454};
    public static int accent = 0;
    public static final String[] THEMES = {"Modern", "Minecraft", "Lunar"};
    public static int theme = 0;
    public static boolean light = false;
    private static int style, textColor = 0xFFFFFFFF; // of the element being drawn

    private static final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fclient.properties");

    public static int accent() { return ACCENTS[accent]; }

    // Runs every frame so fast clicks are counted
    public static void trackClicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
        if (l && !wasLeft) left.add(now);
        if (r && !wasRight) right.add(now);
        wasLeft = l;
        wasRight = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
    }

    public static void draw(GuiGraphicsExtractor g, Mod m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (m != ARMOR) {
            style = m.opt("Style").value;
            textColor = new int[]{0xFFFFFFFF, accent(), 0xFFFFE066, 0xFF66FF88, 0xFFFF6666}[m.opt("Text color").value];
        }
        g.pose().pushMatrix();
        g.pose().translate(m.x, m.y);
        g.pose().scale(m.scaling(), m.scaling());

        if (m == FPS) label(g, m, mc.getFps() + " FPS");
        else if (m == CPS) label(g, m, left.size()
                + (m.opt("Right click").yes() ? " | " + right.size() : "") + " CPS");
        else if (m == COORDS) label(g, m, (int) Math.floor(mc.player.getX()) + " "
                + (m.opt("Show height").yes() ? (int) Math.floor(mc.player.getY()) + " " : "")
                + (int) Math.floor(mc.player.getZ()));
        else if (m == CLOCK) label(g, m, java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
        else if (m == PING) {
            var connection = mc.getConnection();
            var info = connection == null ? null : connection.getPlayerInfo(mc.player.getUUID());
            label(g, m, (info == null ? 0 : info.getLatency()) + " ms");
        }
        else if (m == DIRECTION) label(g, m, "Facing " + mc.player.getDirection().getName());
        else if (m == MEMORY) {
            var rt = Runtime.getRuntime();
            label(g, m, (rt.totalMemory() - rt.freeMemory()) / 1048576 + " MB");
        }
        else if (m == SERVER) {
            var server = mc.getCurrentServer();
            label(g, m, server == null ? "Singleplayer" : server.ip);
        }
        else if (m == POTIONS) potions(g, m);
        else if (m == COMPASS) compass(g, mc.player.getYRot());
        else if (m == KEYS) {
            var o = mc.options;
            key(g, "W", 21, 0, 20, 20, o.keyUp.isDown());
            key(g, "A", 0, 21, 20, 20, o.keyLeft.isDown());
            key(g, "S", 21, 21, 20, 20, o.keyDown.isDown());
            key(g, "D", 42, 21, 20, 20, o.keyRight.isDown());
            int y = 42;
            if (m.opt("Mouse buttons").yes()) {
                key(g, "LMB", 0, y, 30, 20, o.keyAttack.isDown());
                key(g, "RMB", 32, y, 30, 20, o.keyUse.isDown());
                y += 21;
            }
            if (m.opt("Space bar").yes()) key(g, "Space", 0, y, 62, 13, o.keyJump.isDown());
        } else if (m == ARMOR) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            boolean across = m.opt("Layout").value == 0;
            for (int i = 0; i < slots.length; i++) {
                var stack = mc.player.getItemBySlot(slots[i]);
                int x = across ? i * 18 : 0, y = across ? 1 : i * 18 + 1;
                g.item(stack, x, y);
                if (m.opt("Durability bar").yes()) g.itemDecorations(mc.font, stack, x, y);
            }
        }
        g.pose().popMatrix();
    }

    private static void compass(GuiGraphicsExtractor g, float yaw) {
        var font = Minecraft.getInstance().font;
        String[] points = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"}; // yaw 0 is south
        background(g, 0, 0, 120, 22, false);
        g.fill(59, 1, 61, 5, accent());
        for (int i = 0; i < points.length; i++) {
            float diff = net.minecraft.util.Mth.wrapDegrees(i * 45 - yaw);
            if (Math.abs(diff) > 60) continue;
            int x = 60 + Math.round(diff * 0.85f) - font.width(points[i]) / 2;
            g.text(font, points[i], x, 9, textColor, true);
        }
    }

    private static void potions(GuiGraphicsExtractor g, Mod m) {
        List<String> rows = new ArrayList<>();
        for (var e : Minecraft.getInstance().player.getActiveEffects()) {
            if (!e.isVisible()) continue;
            String time = e.isInfiniteDuration() ? "" : " " + e.getDuration() / 20 + "s";
            rows.add(e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + time);
        }
        if (rows.isEmpty()) rows.add("No effects");
        var font = Minecraft.getInstance().font;
        m.lines = rows.size();
        m.textW = rows.stream().mapToInt(font::width).max().orElse(40) + 16;
        background(g, 0, 0, m.textW, m.lines * 15, false);
        for (int i = 0; i < rows.size(); i++) g.text(font, rows.get(i), 6, 4 + i * 15, textColor, true);
    }

    private static void label(GuiGraphicsExtractor g, Mod m, String text) {
        m.textW = Minecraft.getInstance().font.width(style == 2 ? "[" + text + "]" : text) + 12;
        background(g, 0, 0, m.baseW(), m.baseH(), false);
        if (style == 2) text = "[" + text + "]";
        g.text(Minecraft.getInstance().font, text, 6, 4, textColor, true);
    }

    private static void key(GuiGraphicsExtractor g, String s, int x, int y, int w, int h, boolean down) {
        var font = Minecraft.getInstance().font;
        background(g, x, y, w, h, down);
        if (style == 2) s = "[" + s + "]";
        int color = down && style >= 2 ? accent() : textColor;
        g.text(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2, color, true);
    }

    // Brackets and Just text draw no background
    private static void background(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean down) {
        if (style == 0) {
            g.fill(x, y, x + w, y + h, down ? accent() : 0x90000000);
        } else if (style == 1) {
            g.fill(x, y, x + w, y + h, 0xFF000000);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFAAAAAA);
            g.fill(x + 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
            g.fill(x + 2, y + 2, x + w - 2, y + h - 2, down ? accent() : 0xFF727272);
        }
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (var in = Files.newInputStream(FILE)) {
            var p = new Properties();
            p.load(in);
            accent = Math.floorMod(Integer.parseInt(p.getProperty("accent", "0")), ACCENTS.length);
            theme = Math.floorMod(Integer.parseInt(p.getProperty("theme", "0")), THEMES.length);
            light = Boolean.parseBoolean(p.getProperty("light"));
            for (Mod m : ALL) {
                for (Opt o : m.opts) {
                    o.value = 0;
                    o.cycle(Integer.parseInt(p.getProperty(m.name + "." + o.name, "0")));
                }
                String[] v = p.getProperty(m.name, "").split(",");
                if (v.length != 3) continue;
                m.on = Boolean.parseBoolean(v[0]);
                m.x = Integer.parseInt(v[1]);
                m.y = Integer.parseInt(v[2]);
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("fClient: could not load settings: " + e);
        }
    }

    public static void save() {
        var p = new Properties();
        p.setProperty("accent", "" + accent);
        p.setProperty("theme", "" + theme);
        p.setProperty("light", "" + light);
        for (Mod m : ALL) {
            p.setProperty(m.name, m.on + "," + m.x + "," + m.y);
            for (Opt o : m.opts) p.setProperty(m.name + "." + o.name, "" + o.value);
        }
        try (var out = Files.newOutputStream(FILE)) {
            p.store(out, "fClient");
        } catch (IOException e) {
            System.err.println("fClient: could not save settings: " + e);
        }
    }
}