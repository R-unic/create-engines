package com.createengines.api.sim;

import com.createengines.engine.sim.ChamberCore;

/**
 * A combustion chamber an addon drives: the addon supplies only its geometry (the volume of the gas against the crank angle, and how
 * far its intake and exhaust valves or ports are open), and gets the mod's gas, injection, ignition and burn: fuels and pack fuel
 * data, boost and intercooling through {@link #setIntakePressure}, cold starts, pre-ignition, soot, and a lean or rich charge that
 * will not light. It is what the mod's own cylinder runs on, with the cylinder's own parts taken away.
 * <p>
 * Units are the simulation's: ambient pressure and temperature are 1 and an ordinary cylinder's swept volume is 1 (some
 * figures to start from: flows around 25 per second, ignition delay 0.016 s, burn 0.047 s, which are
 * already scaled by the mod's speed gain). Gas is a charge of moles at a temperature; pressure is moles times temperature over volume.
 * <p>
 * It works in the chamber's own cycle, which repeats every {@code cycleDegrees} of crank angle: 720 for a four-stroke, 360 for a
 * two-stroke or a uniflow opposed-piston cylinder, whatever else the geometry does (two pistons in one bore are just a volume that is
 * the sum of both). {@link #step} is told the angle in that cycle, increasing; for a crank turning the other way, pass
 * {@code cycleDegrees - angle}. Nothing allocates in {@link #step}. Not thread-safe: it is stepped with its source, from one thread.
 * <p>
 * Pure Java, like the rest of the package. <b>Added in API 1.5</b>, moved to this package in API 2.0.
 */
public final class Chamber {

	/** What only the addon knows: the shape of its chamber over one cycle. */
	public interface Geometry {

		/** Volume of the gas at {@code cycleAngle} degrees into the cycle, in swept-volume units; never zero (there is always clearance). */
		double volume(double cycleAngle);

		/** How far open the intake valve or port is at that angle, 0 (shut) to 1 (fully open). */
		double intakeOpening(double cycleAngle);

		/** How far open the exhaust valve or port is, 0 to 1. */
		double exhaustOpening(double cycleAngle);
	}

	private final ChamberCore core;

	/**
	 * @param geometry       the chamber's volume and valve opening over one cycle
	 * @param cycleDegrees   crank degrees in one cycle: 720 for a four-stroke, 360 for a two-stroke
	 * @param injectionAngle cycle angle at which fuel is injected, degrees
	 * @param sparkAngle     cycle angle at which a spark plug fires, degrees; {@link Double#NaN} for none
	 * @param intakeFlow     how fast pressure relaxes through a fully open intake, per second
	 * @param exhaustFlow    the same through a fully open exhaust
	 * @param maxFuelPerShot fuel a full shot delivers, mB
	 * @param ignitionDelay  seconds from injection to autoignition
	 * @param burnDuration   seconds to burn a full shot once lit
	 */
	public Chamber(Geometry geometry, double cycleDegrees, double injectionAngle, double sparkAngle, double intakeFlow,
				   double exhaustFlow, double maxFuelPerShot, double ignitionDelay, double burnDuration) {
		core = new ChamberCore(geometry, cycleDegrees, injectionAngle, sparkAngle, intakeFlow, exhaustFlow, maxFuelPerShot,
			ignitionDelay, burnDuration);
	}

	private Chamber(ChamberCore core) {
		this.core = core;
	}

	/**
	 * A new chamber of the same shape and settings, in the state of a new one, for {@code TorqueSource.ratingCopy}. With
	 * {@code unlimitedFuel} it burns as much of whatever fuel this one is given as it asks for, so the dynamometer sees what the
	 * chamber does with a full tank. The copy shares nothing that stepping changes.
	 */
	public Chamber copy(boolean unlimitedFuel) {
		return new Chamber(core.copy(unlimitedFuel));
	}

