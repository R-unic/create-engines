package com.createengines.engine.sim;

/**
 * All that {@link Combustion} is told about the engine around the charge: what is set and fitted on its cylinder, the air
 * and block around it, and where its heat goes. A cylinder answers through {@link CylinderInputs}; the gas itself is
 * the {@link Charge} and the geometry is behind {@link CycleDrive}. Read live, so nothing is copied each step.
 */
interface CombustionInputs {

	// The injector and what trims its shot; each as on CylinderModel
	FuelSupply fuelSupply();

	double usualShot(FuelSpec fuel);

	double injectorLimit(FuelSpec fuel);

	double rack();

	double metering();

	double fuelTrim();

	double governor();

	double governedFuel();

	double airMatch();

	InjectorAssist assist();

	/** Draws the oil a leaking turbo seal passes into this injection and returns it, mB; 0 with no leak. */
	double drawSealOil();

	/** What that oil burns as. */
	FuelSpec sealFuel();

	/** Fresh charge below which there is no air to burn. */
	default double leastAir() {
		return CylinderModel.MIN_FRESH_AIR;
	}

	// Lighting the charge
	IgnitionSource ignition();

	IgnitionCoil coil();

	FuelSupply pilotSupply();

	double lightingHeat();

	/** Whether only a spark lights it, as in a rotor chamber: it never lights itself. */
	boolean sparkOnly();

	/** Share of a spark fuel's shot that leaves through the exhaust as it goes in. */
	double shortCircuit();

	/** How many times longer than usual a charge burns when nothing but compression (or a pilot) lit it. */
	double compressionBurn();

	/** Share of a spark-lit charge lost, at the speed the engine is turning now, to an exhaust port off its tune. */
	double offTuneLoss();

	/** Whether a worn plug that misses {@code share} of its sparks drops this one; counts it, so ask once a spark. */
	boolean missesSpark(double share);

	/** How many times the air's own oxygen the charge holds, 1 with no nitrous. */
	double nitrousCharge();

	// The burn
	double ignitionDelay();

	double burnDuration();

	double intakePressure();

	double coldness();

	double hotness();

	Wear.State wear();

	double ringSeal();

	double rotorEarlyLoss();

	double rotorBoostGain();

	/** Takes the heat a burn released, as it counts towards heating the block. */
	void burned(double heat);
}
