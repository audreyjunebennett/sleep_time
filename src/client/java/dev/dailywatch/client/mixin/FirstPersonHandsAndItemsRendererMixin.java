package dev.dailywatch.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dailywatch.client.DailyWatchClient;
import dev.dailywatch.client.FirstPersonWatch;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Narrow inject at the head of vanilla first-person hand rendering.
 *
 * <p>26.4 draws each hand in {@code submitArmWithItem}. Cancelling only the
 * offhand clock keeps main-hand, maps, and every other item on the vanilla
 * path. Punchy cancels the same method and draws its own arms, so this
 * inject yields when Punchy owns the offhand.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsAndItemsRendererMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void dailywatch$replaceOffhandClock(
		PlayerRenderState playerState,
		FirstPersonHandsAndItemsRenderState state,
		float partialTicks,
		float xRot,
		InteractionHand hand,
		float attack,
		ItemStack itemStack,
		float inverseArmHeight,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		CallbackInfo ci
	) {
		if (!FirstPersonWatch.shouldReplaceOffhandClock(state, hand, itemStack)) {
			return;
		}
		if (DailyWatchClient.punchyOwnsOffhand()) {
			return;
		}

		FirstPersonWatch.submit(
			(FirstPersonHandsAndItemsRenderer) (Object) this,
			playerState,
			state,
			partialTicks,
			hand,
			attack,
			inverseArmHeight,
			poseStack,
			submitNodeCollector,
			lightCoords
		);
		ci.cancel();
	}
}
