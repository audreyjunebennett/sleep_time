package dev.dailywatch.client.mixin;

import dev.dailywatch.client.WristWatchLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After vanilla extracts the third-person arm pose, drop the "holding an item"
 * pose on the offhand clock so the wristwatch sits on a relaxed arm.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL")
	)
	private void dailywatch$relaxOffhandForWatch(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		WristWatchLayer.relaxOffhandIfWatch(state);
	}
}
