package dev.dailywatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WatchGlowTest {
	@Test
	void firstObservationDoesNotTrigger() {
		WatchGlow.Tracker tracker = new WatchGlow.Tracker();
		WatchGlow.Frame frame = tracker.observe(false, true, false, 1_000L);
		assertEquals(WatchGlow.Kind.NONE, frame.kind());
		assertEquals(0.0F, frame.intensity(), 0.0F);
	}

	@Test
	void eveningGlowFiresOnceWhenSleepBecomesAvailable() {
		WatchGlow.Tracker tracker = new WatchGlow.Tracker();
		tracker.observe(false, false, false, 0L);

		WatchGlow.Frame started = tracker.observe(false, true, false, 100L);
		assertEquals(WatchGlow.Kind.EVENING, started.kind());

		WatchGlow.Frame peak = tracker.observe(false, true, false, 100L + 750L);
		assertEquals(WatchGlow.Kind.EVENING, peak.kind());
		assertTrue(peak.intensity() > 0.9F);

		WatchGlow.Frame stillNight = tracker.observe(false, true, false, 100L + 900L);
		assertEquals(WatchGlow.Kind.EVENING, stillNight.kind());

		WatchGlow.Frame after = tracker.observe(false, true, false, 100L + WatchGlow.DURATION_MS);
		assertEquals(WatchGlow.Kind.NONE, after.kind());

		WatchGlow.Frame again = tracker.observe(false, true, false, 5_000L);
		assertEquals(WatchGlow.Kind.NONE, again.kind());
	}

	@Test
	void morningGlowFiresOnceWhenZombiesCanBurn() {
		WatchGlow.Tracker tracker = new WatchGlow.Tracker();
		tracker.observe(false, true, false, 0L);

		WatchGlow.Frame started = tracker.observe(false, false, true, 50L);
		assertEquals(WatchGlow.Kind.MORNING, started.kind());

		WatchGlow.Frame later = tracker.observe(false, false, true, 50L + 800L);
		assertEquals(WatchGlow.Kind.MORNING, later.kind());
		assertTrue(later.intensity() > 0.5F);
	}

	@Test
	void spinningClockDimensionNeverTriggers() {
		WatchGlow.Tracker tracker = new WatchGlow.Tracker();
		tracker.observe(true, false, false, 0L);
		WatchGlow.Frame during = tracker.observe(true, true, true, 20L);
		assertEquals(WatchGlow.Kind.NONE, during.kind());
		assertFalse(during.active());
	}

	@Test
	void leavingSpinningDimensionDoesNotCountAsATransition() {
		WatchGlow.Tracker tracker = new WatchGlow.Tracker();
		tracker.observe(false, false, true, 0L);
		tracker.observe(true, false, false, 10L);
		WatchGlow.Frame back = tracker.observe(false, true, false, 20L);
		assertEquals(WatchGlow.Kind.NONE, back.kind());
	}

	@Test
	void pulseRisesTwiceThenReturnsToZero() {
		assertEquals(0.0F, WatchGlow.intensity(0L), 0.0F);
		assertTrue(WatchGlow.intensity(750L) > 0.95F);
		assertTrue(WatchGlow.intensity(1500L) < 0.08F);
		assertTrue(WatchGlow.intensity(2250L) > 0.85F);
		assertEquals(0.0F, WatchGlow.intensity(WatchGlow.DURATION_MS), 0.0F);
		assertEquals(0.0F, WatchGlow.intensity(WatchGlow.DURATION_MS + 250L), 0.0F);
	}
}