	/** Takes the fuel the engine gave the source (see {@link TorqueSource#setFuelFeed}); a feed that is not the engine's gives none. */
	public void setFuelFeed(FuelFeed feed) {
		core.setFuelFeed(feed);
	}

	/** Whether the chamber has a spark plug, firing at the spark angle with all the electricity it wants. Without one it is compression ignition. */
	public void setSparkPlug(boolean fitted) {
		core.setSparkPlug(fitted);
	}

	/** Share of a full shot the injector gives, 0 to 1. */
	public void setThrottle(double rack) {
		core.setThrottle(rack);
	}

	/** How cold the block is, 0 (warm) to 1, as {@link TorqueSource#setColdness} is told. */
	public void setColdness(double coldness) {
		core.setColdness(coldness);
	}

	public double intakePressure() {
		return core.intakePressure();
	}

	/** Pressure of the air the intake draws on; an addon's {@link Breather} source forwards the engine's value here. */
	public void setIntakePressure(double pressure) {
		core.setIntakePressure(pressure);
	}

	public double intakeTemperature() {
		return core.intakeTemperature();
	}

	public void setIntakeTemperature(double temperature) {
		core.setIntakeTemperature(temperature);
	}

	/**
	 * The least pressure the intake pushes at, as the blower or crankcase pump of a two-stroke does: with both ports open at once a
	 * chamber is only scavenged (burnt gas swept out by fresh air) if the intake pushes harder than the exhaust holds. Boost from the
	 * engine still counts when it is higher. 1, which is none, by default.
	 */
	public void setScavengePressure(double pressure) {
		core.setScavengePressure(pressure);
	}

	public double exhaustPressure() {
		return core.exhaustPressure();
	}

	/** Pressure the exhaust blows down into: above 1 where a turbine holds it up. */
	public void setExhaustPressure(double pressure) {
		core.setExhaustPressure(pressure);
	}

	/**
	 * Advances the chamber {@code delta} degrees (which must be positive and less than a cycle) taking {@code dt} seconds, from
	 * {@code cycleAngle}. Returns the p·dV work done on the crank, negative while the gas is being compressed. The gas is carried over
	 * from step to step, so steps must follow each other in order.
	 */
	public double step(double cycleAngle, double delta, double dt) {
		return core.step(cycleAngle, delta, dt);
	}

	/** Empties the chamber to stale gas at ambient pressure, with the volume it has at {@code cycleAngle}; it must breathe before it can fire. */
	public void resetGas(double cycleAngle) {
		core.resetGas(cycleAngle);
	}

	/** Fuel the last {@link #step} took in, mB: the source returns it from {@code fuelUsedLastStep}. */
	public double fuelUsedLastStep() {
		return core.fuelUsedLastStep();
	}

	/** Closes a tick's accounting; call from the source's {@code endTick}. */
	public void endTick() {
		core.endTick();
	}

	/** Heat the chamber put into its exhaust during the last whole tick: what the source returns from {@code exhaustHeatLastTick}. */
	public double exhaustHeatLastTick() {
		return core.exhaustHeatLastTick();
	}

	/** Whether the last cycle lit its charge: what {@code TorqueSource.fired} answers. */
	public boolean fired() {
		return core.fired();
	}

	/** What {@code TorqueSource.unburnedFraction} answers: the share of the last cycle's fuel that did not burn and was not still burning as it ended, negative if it took none. */
	public double unburnedFraction() {
		return core.unburnedFraction();
	}

	/** Soot the exhaust carried out since the last call, mB of unburned fuel; empties the count. */
	public double takeSoot() {
		return core.takeSoot();
	}

	/**
	 * Work per 720 degrees of crank at full rack, in {@code TorqueSource.availableWork}'s terms: the last cycle's work, grown to what a full
	 * shot would have burned in the air it had, and scaled from this chamber's cycle to the engine's.
	 */
	public double availableWork() {
		return core.availableWork();
	}
}
