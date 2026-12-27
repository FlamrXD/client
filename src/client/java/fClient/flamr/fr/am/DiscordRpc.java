package fClient.flamr.fr.am;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class DiscordRpc {
    // Edited in game, saved to config/fclient-discord.properties
    static final Properties CONFIG = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fclient-discord.properties");

    static {
        CONFIG.setProperty("id", "1586848124452995165");
        CONFIG.setProperty("line1", "Using fClient");
        CONFIG.setProperty("line2", "{mode}");
        CONFIG.setProperty("image", "");
        CONFIG.setProperty("button", "");
        CONFIG.setProperty("url", "");
        CONFIG.setProperty("timer", "true");
        if (Files.exists(FILE)) {
            try (var in = Files.newInputStream(FILE)) {
                CONFIG.load(in);
            } catch (IOException e) {
                System.err.println("fClient: could not load Discord settings: " + e);
            }
        }
    }

    static String get(String key) { return CONFIG.getProperty(key).trim(); }

    static void save() {
        try (var out = Files.newOutputStream(FILE)) {
            CONFIG.store(out, "fClient Discord");
        } catch (IOException e) {
            System.err.println("fClient: could not save Discord settings: " + e);
        }
    }

    private static final long START = System.currentTimeMillis() / 1000;

    // Socket work happens off the game thread so it can never freeze a frame
    private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "fClient-discord");
        t.setDaemon(true);
        return t;
    });

    private static SocketChannel socket;   // Linux and macOS
    private static RandomAccessFile pipe;  // Windows
    private static String lastSent, connectedId;
    private static int ticks;
    private static String lastLog;

    private static void log(String text) {
        if (!text.equals(lastLog)) System.out.println("fClient Discord: " + text);
        lastLog = text;
    }

    static void tick(Minecraft mc) {
        if (ticks++ % 100 != 0) return; // every 5 seconds
        String id = get("id");
        boolean on = Mods.DISCORD.on && !id.isEmpty();
        if (Mods.DISCORD.on && id.isEmpty()) log("set your Application ID in the Discord RPC options");
        String activity = build(mc).toString(); // read game data on the game thread
        THREAD.execute(() -> update(on, id, activity));
    }

    private static JsonObject build(Minecraft mc) {
        var activity = new JsonObject();
        text(activity, "details", fill(mc, get("line1")));
        text(activity, "state", fill(mc, get("line2")));
        if (get("timer").equals("true")) {
            var timestamps = new JsonObject();
            timestamps.addProperty("start", START);
            activity.add("timestamps", timestamps);
        }
        if (!get("image").isEmpty()) {
            var assets = new JsonObject();
            assets.addProperty("large_image", get("image"));
            activity.add("assets", assets);
        }
        if (!get("button").isEmpty() && get("url").startsWith("https://")) {
            var button = new JsonObject();
            button.addProperty("label", get("button"));
            button.addProperty("url", get("url"));
            var buttons = new JsonArray();
            buttons.add(button);
            activity.add("buttons", buttons);
        }
        return activity;
    }

    private static String fill(Minecraft mc, String text) {
        String mode = mc.level == null ? "In the menus"
                : mc.getCurrentServer() == null ? "Playing singleplayer" : "Playing multiplayer";
        return text.replace("{mode}", mode)
                .replace("{player}", mc.getUser().getName())
                .replace("{fps}", "" + mc.getFps());
    }

    // Discord rejects lines shorter than 2 or longer than 128 characters
    private static void text(JsonObject activity, String key, String value) {
        if (value.length() >= 2) activity.addProperty(key, value.substring(0, Math.min(128, value.length())));
    }

    private static void update(boolean on, String id, String activity) {
        if (!on) {
            close(); // Discord clears the status when we disconnect
            return;
        }
        try {
            if (!id.equals(connectedId)) close();
            if (socket == null && pipe == null) connect(id);
            if (activity.equals(lastSent)) return;

            var args = new JsonObject();
            args.addProperty("pid", ProcessHandle.current().pid());
            args.add("activity", JsonParser.parseString(activity));
            var message = new JsonObject();
            message.addProperty("cmd", "SET_ACTIVITY");
            message.add("args", args);
            message.addProperty("nonce", UUID.randomUUID().toString());

            send(1, message.toString());
            lastSent = activity;
        } catch (Exception e) {
            log("failed: " + e);
            close(); // Discord is probably not running; try again later
        }
    }

    private static void connect(String id) throws Exception {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        String dir = System.getenv("XDG_RUNTIME_DIR");
        if (dir == null) dir = System.getenv().getOrDefault("TMPDIR", "/tmp");

        for (int i = 0; i < 10 && socket == null && pipe == null; i++) {
            if (windows) {
                try {
                    pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                } catch (java.io.FileNotFoundException ignored) {
                }
                continue;
            }
            // Normal, Flatpak and Snap installs put the socket in different places
            for (String sub : new String[]{"", "app/com.discordapp.Discord/", "snap.discord/"}) {
                Path path = Path.of(dir, sub + "discord-ipc-" + i);
                if (!Files.exists(path)) continue;
                var channel = SocketChannel.open(StandardProtocolFamily.UNIX);
                try {
                    channel.connect(UnixDomainSocketAddress.of(path));
                    socket = channel;
                    break;
                } catch (java.io.IOException stale) {
                    channel.close();
                }
            }
        }
        if (socket == null && pipe == null) throw new IllegalStateException("Discord not found");

        var hello = new JsonObject();
        hello.addProperty("v", 1);
        hello.addProperty("client_id", id);
        send(0, hello.toString());
        connectedId = id;
    }

    // Each message is: opcode, length (both little-endian), then JSON
    private static void send(int opcode, String json) throws Exception {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        var out = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(opcode).putInt(body.length).put(body).flip();
        if (pipe != null) pipe.write(out.array());
        else while (out.hasRemaining()) socket.write(out);

        // Read the reply so it doesn't pile up
        var header = read(8).order(ByteOrder.LITTLE_ENDIAN);
        int replyOpcode = header.getInt();
        var reply = read(header.getInt());
        log("reply " + replyOpcode + " " + new String(reply.array(), StandardCharsets.UTF_8));
        if (replyOpcode == 2) throw new IllegalStateException("Discord closed the connection");
    }

    private static ByteBuffer read(int length) throws Exception {
        var in = ByteBuffer.allocate(length);
        if (pipe != null) pipe.readFully(in.array());
        else {
            while (in.hasRemaining()) {
                if (socket.read(in) < 0) throw new java.io.EOFException();
            }
            in.flip();
        }
        return in;
    }

    private static void close() {
        try {
            if (socket != null) socket.close();
            if (pipe != null) pipe.close();
        } catch (java.io.IOException ignored) {
        }
        socket = null;
        pipe = null;
        lastSent = null;
        connectedId = null;
    }
}