package com.createengines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.config.Temperatures.Unit;

class TemperaturesTest {

	@Test
	void celsiusIsTheNumberWithItsSign() {
		assertEquals("90°C", Temperatures.format(90, Unit.CELSIUS));
		assertEquals("-273°C", Temperatures.format(-273, Unit.CELSIUS));
	}

	@Test
	void fahrenheitConvertsAbsoluteTemperatures() {
		assertEquals("32°F", Temperatures.format(0, Unit.FAHRENHEIT));
		assertEquals("212°F", Temperatures.format(100, Unit.FAHRENHEIT));
		assertEquals("68°F", Temperatures.format(20, Unit.FAHRENHEIT));
		assertEquals("194°F", Temperatures.format(90, Unit.FAHRENHEIT));
		assertEquals("-40°F", Temperatures.format(-40, Unit.FAHRENHEIT));
	}

	@Test
	void aDifferenceTakesNoOffset() {
		assertEquals(10, Temperatures.difference(10, Unit.CELSIUS));
		assertEquals(18, Temperatures.difference(10, Unit.FAHRENHEIT));
		assertEquals(0, Temperatures.difference(0, Unit.FAHRENHEIT));
	}

	@Test
	void theDefaultUnitIsCelsius() {
		assertEquals(Unit.CELSIUS, Unit.values()[0]);
	}
}
