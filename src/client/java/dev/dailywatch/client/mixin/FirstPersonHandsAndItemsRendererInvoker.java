package dev.dailywatch.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Invokes vanilla's private empty-arm pose so the watch inherits idle bob,
 * walking sway, swing, and the equip animation without copying those transforms.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public interface FirstPersonHandsAndItemsRendererInvoker {
	@Invoker("submitPlayerArm")
	void dailywatch$submitPlayerArm(
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		float inverseArmHeight,
		float attackValue,
		InteractionHand hand,
		HumanoidArm arm,
		PlayerRenderState playerState
	);
}
