package com.createengines.engine.sim;

import java.util.List;

/**
 * The braking a lifted throttle gives ({@code crankshaft.liftOffBraking}). Left to its friction an engine coasts down slowly, so
 * after its throttle or rack is closed it is braked until it has stopped falling: by the torque it is falling short by,
 * {@code liftOffBraking - 1} times over, which has it lose speed that many times as fast. The brake is nothing once the engine
 * makes what it needs again, so no settled speed moves, and nothing until the pedal is closed, so a climb, an idle and a load
 * that drags the crank down run as they did.
 * <p>
 * Nor is an engine braked while it misses, with fuel going in that does not light: the shortfall is then no closed pedal's,
 * and braking it would take the crank under the speed its next good charge needs.
 * <p>
 * The shortfall is the mean over the last whole cycle's worth of crank travel, so the compression of one stroke is not taken for
 * a fall, and the brake comes on smoothly as the cycle fills with the closed throttle.
 */
final class Overrun {

	/** Crank degrees in one slice of the cycle. */
	private static final double SLICE = 10;
	private static final int SLICES = (int) (SimMath.CYCLE / SLICE);
	/** A pedal that moved no more than this has not moved. */
	static final double PEDAL_STEP = 1e-9;
	/** No braking at or under this speed, so it never stalls a crank, rising to all of it at {@link #FULL_RPM}. */
	static final double FREE_RPM = 60;
	static final double FULL_RPM = 120;
	/** For a governor turned down, the braking is all there only this share above the speed it is to hold, and nothing at it. */
	static final double GOVERNED_FADE = 0.4;
	/** A shortfall under this share of the worst since the pedal was closed is braked less, down to nothing as it goes. */
	static final double TAPER = 0.75;

	/** Net work done on the crank in each of the last slices, a ring whose oldest entry is at {@code next}. */
	private final double[] work = new double[SLICES];
	private int next;
	private int count;
	private double degreesIn;
	private double workIn;
	private double sum;
	/** How far open the pedal was a tick ago; not a number before the first. */
	private double pedal = Double.NaN;
	private boolean lifted;
	/** Whether the braking is a governor's, which goes down to the speed it holds. */
	private boolean governed;
	/** Whether a cylinder's last cycle took fuel in and did not light it. */
	private boolean missing;
	/** Crank degrees turned since the pedal was closed. */
	private double turned;
	/** The most work a cycle has fallen short by since the pedal was closed. */
	private double worst;
	/** The speeds, RPM, the braking starts from and is all there at. */
	private double free = FREE_RPM;
	private double full = FULL_RPM;

	/** Once a tick, before the crank turns: how far open the throttles and racks are. */
	void pedal(List<CylinderModel> cylinders) {
		double open = 0;
		missing = false;
		for (int i = 0; i < cylinders.size(); i++) {
			CylinderModel cylinder = cylinders.get(i);
			open += cylinder.intakeFactor * cylinder.fuelTrim * cylinder.rack;
			CycleStats last = cylinder.lastCycle();
			missing |= last.fuelInjected > 0 && !last.result.fired();
		}
		pedal(open / cylinders.size());
	}

	/** As above, from the one figure: the mean over the cylinders, which is not a number with none. */
	void pedal(double open) {
		if (open < pedal - PEDAL_STEP)
			lift();
		else if (open > pedal + PEDAL_STEP)
			lifted = false;
		pedal = open;
	}

	/** The governor was turned down to hold {@code rpm}, which the throttles and racks do not show. */
	void turnedDown(double rpm) {
		lift();
		governed = true;
		brakeDownTo(rpm);
	}

	/**
	 * The governor was turned up to hold {@code rpm}: a braking it began stops at that speed now, not at the lower one, or it
	 * would drag the crank under the speed asked for and could stall it. A closed throttle's braking is left as it is.
	 */
	void turnedUp(double rpm) {
		if (governed)
			brakeDownTo(rpm);
	}

	private void brakeDownTo(double rpm) {
		free = Math.max(FREE_RPM, rpm);
		full = Math.max(FULL_RPM, rpm * (1 + GOVERNED_FADE));
	}

	/** The pedal was closed: brakes from the next whole cycle's shortfall on. */
	void lift() {
		lifted = true;
		governed = false;
		free = FREE_RPM;
		full = FULL_RPM;
		turned = 0;
		worst = 0;
	}

	/** Takes in a step of the crank and the work it did: the cylinders', less friction and load, without this brake. */
	void turn(double netWork, double degrees) {
		turned += degrees;
		double perDegree = netWork / degrees;
		while (degreesIn + degrees >= SLICE) {
			double part = SLICE - degreesIn;
			double slice = workIn + part * perDegree;
			work[next] = slice;
			next = (next + 1) % SLICES;
			count = Math.min(SLICES, count + 1);
			// Added up afresh every time, so the total never drifts
			sum = 0;
			for (double each : work)
				sum += each;
			degrees -= part;
			degreesIn = 0;
			workIn = 0;
		}
		degreesIn += degrees;
		workIn += degrees * perDegree;
		// A whole cycle on the closed pedal that lost nothing: it has settled
		if (lifted && turned >= SimMath.CYCLE && count == SLICES && sum >= 0)
			lifted = false;
	}

	/** Braking torque at {@code omega}, rad/s. */
	double torque(double omega) {
		if (!lifted || missing || count < SLICES || !(sum < 0))
			return 0;
		worst = Math.max(worst, -sum);
		double share = SimMath.clamp((EngineSimulation.omegaToRpm(omega) - free) / (full - free), 0, 1);
		double taper = Math.min(1, -sum / (TAPER * worst));
		return (Tuning.liftOffBraking - 1) * -sum / Math.toRadians(SimMath.CYCLE) * share * taper;
	}

	/** Forgets the cycle it has seen, e.g. when the crank stops. */
	void forget() {
		// What is in the ring is all written over before a whole cycle is counted again
		next = 0;
		count = 0;
		degreesIn = 0;
		workIn = 0;
		lifted = false;
		missing = false;
		turned = 0;
		worst = 0;
		free = FREE_RPM;
		full = FULL_RPM;
	}

	/** Carries on from where {@code other} is, braking and all. */
	void copyFrom(Overrun other) {
		System.arraycopy(other.work, 0, work, 0, SLICES);
		next = other.next;
		count = other.count;
		degreesIn = other.degreesIn;
		workIn = other.workIn;
		sum = other.sum;
		pedal = other.pedal;
		lifted = other.lifted;
		governed = other.governed;
		missing = other.missing;
		turned = other.turned;
		worst = other.worst;
		free = other.free;
		full = other.full;
	}
}
