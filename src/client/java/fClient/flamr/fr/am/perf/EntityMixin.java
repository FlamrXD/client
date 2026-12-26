package fClient.flamr.fr.am.perf;

import fClient.flamr.fr.am.Mods;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true, require = 0)
    private void fclient$cull(double distanceSqr, CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof Player) return;
        boolean loot = self instanceof ItemEntity || self instanceof ExperienceOrb;
        if (loot && Mods.ITEMS.on && Mods.ITEMS.beyond(distanceSqr)
                || Mods.CULL.on && Mods.CULL.beyond(distanceSqr)) cir.setReturnValue(false);
    }
}
