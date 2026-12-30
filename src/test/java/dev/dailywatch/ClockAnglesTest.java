package dev.dailywatch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClockAnglesTest {
	private static final float EPS = 0.05f;

	@Test
	void tick0IsSixAm() {
		assertEquals(6, ClockAngles.hour24(0));
		assertEquals(0, ClockAngles.minute(0));
		// 6:00 → hour hand straight down
		assertEquals(180.0f, ClockAngles.hourHandDegrees(0), EPS);
		assertEquals(0.0f, ClockAngles.minuteHandDegrees(0), EPS);
	}

	@Test
	void tick6000IsNoon() {
		assertEquals(12, ClockAngles.hour24(6000));
		assertEquals(0, ClockAngles.minute(6000));
		assertEquals(0.0f, ClockAngles.hourHandDegrees(6000), EPS);
		assertEquals(0.0f, ClockAngles.minuteHandDegrees(6000), EPS);
	}

	@Test
	void tick18000IsMidnight() {
		assertEquals(0, ClockAngles.hour24(18000));
		assertEquals(0, ClockAngles.minute(18000));
		assertEquals(0.0f, ClockAngles.hourHandDegrees(18000), EPS);
		assertEquals(0.0f, ClockAngles.minuteHandDegrees(18000), EPS);
	}

	@Test
	void tick13000IsSevenPm() {
		assertEquals(19, ClockAngles.hour24(13000));
		assertEquals(0, ClockAngles.minute(13000));
		// 7:00 → hour hand at 7 * 30°
		assertEquals(210.0f, ClockAngles.hourHandDegrees(13000), EPS);
		assertEquals(0.0f, ClockAngles.minuteHandDegrees(13000), EPS);
	}

	@Test
	void minuteHandMovesIndependently() {
		// 6:30 AM is 500 ticks after dawn: minute hand at 180°, hour hand halfway to 7.
		assertEquals(6, ClockAngles.hour24(500));
		assertEquals(30, ClockAngles.minute(500));
		assertEquals(180.0f, ClockAngles.minuteHandDegrees(500), EPS);
		assertEquals(195.0f, ClockAngles.hourHandDegrees(500), EPS);
	}

	@Test
	void wrapsPastOneDay() {
		assertEquals(ClockAngles.hourHandDegrees(0), ClockAngles.hourHandDegrees(24000), EPS);
		assertEquals(ClockAngles.minuteHandDegrees(6000), ClockAngles.minuteHandDegrees(30000), EPS);
	}
}
