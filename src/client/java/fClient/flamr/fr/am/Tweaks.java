package fClient.flamr.fr.am;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;

import java.util.List;
import java.util.function.Function;

final class Tweaks {
    private static final class Tweak<T> {
        private final Mods.Mod mod;
        private final Function<Options, OptionInstance<T>> option;
        private final T value;
        private T old;

        Tweak(Mods.Mod mod, Function<Options, OptionInstance<T>> option, T value) {
            this.mod = mod;
            this.option = option;
            this.value = value;
        }

        void set(Options options, boolean active) {
            var setting = option.apply(options);
            if (active && old == null) {
                old = setting.get();
                setting.set(value);
            } else if (!active && old != null) {
                setting.set(old);
                old = null;
            }
        }
    }

    private static final List<Tweak<?>> ALL = List.of(
            new Tweak<>(Mods.SPRINT, Options::toggleSprint, true),
            new Tweak<>(Mods.SNEAK, Options::toggleCrouch, true),
            new Tweak<>(Mods.NO_BOB, Options::bobView, false),
            new Tweak<>(Mods.NO_FOV, Options::fovEffectScale, 0.0));

    private static Integer oldLimit;

    private static void limit(Options options, Mods.Mod mod) {
        if (mod != null) {
            if (oldLimit == null) oldLimit = options.framerateLimit().get();
            options.framerateLimit().set(Integer.parseInt(mod.opt("Limit").text()));
        } else if (oldLimit != null) {
            options.framerateLimit().set(oldLimit);
            oldLimit = null;
        }
    }

    static void update(Options options) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        limit(options, Mods.IDLE.on && !mc.isWindowActive() ? Mods.IDLE
                : Mods.MENU.on && mc.gui.screen() != null ? Mods.MENU : null);
        for (var t : ALL) t.set(options, t.mod.on);
    }

    static void restore(Options options) {
        limit(options, null);
        for (var t : ALL) t.set(options, false);
        options.save();
    }
}
