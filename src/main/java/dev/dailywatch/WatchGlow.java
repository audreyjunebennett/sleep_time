package dev.dailywatch;

/**
 * Once-per-transition glow pulses for the Daily Watch face.
 *
 * <p>This class has no Minecraft dependency so the trigger rules can be
 * unit-tested without bootstrapping the game. The client feeds it the live
 * vanilla sleep and zombie-burn flags.
 *
 * <p>A pulse lasts {@link #DURATION_MS} and rises twice, then returns to 0.
 */
public final class WatchGlow {
	public static final int DURATION_MS = 3000;

	private WatchGlow() {
	}

	public enum Kind {
		NONE,
		EVENING,
		MORNING
	}

	public record Frame(Kind kind, float intensity) {
		public static final Frame IDLE = new Frame(Kind.NONE, 0.0F);

		public boolean active() {
			return kind != Kind.NONE && intensity > 0.0F;
		}
	}

	/**
	 * Soft two-beat envelope. Starts and ends at 0 so the ivory face never pops.
	 * Peaks near 0.75 s and 2.25 s.
	 */
	public static float intensity(long elapsedMs) {
		if (elapsedMs <= 0L || elapsedMs >= DURATION_MS) {
			return 0.0F;
		}
		float t = elapsedMs / (float) DURATION_MS;
		float wave = 0.5F - 0.5F * (float) Math.cos(t * 4.0 * Math.PI);
		float fade = t < 0.82F ? 1.0F : (1.0F - t) / 0.18F;
		return wave * fade;
	}

	/**
	 * Tracks the last observed vanilla flags and starts a glow only on a rising
	 * edge. The first observation, a world/dimension reset, and spinning-clock
	 * dimensions never start a pulse.
	 */
	public static final class Tracker {
		private boolean observed;
		private boolean lastSleepAvailable;
		private boolean lastZombiesCanBurn;
		private Kind active = Kind.NONE;
		private long startedAtMs;

		public void reset() {
			observed = false;
			lastSleepAvailable = false;
			lastZombiesCanBurn = false;
			active = Kind.NONE;
			startedAtMs = 0L;
		}

		public Frame observe(boolean spinningClock, boolean sleepAvailable, boolean zombiesCanBurn, long nowMs) {
			if (spinningClock) {
				reset();
				return Frame.IDLE;
			}

			if (!observed) {
				observed = true;
				lastSleepAvailable = sleepAvailable;
				lastZombiesCanBurn = zombiesCanBurn;
				return frame(nowMs);
			}

			if (!lastSleepAvailable && sleepAvailable) {
				start(Kind.EVENING, nowMs);
			} else if (!lastZombiesCanBurn && zombiesCanBurn) {
				start(Kind.MORNING, nowMs);
			}

			lastSleepAvailable = sleepAvailable;
			lastZombiesCanBurn = zombiesCanBurn;
			return frame(nowMs);
		}

		public Frame frame(long nowMs) {
			if (active == Kind.NONE) {
				return Frame.IDLE;
			}
			long elapsed = nowMs - startedAtMs;
			if (elapsed >= DURATION_MS) {
				active = Kind.NONE;
				return Frame.IDLE;
			}
			return new Frame(active, intensity(elapsed));
		}

		private void start(Kind kind, long nowMs) {
			active = kind;
			startedAtMs = nowMs;
		}
	}
}
