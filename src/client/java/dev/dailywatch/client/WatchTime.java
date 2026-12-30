package dev.dailywatch.client;

import dev.dailywatch.ClockAngles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Reads the time the wristwatch should display.
 *
 * <p>Vanilla 26.4 decides clock behaviour in {@code assets/minecraft/items/clock.json}:
 * in {@code minecraft:overworld} the {@code minecraft:time} property uses
 * {@code source: daytime} (with wobble defaulting to true); every other
 * dimension falls through to {@code source: random}. We mirror that dimension
 * check. Overworld hands follow {@link Level#getOverworldClockTime()} so the
 * analog face matches world time. Elsewhere the hands spin independently,
 * matching the vanilla clock's broken-dimension behaviour.
 */
public final class WatchTime {
	private static final RandomSource RANDOM = RandomSource.create();

	private WatchTime() {
	}

	public record Hands(float hourDegrees, float minuteDegrees, boolean spinning) {
	}

	public static Hands sample(float partialTick) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return new Hands(0.0F, 0.0F, false);
		}

		// Same rule as clock.json: only the overworld uses daytime.
		if (!clocksSpin(level)) {
			double dayTime = level.getOverworldClockTime() + partialTick;
			return new Hands(ClockAngles.hourHandDegrees(dayTime), ClockAngles.minuteHandDegrees(dayTime), false);
		}

		// Vanilla Time.TimeSource.RANDOM returns a new value every query.
		return new Hands(RANDOM.nextFloat() * 360.0F, RANDOM.nextFloat() * 360.0F, true);
	}

	/**
	 * Same dimension check {@code clock.json} uses: only the overworld keeps a
	 * steady daytime clock. Glow notifications reuse this so they stay off
	 * wherever the hands spin.
	 */
	public static boolean clocksSpin(ClientLevel level) {
		return level.dimension() != Level.OVERWORLD;
	}
}
