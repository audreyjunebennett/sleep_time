package dev.dailywatch.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dailywatch.client.DailyWatchClient;
import dev.dailywatch.client.WristWatchRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import punchy.api.PunchyApi;

/**
 * Punchy 3.2d compatibility through Punchy's public API only.
 *
 * <p>Punchy injects {@code submitHandsWithItems} and cancels
 * {@code submitArmWithItem}, so the vanilla mixin never sees the offhand
 * clock. {@link PunchyApi#drawOnArm} runs after Punchy poses each arm, with
 * the animated {@code ModelPart} and pose stack. Drawing the watch there
 * follows Punchy's idle, walk, swing, and inspect animations.
 *
 * <p>{@link PunchyApi#drawItem} returning true skips Punchy's held-clock
 * mesh so the offhand shows a wristwatch instead of a floating clock.
 */
public final class PunchyCompat {
	private PunchyCompat() {
	}

	public static void register() {
		PunchyApi.drawOnArm(DailyWatchClient.MOD_ID, PunchyCompat::drawWatchOnArm);
		PunchyApi.drawItem(DailyWatchClient.MOD_ID, PunchyCompat::hideOffhandClockItem);
		DailyWatchClient.LOGGER.info("Daily Watch hooked Punchy first-person arms via PunchyApi");
	}

	/** Used by the vanilla mixin through reflection. */
	public static boolean ownsOffhand() {
		try {
			return PunchyApi.isActive() && "punchy".equals(PunchyApi.handOwner(false));
		} catch (Throwable t) {
			return false;
		}
	}

	private static void drawWatchOnArm(PunchyApi.ArmDraw arm) {
		if (!(arm.player() instanceof Player player)) {
			return;
		}
		if (!player.getOffhandItem().is(Items.CLOCK)) {
			return;
		}
		if (!isOffArm(player, arm.leftArm())) {
			return;
		}
		if (!(arm.poseStack() instanceof PoseStack poseStack)
			|| !(arm.sink() instanceof SubmitNodeCollector collector)
			|| !(arm.armPart() instanceof ModelPart armPart)) {
			return;
		}

		WristWatchRenderer.submitOnArm(
			poseStack,
			collector,
			armPart,
			arm.leftArm(),
			arm.slim(),
			arm.light(),
			arm.partialTick()
		);
	}

	private static boolean hideOffhandClockItem(PunchyApi.ItemDraw item) {
		if (!(item.player() instanceof Player player) || !(item.stack() instanceof ItemStack stack)) {
			return false;
		}
		if (!stack.is(Items.CLOCK) || !player.getOffhandItem().is(Items.CLOCK)) {
			return false;
		}
		// Only hide the clock on the offhand arm; a main-hand clock stays vanilla.
		return isOffArm(player, item.leftArm());
	}

	private static boolean isOffArm(Player player, boolean leftArm) {
		boolean mainIsLeft = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
		return leftArm != mainIsLeft;
	}
}
