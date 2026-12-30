package dev.dailywatch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Third-person wristwatch. Drawn as a player render layer so the watch follows
 * the posed arm for the local player in F5 and for every other player.
 *
 * <p>This is client-only: a viewer sees the watch when they have Daily Watch
 * installed and the wearer has a clock in the offhand. The wearer's client
 * does not need to send extra packets; offhand items are already synced.
 */
public class WristWatchLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public WristWatchLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		AvatarRenderState state,
		float yRot,
		float xRot
	) {
		if (state.isInvisible || state.isSpectator) {
			return;
		}

		HumanoidArm offArm = state.mainArm.getOpposite();
		ItemStack offhand = offArm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
		if (!offhand.is(Items.CLOCK)) {
			return;
		}

		PlayerModel model = this.getParentModel();
		boolean leftArm = offArm == HumanoidArm.LEFT;
		boolean slim = state.skin.model() == PlayerModelType.SLIM;
		boolean sleeve = leftArm ? state.showLeftSleeve : state.showRightSleeve;
		float inflate = sleeve ? 0.25F : 0.0F;
		if (!state.chestEquipment.isEmpty()) {
			// Chest armor thickens the arm; sit the strap on the outer plate.
			inflate += 0.6F;
		}

		ModelPart armPart = model.getArm(offArm);
		poseStack.pushPose();
		model.root().translateAndRotate(poseStack);
		float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		WristWatchRenderer.submitOnArm(
			poseStack,
			submitNodeCollector,
			armPart,
			leftArm,
			slim,
			inflate,
			WatchModels.current().thirdPersonTilt(),
			WristWatchRenderer.FaceMount.OUTER_WRIST,
			lightCoords,
			partialTick
		);
		poseStack.popPose();
	}

	/** True when this humanoid arm is the offhand and that offhand holds a clock. */
	public static boolean isOffhandClock(AvatarRenderState state, HumanoidArm arm) {
		if (arm != state.mainArm.getOpposite()) {
			return false;
		}
		ItemStack stack = arm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
		return stack.is(Items.CLOCK);
	}

	/** Empty the offhand arm pose so a hidden clock does not leave a holding pose. */
	public static void relaxOffhandIfWatch(AvatarRenderState state) {
		HumanoidArm offArm = state.mainArm.getOpposite();
		if (!isOffhandClock(state, offArm)) {
			return;
		}
		if (state.getArmPose(offArm) != HumanoidModel.ArmPose.ITEM) {
			return;
		}
		if (offArm == HumanoidArm.LEFT) {
			state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
		} else {
			state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
		}
	}
}
