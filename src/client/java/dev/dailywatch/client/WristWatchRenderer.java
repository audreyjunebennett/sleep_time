package dev.dailywatch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.dailywatch.WatchGlow;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Draws the active {@link WatchModel} in the local space of a player arm.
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
		WatchModel model = WatchModels.current();
		submitOnArm(poseStack, collector, armPart, leftArm, slim, 0.0F, model.firstPersonTilt(), FaceMount.FIRST_PERSON, light, partialTick);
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
		WatchModel model = WatchModels.current();
		submitInArmSpace(poseStack, collector, leftArm, slim, 0.0F, model.firstPersonTilt(), FaceMount.FIRST_PERSON, light, hands);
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
		WatchModel model = WatchModels.current();
		ArmFit fit = ArmFit.of(leftArm, slim).inflated(inflate);
		poseStack.pushPose();
		// Wrist centre. The strap is drawn here so it wraps the arm; the case is offset onto the face.
		poseStack.translate(fit.centerX * PX, 8.05F * PX, 0.0F);
		collector.submitCustomGeometry(
			poseStack,
			RenderTypes.entityCutout(model.texture()),
			(pose, buffer) -> drawStrap(pose, buffer, fit, model, light)
		);

		float caseGap = model.strap().fit() + model.strap().thickness() + 0.02F;
		if (mount == FaceMount.FIRST_PERSON) {
			// Vanilla first-person arms are rolled so the outer wrist is edge-on.
			// Sit the dial on the camera-facing side of the forearm instead.
			poseStack.translate(0.0F, 0.0F, -(fit.halfDepth + caseGap) * PX);
			poseStack.rotateDegrees(Axis.YP, 180.0F + model.firstPersonYaw());
			poseStack.rotateDegrees(Axis.ZP, model.firstPersonRoll());
		} else {
			// Third person: face on the outer wrist so other players see the bling from the side.
			poseStack.translate(fit.faceSign * (fit.halfWidth + caseGap) * PX, 0.0F, 0.0F);
			poseStack.rotateDegrees(Axis.YP, fit.faceSign * 90.0F);
		}
		poseStack.rotateDegrees(Axis.XP, faceTiltDegrees);

		WatchGlow.Frame glow = WatchGlowClient.current();
		collector.submitCustomGeometry(
			poseStack,
			RenderTypes.entityCutout(model.texture()),
			(pose, buffer) -> drawDial(pose, buffer, model, light, glow)
		);

		if (glow.active()) {
			collector.submitCustomGeometry(
				poseStack,
				RenderTypes.eyes(model.texture()),
				(pose, buffer) -> drawFaceEmission(pose, buffer, model, glow)
			);
		}

		collector.submitCustomGeometry(
			poseStack,
			RenderTypes.entityCutout(model.texture()),
			(pose, buffer) -> drawHands(pose, buffer, model, light, hands)
		);
		poseStack.popPose();
	}

	/** Leather band in arm space, centred on the wrist. */
	private static void drawStrap(PoseStack.Pose pose, VertexConsumer buffer, ArmFit fit, WatchModel model, int light) {
		WatchModel.Strap strap = model.strap();
		float halfW = fit.halfWidth + strap.fit();
		float halfD = fit.halfDepth + strap.fit();
		float thick = strap.thickness();
		float along = strap.width() * 0.5F;
		WatchModel.Uv leather = model.uv(strap.uv());
		WatchModel.Uv inner = model.uv(strap.innerUv());
		cuboid(pose, buffer, -halfW, -along, -halfD, halfW, along, -halfD + thick, inner, light);
		cuboid(pose, buffer, -halfW, -along, halfD - thick, halfW, along, halfD, leather, light);
		cuboid(pose, buffer, -halfW, -along, -halfD, -halfW + thick, along, halfD, leather, light);
		cuboid(pose, buffer, halfW - thick, -along, -halfD, halfW, along, halfD, leather, light);

		float buckleHalfW = strap.buckleWidth() * 0.5F;
		float buckleHalfL = strap.buckleLength() * 0.5F;
		float buckleOut = strap.buckleThickness();
		cuboid(
			pose,
			buffer,
			-buckleHalfW,
			-buckleHalfL,
			-halfD - buckleOut,
			buckleHalfW,
			buckleHalfL,
			-halfD + 0.02F,
			model.uv(strap.buckleUv()),
			light
		);
	}

	private static void drawDial(PoseStack.Pose pose, VertexConsumer buffer, WatchModel model, int light, WatchGlow.Frame glow) {
		for (WatchModel.Cuboid part : model.caseParts()) {
			cuboid(pose, buffer, part.from()[0], part.from()[1], part.from()[2], part.to()[0], part.to()[1], part.to()[2], model.uv(part.uv()), light);
		}

		if (glow.active()) {
			drawFaceGlow(pose, buffer, model, light, glow);
		}

		WatchModel.Markers markers = model.markers();
		WatchModel.Uv markerUv = model.uv(markers.uv());
		int count = Math.max(1, markers.count());
		for (int i = 0; i < count; i++) {
			float step = 360.0F / count;
			boolean cardinal = count % 4 == 0 && i % (count / 4) == 0;
			float length = cardinal ? markers.cardinalLength() : markers.minorLength();
			float ang = (float) Math.toRadians(i * step);
			float cx = (float) Math.sin(ang) * markers.radius();
			float cy = (float) Math.cos(ang) * markers.radius();
			cuboidRotatedZ(
				pose,
				buffer,
				cx,
				cy,
				markers.raise(),
				markers.width() * 0.5F,
				length * 0.5F,
				markers.thickness() * 0.5F,
				-i * step,
				markerUv,
				light
			);
		}

		WatchModel.Cuboid pivot = model.pivot();
		cuboid(pose, buffer, pivot.from()[0], pivot.from()[1], pivot.from()[2], pivot.to()[0], pivot.to()[1], pivot.to()[2], model.uv(pivot.uv()), light);
	}

	private static void drawHands(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		WatchModel model,
		int light,
		WatchTime.Hands hands
	) {
		drawHand(pose, buffer, model, model.hourHand(), hands.hourDegrees(), light);
		drawHand(pose, buffer, model, model.minuteHand(), hands.minuteDegrees(), light);
	}

	/** Draw the pulse in the dial pass so shader packs receive its color and lightmap. */
	private static void drawFaceGlow(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		WatchModel model,
		int light,
		WatchGlow.Frame glow
	) {
		float[] tint = glow.kind() == WatchGlow.Kind.EVENING ? model.glow().evening() : model.glow().morning();
		float strength = glow.intensity();
		int r = Math.round(Mth.lerp(strength, 255.0F, tint[0] * 255.0F));
		int g = Math.round(Mth.lerp(strength, 255.0F, tint[1] * 255.0F));
		int b = Math.round(Mth.lerp(strength, 255.0F, tint[2] * 255.0F));
		// Fade in block light while keeping the world's sky light on the face.
		int blockLight = Math.round(Mth.lerp(strength, (float) (light & 0xFFFF), 240.0F));
		int faceLight = (light & 0xFFFF0000) | blockLight;
		drawFaceQuad(pose, buffer, model, 0.268F, faceLight, r, g, b);
	}

	/** Use Minecraft's emissive eyes pass, which shader packs can render at bloom intensity. */
	private static void drawFaceEmission(PoseStack.Pose pose, VertexConsumer buffer, WatchModel model, WatchGlow.Frame glow) {
		float[] tint = glow.kind() == WatchGlow.Kind.EVENING ? model.glow().evening() : model.glow().morning();
		float strength = glow.intensity() * 175.0F;
		drawFaceQuad(pose, buffer, model, 0.269F, LightCoordsUtil.FULL_BRIGHT,
			Math.round(tint[0] * strength), Math.round(tint[1] * strength), Math.round(tint[2] * strength));
	}

	private static void drawFaceQuad(PoseStack.Pose pose, VertexConsumer buffer, WatchModel model,
		float z, int light, int r, int g, int b) {
		WatchModel.Uv ivory = model.uv(new float[] {0.0F, 8.0F, 8.0F, 16.0F});
		quad(
			pose,
			buffer,
			-0.84F, -0.84F, z,
			0.84F, -0.84F, z,
			0.84F, 0.84F, z,
			-0.84F, 0.84F, z,
			ivory,
			light,
			0, 0, 1,
			r, g, b, 255
		);
	}

	private static void drawHand(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		WatchModel model,
		WatchModel.Hand hand,
		float degrees,
		int light
	) {
		float halfW = hand.width() * 0.5F;
		cuboidRotatedZBox(
			pose,
			buffer,
			-halfW,
			-hand.tail(),
			hand.raise(),
			halfW,
			hand.length(),
			hand.raise() + hand.thickness(),
			-degrees,
			model.uv(hand.uv()),
			light
		);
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
		WatchModel.Uv uv,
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
		float z0 = z - hd;
		float z1 = z + hd;
		quad(pose, buffer, rx[0], ry[0], z1, rx[1], ry[1], z1, rx[2], ry[2], z1, rx[3], ry[3], z1, uv, light, 0, 0, 1);
		quad(pose, buffer, rx[1], ry[1], z0, rx[0], ry[0], z0, rx[3], ry[3], z0, rx[2], ry[2], z0, uv, light, 0, 0, -1);
		quad(pose, buffer, rx[3], ry[3], z1, rx[2], ry[2], z1, rx[2], ry[2], z0, rx[3], ry[3], z0, uv, light, 0, 1, 0);
		quad(pose, buffer, rx[0], ry[0], z0, rx[1], ry[1], z0, rx[1], ry[1], z1, rx[0], ry[0], z1, uv, light, 0, -1, 0);
		quad(pose, buffer, rx[1], ry[1], z1, rx[1], ry[1], z0, rx[2], ry[2], z0, rx[2], ry[2], z1, uv, light, 1, 0, 0);
		quad(pose, buffer, rx[0], ry[0], z0, rx[0], ry[0], z1, rx[3], ry[3], z1, rx[3], ry[3], z0, uv, light, -1, 0, 0);
	}

	/** Full six-sided box rotated around Z. Custom geometry callbacks are deferred, so this uses the captured pose only. */
	private static void cuboidRotatedZBox(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float x0,
		float y0,
		float z0,
		float x1,
		float y1,
		float z1,
		float degrees,
		WatchModel.Uv uv,
		int light
	) {
		float rad = (float) Math.toRadians(degrees);
		float cos = (float) Math.cos(rad);
		float sin = (float) Math.sin(rad);
		float[] xs = {x0, x1, x1, x0};
		float[] ys = {y0, y0, y1, y1};
		float[] rx = new float[4];
		float[] ry = new float[4];
		for (int i = 0; i < 4; i++) {
			rx[i] = xs[i] * cos - ys[i] * sin;
			ry[i] = xs[i] * sin + ys[i] * cos;
		}
		quad(pose, buffer, rx[0], ry[0], z1, rx[1], ry[1], z1, rx[2], ry[2], z1, rx[3], ry[3], z1, uv, light, 0, 0, 1);
		quad(pose, buffer, rx[1], ry[1], z0, rx[0], ry[0], z0, rx[3], ry[3], z0, rx[2], ry[2], z0, uv, light, 0, 0, -1);
		quad(pose, buffer, rx[3], ry[3], z1, rx[2], ry[2], z1, rx[2], ry[2], z0, rx[3], ry[3], z0, uv, light, 0, 1, 0);
		quad(pose, buffer, rx[0], ry[0], z0, rx[1], ry[1], z0, rx[1], ry[1], z1, rx[0], ry[0], z1, uv, light, 0, -1, 0);
		quad(pose, buffer, rx[1], ry[1], z1, rx[1], ry[1], z0, rx[2], ry[2], z0, rx[2], ry[2], z1, uv, light, 1, 0, 0);
		quad(pose, buffer, rx[0], ry[0], z0, rx[0], ry[0], z1, rx[3], ry[3], z1, rx[3], ry[3], z0, uv, light, -1, 0, 0);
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
		WatchModel.Uv uv,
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
		WatchModel.Uv uv,
		int light,
		float nx, float ny, float nz
	) {
		quad(pose, buffer, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, uv, light, nx, ny, nz, 255, 255, 255, 255);
	}

	private static void quad(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		float x2, float y2, float z2,
		float x3, float y3, float z3,
		WatchModel.Uv uv,
		int light,
		float nx, float ny, float nz,
		int r, int g, int b, int a
	) {
		vertex(pose, buffer, x0, y0, z0, uv.u0(), uv.v1(), light, nx, ny, nz, r, g, b, a);
		vertex(pose, buffer, x1, y1, z1, uv.u1(), uv.v1(), light, nx, ny, nz, r, g, b, a);
		vertex(pose, buffer, x2, y2, z2, uv.u1(), uv.v0(), light, nx, ny, nz, r, g, b, a);
		vertex(pose, buffer, x3, y3, z3, uv.u0(), uv.v0(), light, nx, ny, nz, r, g, b, a);
	}

	private static void vertex(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float x, float y, float z,
		float u, float v,
		int light,
		float nx, float ny, float nz,
		int r, int g, int b, int a
	) {
		buffer.addVertex(pose, x * PX, y * PX, z * PX)
			.setColor(r, g, b, a)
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
				return leftArm ? new ArmFit(0.5F, 1.5F, 2.0F, 1.0F) : new ArmFit(-0.5F, 1.5F, 2.0F, -1.0F);
			}
			return leftArm ? new ArmFit(1.0F, 2.0F, 2.0F, 1.0F) : new ArmFit(-1.0F, 2.0F, 2.0F, -1.0F);
		}

		static ArmFit of(HumanoidArm arm, boolean slim) {
			return of(arm == HumanoidArm.LEFT, slim);
		}

		ArmFit inflated(float extra) {
			return extra == 0.0F ? this : new ArmFit(centerX, halfWidth + extra, halfDepth + extra, faceSign);
		}
	}
}
