package dev.dailywatch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dailywatch.client.mixin.FirstPersonHandsAndItemsRendererInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Vanilla first-person path: when the offhand holds a clock, draw the off arm
 * in the empty-arm pose and hang the watch on that wrist.
 *
 * <p>Vanilla 26.4 does not draw the off arm while an item is held; the clock
 * floats in the item pose. A wristwatch needs the arm, so this path reuses
 * {@code submitPlayerArm} (idle bob, walk sway, swing, equip height) and then
 * places the watch in arm-part space so it stays glued to the wrist.
 */
public final class FirstPersonWatch {
	private FirstPersonWatch() {
	}

	public static boolean shouldReplaceOffhandClock(
		FirstPersonHandsAndItemsRenderState state,
		InteractionHand hand,
		ItemStack itemStack
	) {
		return hand == InteractionHand.OFF_HAND
			&& itemStack != null
			&& itemStack.is(Items.CLOCK)
			&& !state.isScoping;
	}

	public static void submit(
		FirstPersonHandsAndItemsRenderer renderer,
		PlayerRenderState playerState,
		FirstPersonHandsAndItemsRenderState state,
		float partialTicks,
		InteractionHand hand,
		float attack,
		float inverseArmHeight,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		int lightCoords
	) {
		AvatarRenderState avatar = playerState.avatarRenderState;
		if (avatar == null) {
			return;
		}

		HumanoidArm arm = avatar.mainArm.getOpposite();
		boolean slim = avatar.skin.model() == PlayerModelType.SLIM;
		boolean leftArm = arm == HumanoidArm.LEFT;

		poseStack.pushPose();
		if (!avatar.isInvisible) {
			((FirstPersonHandsAndItemsRendererInvoker) renderer).dailywatch$submitPlayerArm(
				poseStack, collector, lightCoords, inverseArmHeight, attack, hand, arm, playerState
			);
		}

		AvatarRenderer<?> avatarRenderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
		PlayerModel model = avatarRenderer.getModel();
		ModelPart armPart = leftArm ? model.leftArm : model.rightArm;
		// Match AvatarRenderer.submitHand: reset and apply the slight first-person z tilt
		// so the watch follows the same wrist the arm mesh uses.
		armPart.resetPose();
		model.leftArm.zRot = -0.1F;
		model.rightArm.zRot = 0.1F;

		boolean sleeve = leftArm ? avatar.showLeftSleeve : avatar.showRightSleeve;
		WatchModel watch = WatchModels.current();
		WristWatchRenderer.submitOnArm(
			poseStack,
			collector,
			armPart,
			leftArm,
			slim,
			sleeve ? 0.25F : 0.0F,
			watch.firstPersonTilt(),
			WristWatchRenderer.FaceMount.FIRST_PERSON,
			lightCoords,
			partialTicks
		);
		poseStack.popPose();
	}
}
