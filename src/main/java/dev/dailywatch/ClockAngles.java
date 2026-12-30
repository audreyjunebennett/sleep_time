package dev.dailywatch;

/**
 * Converts Minecraft day time into a conventional 12-hour analog watch.
 *
 * <p>Vanilla day time 0 is 06:00. A full day is 24000 ticks, so:
 * <ul>
 *   <li>tick 0 → 6:00 AM</li>
 *   <li>tick 6000 → 12:00 noon</li>
 *   <li>tick 13000 → 7:00 PM</li>
 *   <li>tick 18000 → 12:00 midnight</li>
 * </ul>
 *
 * <p>This class has no Minecraft dependency so the math can be unit-tested
 * without bootstrapping the game.
 */
public final class ClockAngles {
	public static final int DAY_TICKS = 24000;
	/** Ticks from midnight-equivalent 06:00 origin to a 24-hour clock hour. */
	public static final double TICKS_PER_HOUR = 1000.0;

	private ClockAngles() {
	}

	/** Wrap any tick value into {@code [0, 24000)}. */
	public static double wrapDayTime(double dayTime) {
		double wrapped = dayTime % DAY_TICKS;
		return wrapped < 0.0 ? wrapped + DAY_TICKS : wrapped;
	}

	/**
	 * Hours since midnight on a 24-hour clock, in {@code [0, 24)}.
	 * Tick 0 is 6.0 (6:00 AM).
	 */
	public static double hoursSinceMidnight(double dayTime) {
		return (6.0 + wrapDayTime(dayTime) / TICKS_PER_HOUR) % 24.0;
	}

	/** Hour hand angle in degrees, 0 = 12 o'clock, clockwise. */
	public static float hourHandDegrees(double dayTime) {
		double hours = hoursSinceMidnight(dayTime);
		double hour12 = hours % 12.0;
		return (float) (hour12 * 30.0);
	}

	/** Minute hand angle in degrees, 0 = 12 o'clock, clockwise. */
	public static float minuteHandDegrees(double dayTime) {
		double hours = hoursSinceMidnight(dayTime);
		double minutes = (hours - Math.floor(hours)) * 60.0;
		return (float) (minutes * 6.0);
	}

	/** Whole hours on a 24-hour clock, for tests and debug. */
	public static int hour24(double dayTime) {
		return (int) Math.floor(hoursSinceMidnight(dayTime) + 1.0e-6);
	}

	/** Whole minutes, for tests and debug. */
	public static int minute(double dayTime) {
		double hours = hoursSinceMidnight(dayTime);
		return (int) Math.floor((hours - Math.floor(hours)) * 60.0 + 1.0e-6);
	}
}
