package fClient.flamr.fr.am;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class ClickGuiKey implements ClientModInitializer {
    public static KeyMapping key, zoom;
    private Integer oldFov;

    @Override
    public void onInitializeClient() {
        Mods.load();
        key = register("key.fclient.clickgui", InputConstants.KEY_RSHIFT);
        zoom = register("key.fclient.zoom", InputConstants.KEY_C);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("fclient", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            Mods.trackClicks(mc);
            if (mc.gui.screen() instanceof HudEditor) return;
            for (Mods.Mod m : Mods.ALL) if (m.hud && m.on) Mods.draw(g, m);
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGui());
            }
            updateZoom(mc);
            updateFullbright(mc);
            Tweaks.update(mc.options);
            DiscordRpc.tick(mc);
        });

        // Put the player's own settings back before the game closes
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Tweaks.restore(mc.options));
    }

    private static KeyMapping register(String id, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                id, InputConstants.Type.KEYBOARD, code, KeyMapping.Category.MISC));
    }

    private void updateZoom(Minecraft mc) {
        boolean want = Mods.ZOOM.on && zoom.isDown() && mc.gui.screen() == null;
        if (want && oldFov == null) {
            oldFov = mc.options.fov().get();
            mc.options.fov().set(Integer.parseInt(Mods.ZOOM.opt("Zoom FOV").text()));
        } else if (!want && oldFov != null) {
            mc.options.fov().set(oldFov);
            oldFov = null;
        }
    }

    // night vision/ fullbright
    private void updateFullbright(Minecraft mc) {
        if (mc.player == null) return;
        var effect = mc.player.getEffect(MobEffects.NIGHT_VISION);
        if (Mods.FULLBRIGHT.on && effect == null) {
            mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,
                    MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        } else if (!Mods.FULLBRIGHT.on && effect != null && effect.isInfiniteDuration() && !effect.isVisible()) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }
}