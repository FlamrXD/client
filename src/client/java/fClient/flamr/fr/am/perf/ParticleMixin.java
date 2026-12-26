package fClient.flamr.fr.am.perf;

import fClient.flamr.fr.am.Mods;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.ThreadLocalRandom;

@Mixin(ParticleEngine.class)
public class ParticleMixin {
    @Inject(method = "add", at = @At("HEAD"), cancellable = true, require = 0)
    private void fclient$limit(Particle particle, CallbackInfo ci) {
        if (!Mods.PARTICLES.on) return;
        String keep = Mods.PARTICLES.opt("Keep").text();
        int percent = keep.equals("None") ? 0 : Integer.parseInt(keep.replace("%", ""));
        if (ThreadLocalRandom.current().nextInt(100) >= percent) ci.cancel();
    }
}
