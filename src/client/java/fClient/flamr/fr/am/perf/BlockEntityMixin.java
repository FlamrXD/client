package fClient.flamr.fr.am.perf;

import fClient.flamr.fr.am.Mods;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityMixin {
    @Inject(method = "tryExtractRenderState", at = @At("RETURN"), cancellable = true, require = 0)
    private void fclient$cull(CallbackInfoReturnable<BlockEntityRenderState> cir) {
        var player = Minecraft.getInstance().player;
        var state = cir.getReturnValue();
        if (!Mods.BLOCKS.on || player == null || state == null) return;
        if (Mods.BLOCKS.beyond(state.blockPos.distToCenterSqr(player.position()))) cir.setReturnValue(null);
    }
}
