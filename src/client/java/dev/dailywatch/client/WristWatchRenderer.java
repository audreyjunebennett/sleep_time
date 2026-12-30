package dev.dailywatch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Draws a small cuboid wristwatch in the local space of a player arm ModelPart.
 *
 * <p>Arm cubes in 26.4 (see {@code PlayerModel.createMesh}):
 * wide arms are 4×12×4 px, slim arms 3×12×4 px. The wrist sits near the
 * hand end of the arm (y ≈ 8). Geometry is authored in pixels and scaled
 * by 1/16 so it matches Minecraft's model units.
 *
 * <p>Uses {@link RenderTypes#entityCutout} and deferred
 * {@link SubmitNodeCollector#submitCustomGeometry} so Iris/Sodium shader
 * packs see a normal entity draw rather than raw GL.
 */
public final class WristWatchRenderer {
	private static final float PX = 1.0F / 16.0F;

	// Atlas regions in 0-1 UV space (64×64 texture).
	private static final Uv GOLD = Uv.px(0, 0, 16, 16);
	private static final Uv GOLD_HI = Uv.px(16, 0, 32, 16);
	private static final Uv GOLD_LO = Uv.px(32, 0, 48, 16);
	private static final Uv CROWN = Uv.px(48, 0, 64, 16);
	private static final Uv LEATHER = Uv.px(0, 16, 16, 32);
	private static final Uv LEATHER_STITCH = Uv.px(16, 16, 32, 32);
	private static final Uv BUCKLE = Uv.px(32, 16, 48, 32);
	private static final Uv FACE = Uv.px(0, 32, 32, 64);
	private static final Uv HAND = Uv.px(32, 32, 40, 64);
	private static final Uv HAND_MIN = Uv.px(40, 32, 48, 64);
	private static final Uv PIVOT = Uv.px(48, 32, 56, 40);
	private static final Uv LUG = Uv.px(48, 40, 64, 48);

	private WristWatchRenderer() {
	}

	/**
	 * Place the watch on {@code armPart} and submit it. The pose stack must
	 * already be in the same space the arm part is rendered in.
	 */
	public static void submitOnArm(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		ModelPart armPart,
		boolean leftArm,
		boolean slim,
		int light,
		float partialTick
	) {
		submitOnArm(poseStack, collector, armPart, leftArm, slim, 0.0F, -22.0F, FaceMount.FIRST_PERSON, light, partialTick);
	}

	public static void submitOnArm(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		ModelPart armPart,
		boolean leftArm,
		boolean slim,
		float inflate,
		float faceTiltDegrees,
		FaceMount mount,
		int light,
		float partialTick
	) {
		WatchTime.Hands hands = WatchTime.sample(partialTick);
		poseStack.pushPose();
		armPart.translateAndRotate(poseStack);
		submitInArmSpace(poseStack, collector, leftArm, slim, inflate, faceTiltDegrees, mount, light, hands);
		poseStack.popPose();
	}

	/**
	 * Draw the watch assuming the pose stack is already in arm-part space
	 * (origin at the shoulder joint, +Y toward the hand).
	 */
	public static void submitInArmSpace(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		boolean leftArm,
		boolean slim,
		int light,
		WatchTime.Hands hands
	) {
		submitInArmSpace(poseStack, collector, leftArm, slim, 0.0F, -22.0F, FaceMount.FIRST_PERSON, light, hands);
	}

	public static void submitInArmSpace(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		boolean leftArm,
		boolean slim,
		float inflate,
		float faceTiltDegrees,
		FaceMount mount,
		int light,
		WatchTime.Hands hands
	) {
		ArmFit fit = ArmFit.of(leftArm, slim).inflated(inflate);
		poseStack.pushPose();
		// Wrist centre. The strap is drawn here so it wraps the arm; the case is offset onto the face.
		poseStack.translate(fit.centerX * PX, 8.05F * PX, 0.0F);
		collector.submitCustomGeometry(
			poseStack,
			RenderTypes.entityCutout(DailyWatchClient.WATCH_TEXTURE),
			(pose, buffer) -> drawStrap(pose, buffer, fit, light)
		);

		if (mount == FaceMount.FIRST_PERSON) {
			// Vanilla first-person arms are rolled so the outer wrist is edge-on.
			// Sit the dial on the camera-facing side of the forearm instead.
			poseStack.translate(0.0F, 0.0F, -(fit.halfDepth + 0.08F) * PX);
			poseStack.rotateDegrees(Axis.YP, 180.0F);
		} else {
			// Third person: face on the outer wrist so other players see the bling from the side.
			poseStack.translate(fit.faceSign * (fit.halfWidth + 0.08F) * PX, 0.0F, 0.0F);
			poseStack.rotateDegrees(Axis.YP, fit.faceSign * 90.0F);
		}
		poseStack.rotateDegrees(Axis.XP, faceTiltDegrees);

		collector.submitCustomGeometry(
			poseStack,
			RenderTypes.entityCutout(DailyWatchClient.WATCH_TEXTURE),
			(pose, buffer) -> drawCase(pose, buffer, light, hands)
		);
		poseStack.popPose();
	}

	/** Leather band in arm space, centred on the wrist. */
	private static void drawStrap(PoseStack.Pose pose, VertexConsumer buffer, ArmFit fit, int light) {
		float halfW = fit.halfWidth + 0.12F;
		float halfD = fit.halfDepth + 0.12F;
		float thick = 0.30F;
		float along = 0.58F;
		cuboid(pose, buffer, -halfW, -along, -halfD, halfW, along, -halfD + thick, LEATHER_STITCH, light);
		cuboid(pose, buffer, -halfW, -along, halfD - thick, halfW, along, halfD, LEATHER, light);
		cuboid(pose, buffer, -halfW, -along, -halfD, -halfW + thick, along, halfD, LEATHER, light);
		cuboid(pose, buffer, halfW - thick, -along, -halfD, halfW, along, halfD, LEATHER, light);
		// Buckle on the inner wrist.
		cuboid(pose, buffer, -0.55F, -0.42F, -halfD - 0.06F, 0.55F, 0.42F, -halfD + 0.10F, BUCKLE, light);
	}

	private static void drawCase(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		int light,
		WatchTime.Hands hands
	) {
		// Gold lugs where the strap meets the case.
		cuboid(pose, buffer, -1.05F, 0.72F, 0.08F, -0.55F, 1.22F, 0.52F, LUG, light);
		cuboid(pose, buffer, 0.55F, 0.72F, 0.08F, 1.05F, 1.22F, 0.52F, LUG, light);
		cuboid(pose, buffer, -1.05F, -1.22F, 0.08F, -0.55F, -0.72F, 0.52F, LUG, light);
		cuboid(pose, buffer, 0.55F, -1.22F, 0.08F, 1.05F, -0.72F, 0.52F, LUG, light);

		// Beveled gold case: darker back, mid body, bright rim.
		cuboid(pose, buffer, -1.48F, -1.48F, 0.02F, 1.48F, 1.48F, 0.38F, GOLD_LO, light);
		cuboid(pose, buffer, -1.62F, -1.62F, 0.30F, 1.62F, 1.62F, 0.78F, GOLD, light);
		cuboid(pose, buffer, -1.42F, -1.42F, 0.70F, 1.42F, 1.42F, 0.92F, GOLD_HI, light);

		// Recessed cream face.
		cuboid(pose, buffer, -1.22F, -1.22F, 0.86F, 1.22F, 1.22F, 0.96F, FACE, light);

		// Twelve hour markers as tiny gold ticks.
		for (int i = 0; i < 12; i++) {
			float ang = (float) Math.toRadians(i * 30.0);
			float inner = i % 3 == 0 ? 0.78F : 0.90F;
			float outer = 1.10F;
			float mx = (float) Math.sin(ang);
			float my = (float) Math.cos(ang);
			float cx = mx * (inner + outer) * 0.5F;
			float cy = my * (inner + outer) * 0.5F;
			float hw = i % 3 == 0 ? 0.11F : 0.07F;
			float hh = (outer - inner) * 0.5F;
			cuboidRotatedZ(pose, buffer, cx, cy, 0.98F, hw, hh, 0.05F, -i * 30.0F, GOLD_HI, light);
		}

		// Tiny winding crown on the 3 o'clock side.
		cuboid(pose, buffer, 1.58F, -0.24F, 0.28F, 1.98F, 0.24F, 0.68F, CROWN, light);
		cuboid(pose, buffer, 1.94F, -0.16F, 0.34F, 2.10F, 0.16F, 0.62F, GOLD_HI, light);

		// Independently moving hands, pivoted at the face centre.
		drawHand(pose, buffer, hands.hourDegrees(), 0.72F, 0.10F, 1.00F, HAND, light);
		drawHand(pose, buffer, hands.minuteDegrees(), 1.02F, 0.07F, 1.03F, HAND_MIN, light);

		// Centre cap.
		cuboid(pose, buffer, -0.14F, -0.14F, 1.02F, 0.14F, 0.14F, 1.12F, PIVOT, light);
	}

	private static void drawHand(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float degrees,
		float length,
		float halfWidth,
		float z,
		Uv uv,
		int light
	) {
		cuboidRotatedZ(pose, buffer, 0.0F, length * 0.38F, z, halfWidth, length * 0.5F, 0.07F, -degrees, uv, light);
	}

	private static void cuboidRotatedZ(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float cx,
		float cy,
		float z,
		float hw,
		float hh,
		float hd,
		float degrees,
		Uv uv,
		int light
	) {
		float rad = (float) Math.toRadians(degrees);
		float cos = (float) Math.cos(rad);
		float sin = (float) Math.sin(rad);
		float[] xs = {-hw, hw, hw, -hw};
		float[] ys = {-hh, -hh, hh, hh};
		float[] rx = new float[4];
		float[] ry = new float[4];
		for (int i = 0; i < 4; i++) {
			rx[i] = cx + xs[i] * cos - ys[i] * sin;
			ry[i] = cy + xs[i] * sin + ys[i] * cos;
		}
		quad(pose, buffer, rx[0], ry[0], z + hd, rx[1], ry[1], z + hd, rx[2], ry[2], z + hd, rx[3], ry[3], z + hd, uv, light, 0, 0, 1);
		quad(pose, buffer, rx[1], ry[1], z - hd, rx[0], ry[0], z - hd, rx[3], ry[3], z - hd, rx[2], ry[2], z - hd, uv, light, 0, 0, -1);
	}

	private static void cuboid(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float x0,
		float y0,
		float z0,
		float x1,
		float y1,
		float z1,
		Uv uv,
		int light
	) {
		quad(pose, buffer, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, uv, light, 0, 0, 1);
		quad(pose, buffer, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, uv, light, 0, 0, -1);
		quad(pose, buffer, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, uv, light, 0, 1, 0);
		quad(pose, buffer, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, uv, light, 0, -1, 0);
		quad(pose, buffer, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, uv, light, 1, 0, 0);
		quad(pose, buffer, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, uv, light, -1, 0, 0);
	}

	private static void quad(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		float x2, float y2, float z2,
		float x3, float y3, float z3,
		Uv uv,
		int light,
		float nx, float ny, float nz
	) {
		vertex(pose, buffer, x0, y0, z0, uv.u0, uv.v1, light, nx, ny, nz);
		vertex(pose, buffer, x1, y1, z1, uv.u1, uv.v1, light, nx, ny, nz);
		vertex(pose, buffer, x2, y2, z2, uv.u1, uv.v0, light, nx, ny, nz);
		vertex(pose, buffer, x3, y3, z3, uv.u0, uv.v0, light, nx, ny, nz);
	}

	private static void vertex(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float x, float y, float z,
		float u, float v,
		int light,
		float nx, float ny, float nz
	) {
		buffer.addVertex(pose, x * PX, y * PX, z * PX)
			.setColor(255, 255, 255, 255)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(pose, nx, ny, nz);
	}

	/** Where the dial sits on the wrist. */
	public enum FaceMount {
		/** Outer wrist, readable from the side in third person. */
		OUTER_WRIST,
		/** Camera-facing side of the first-person forearm. */
		FIRST_PERSON
	}

	/** Arm cross-section in pixel units, matching PlayerModel.createMesh. */
	record ArmFit(float centerX, float halfWidth, float halfDepth, float faceSign) {
		static ArmFit of(boolean leftArm, boolean slim) {
			if (slim) {
				// left: x -1..2 centre 0.5; right: x -2..1 centre -0.5
				return leftArm ? new ArmFit(0.5F, 1.5F, 2.0F, 1.0F) : new ArmFit(-0.5F, 1.5F, 2.0F, -1.0F);
			}
			// left: x -1..3 centre 1.0; right: x -3..1 centre -1.0
			return leftArm ? new ArmFit(1.0F, 2.0F, 2.0F, 1.0F) : new ArmFit(-1.0F, 2.0F, 2.0F, -1.0F);
		}

		static ArmFit of(HumanoidArm arm, boolean slim) {
			return of(arm == HumanoidArm.LEFT, slim);
		}

		ArmFit inflated(float extra) {
			return extra == 0.0F ? this : new ArmFit(centerX, halfWidth + extra, halfDepth + extra, faceSign);
		}
	}

	private record Uv(float u0, float v0, float u1, float v1) {
		static Uv px(int x0, int y0, int x1, int y1) {
			return new Uv(x0 / 64.0F, y0 / 64.0F, x1 / 64.0F, y1 / 64.0F);
		}
	}
}
