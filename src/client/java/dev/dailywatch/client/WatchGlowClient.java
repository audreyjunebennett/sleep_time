package dev.dailywatch.client;

import dev.dailywatch.WatchGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;

/**
 * Client sampler for the evening and morning watch-face glows.
 *
 * <p>Sleep uses the same 26.4 bed rule vanilla uses when a player tries to
 * sleep: {@link BedRule#canSleep(net.minecraft.world.level.Level)}, which for
 * overworld beds is {@code WHEN_DARK} and therefore {@link ClientLevel#isDarkOutside()}.
 *
 * <p>Zombie burn uses {@code Mob.isSunBurnTick}: {@code MONSTERS_BURN} must be
 * true and an exposed mob's {@code getLightLevelDependentMagicValue} must be
 * strictly greater than {@code 0.5}. The watch asks that question for a
 * hypothetical zombie under open sky (sky light 15), not for the player's
 * current cave or roof.
 */
public final class WatchGlowClient {
	private static final WatchGlow.Tracker TRACKER = new WatchGlow.Tracker();
	private static ClientLevel lastLevel;
	private static WatchGlow.Frame current = WatchGlow.Frame.IDLE;

	private WatchGlowClient() {
	}

	public static void tick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null) {
			TRACKER.reset();
			lastLevel = null;
			current = WatchGlow.Frame.IDLE;
			return;
		}

		if (level != lastLevel) {
			TRACKER.reset();
			lastLevel = level;
		}

		boolean spinning = WatchTime.clocksSpin(level);
		boolean sleepAvailable = !spinning && sleepAvailable(minecraft, level);
		boolean zombiesCanBurn = !spinning && exposedZombiesCanBurn(level);
		current = TRACKER.observe(spinning, sleepAvailable, zombiesCanBurn, System.currentTimeMillis());
	}

	public static WatchGlow.Frame current() {
		WatchGlow.Frame frame = TRACKER.frame(System.currentTimeMillis());
		current = frame;
		return frame;
	}

	static boolean sleepAvailable(Minecraft minecraft, ClientLevel level) {
		Vec3 pos = minecraft.player != null ? minecraft.player.position() : Vec3.ZERO;
		BedRule rule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos);
		return rule.canSleep(level);
	}

	/**
	 * True when vanilla would allow an exposed undead under open sky to burn.
	 * Matches {@code Mob.isSunBurnTick} without the per-tick random chance,
	 * rain, water, or helmet checks: those decide whether a particular mob
	 * ignites, not whether sunlight has become strong enough.
	 */
	static boolean exposedZombiesCanBurn(ClientLevel level) {
		if (!level.environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, Vec3.ZERO)) {
			return false;
		}
		int rawBrightness = Math.max(15 - level.getSkyDarken(), 0);
		float v = rawBrightness / 15.0F;
		float curved = v / (4.0F - 3.0F * v);
		float brightness = Mth.lerp(level.dimensionType().ambientLight(), curved, 1.0F);
		return brightness > 0.5F;
	}
}
