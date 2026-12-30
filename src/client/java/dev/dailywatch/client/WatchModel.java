package dev.dailywatch.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * Cuboid wristwatch described by {@code assets/dailywatch/watch/classic.json}.
 *
 * <p>Resource packs can replace that file and the texture it names. The renderer
 * only knows how to place the strap on the arm and spin the two hands.
 */
public final class WatchModel {
	public static final Identifier RESOURCE = Identifier.fromNamespaceAndPath(DailyWatchClient.MOD_ID, "watch/classic.json");

	private final Identifier texture;
	private final int textureSize;
	private final float firstPersonTilt;
	private final float firstPersonYaw;
	private final float firstPersonRoll;
	private final float thirdPersonTilt;
	private final Strap strap;
	private final List<Cuboid> caseParts;
	private final Markers markers;
	private final Hand hourHand;
	private final Hand minuteHand;
	private final Cuboid pivot;
	private final Glow glow;

	private WatchModel(
		Identifier texture,
		int textureSize,
		float firstPersonTilt,
		float firstPersonYaw,
		float firstPersonRoll,
		float thirdPersonTilt,
		Strap strap,
		List<Cuboid> caseParts,
		Markers markers,
		Hand hourHand,
		Hand minuteHand,
		Cuboid pivot,
		Glow glow
	) {
		this.texture = texture;
		this.textureSize = textureSize;
		this.firstPersonTilt = firstPersonTilt;
		this.firstPersonYaw = firstPersonYaw;
		this.firstPersonRoll = firstPersonRoll;
		this.thirdPersonTilt = thirdPersonTilt;
		this.strap = strap;
		this.caseParts = List.copyOf(caseParts);
		this.markers = markers;
		this.hourHand = hourHand;
		this.minuteHand = minuteHand;
		this.pivot = pivot;
		this.glow = glow;
	}

	public Identifier texture() {
		return texture;
	}

	public int textureSize() {
		return textureSize;
	}

	public float firstPersonTilt() {
		return firstPersonTilt;
	}

	public float firstPersonYaw() {
		return firstPersonYaw;
	}

	public float firstPersonRoll() {
		return firstPersonRoll;
	}

	public float thirdPersonTilt() {
		return thirdPersonTilt;
	}

	public Strap strap() {
		return strap;
	}

	public List<Cuboid> caseParts() {
		return caseParts;
	}

	public Markers markers() {
		return markers;
	}

	public Hand hourHand() {
		return hourHand;
	}

	public Hand minuteHand() {
		return minuteHand;
	}

	public Cuboid pivot() {
		return pivot;
	}

	public Glow glow() {
		return glow;
	}

	public Uv uv(float[] box) {
		float size = textureSize;
		return new Uv(box[0] / size, box[1] / size, box[2] / size, box[3] / size);
	}

