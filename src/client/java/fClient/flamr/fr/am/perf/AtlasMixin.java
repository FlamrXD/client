package fClient.flamr.fr.am.perf;

import fClient.flamr.fr.am.Mods;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public class AtlasMixin {
    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"), cancellable = true, require = 0)
    private void fclient$freeze(CallbackInfo ci) {
        if (Mods.ANIMATIONS.on) ci.cancel();
    }
}