	/** Built-in classic model, used until resources finish loading. */
	public static WatchModel builtin() {
		try (InputStream in = WatchModel.class.getResourceAsStream("/assets/dailywatch/watch/classic.json")) {
			if (in == null) {
				throw new IllegalStateException("Missing bundled watch model");
			}
			return parse(new InputStreamReader(in, StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new IllegalStateException("Could not read bundled watch model", e);
		}
	}

	public static WatchModel parse(Reader reader) {
		JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
		Identifier texture = Identifier.parse(string(root, "texture", "dailywatch:textures/watch.png"));
		int textureSize = integer(root, "texture_size", 16);
		List<Cuboid> parts = new ArrayList<>();
		for (JsonElement element : root.getAsJsonArray("case")) {
			parts.add(cuboid(element.getAsJsonObject()));
		}
		return new WatchModel(
			texture,
			textureSize,
			number(root, "first_person_tilt", 0.0F),
			number(root, "first_person_yaw", 0.0F),
			number(root, "first_person_roll", 0.0F),
			number(root, "third_person_tilt", 0.0F),
			strap(root.getAsJsonObject("strap")),
			parts,
			markers(root.getAsJsonObject("markers")),
			hand(root.getAsJsonObject("hour_hand")),
			hand(root.getAsJsonObject("minute_hand")),
			cuboid(root.getAsJsonObject("pivot")),
			glow(root.has("glow") ? root.getAsJsonObject("glow") : null)
		);
	}

	private static Glow glow(JsonObject json) {
		if (json == null) {
			return Glow.builtin();
		}
		return new Glow(
			rgb(json, "evening", Glow.builtin().evening()),
			rgb(json, "morning", Glow.builtin().morning())
		);
	}

	private static float[] rgb(JsonObject json, String key, float[] fallback) {
		if (!json.has(key)) {
			return fallback;
		}
		JsonArray array = json.getAsJsonArray(key);
		float r = array.get(0).getAsFloat();
		float g = array.get(1).getAsFloat();
		float b = array.get(2).getAsFloat();
		if (r > 1.0F || g > 1.0F || b > 1.0F) {
			r /= 255.0F;
			g /= 255.0F;
			b /= 255.0F;
		}
		return new float[] {r, g, b};
	}

	private static Strap strap(JsonObject json) {
		return new Strap(
			number(json, "width", 1.0F),
			number(json, "thickness", 0.14F),
			number(json, "fit", 0.03F),
			uvBox(json.get("uv")),
			uvBox(json.get("inner_uv")),
			number(json, "buckle_width", 0.58F),
			number(json, "buckle_length", 0.46F),
			number(json, "buckle_thickness", 0.07F),
			uvBox(json.get("buckle_uv"))
		);
	}

	private static Markers markers(JsonObject json) {
		return new Markers(
			integer(json, "count", 12),
			number(json, "radius", 0.68F),
			number(json, "cardinal_length", 0.16F),
			number(json, "minor_length", 0.09F),
			number(json, "width", 0.045F),
			number(json, "thickness", 0.025F),
			number(json, "raise", 0.40F),
			uvBox(json.get("uv"))
		);
	}

	private static Hand hand(JsonObject json) {
		return new Hand(
			number(json, "length", 0.5F),
			number(json, "tail", 0.08F),
			number(json, "width", 0.08F),
			number(json, "thickness", 0.04F),
			number(json, "raise", 0.42F),
			uvBox(json.get("uv"))
		);
	}

	private static Cuboid cuboid(JsonObject json) {
		return new Cuboid(vec(json.getAsJsonArray("from")), vec(json.getAsJsonArray("to")), uvBox(json.get("uv")));
	}

	private static float[] vec(JsonArray array) {
		return new float[] {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
	}

	private static float[] uvBox(JsonElement element) {
		JsonArray array = element.getAsJsonArray();
		return new float[] {
			array.get(0).getAsFloat(),
			array.get(1).getAsFloat(),
			array.get(2).getAsFloat(),
			array.get(3).getAsFloat()
		};
	}

	private static String string(JsonObject json, String key, String fallback) {
		return json.has(key) ? json.get(key).getAsString() : fallback;
	}

	private static float number(JsonObject json, String key, float fallback) {
		return json.has(key) ? json.get(key).getAsFloat() : fallback;
	}

	private static int integer(JsonObject json, String key, int fallback) {
		return json.has(key) ? json.get(key).getAsInt() : fallback;
	}

	public record Strap(
		float width,
		float thickness,
		float fit,
		float[] uv,
		float[] innerUv,
		float buckleWidth,
		float buckleLength,
		float buckleThickness,
		float[] buckleUv
	) {
	}

	public record Cuboid(float[] from, float[] to, float[] uv) {
	}

	public record Markers(
		int count,
		float radius,
		float cardinalLength,
		float minorLength,
		float width,
		float thickness,
		float raise,
		float[] uv
	) {
	}

	public record Hand(float length, float tail, float width, float thickness, float raise, float[] uv) {
	}

	public record Uv(float u0, float v0, float u1, float v1) {
	}

	/** Optional face-glow tints. Packs may omit this; the classic watch still glows. */
	public record Glow(float[] evening, float[] morning) {
		public static Glow builtin() {
			return new Glow(new float[] {0.73F, 0.62F, 0.90F}, new float[] {1.00F, 0.81F, 0.44F});
		}
	}
}
