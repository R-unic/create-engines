package com.createengines.content.cylinder;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.EnginePoses;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.CamProfile;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.topology.CylinderFault;

/**
 * Where a cylinder is in its cycle as its moving parts are drawn, for its effects and the engine's note: read from its cam
 * lobe, or, for the two-stroke its crankcase pumps, from its crank.
 *
 * @param look      the cycle as the effects read it: a four-stroke's marks, whichever engine this is ({@link TwoStrokeLook})
 * @param camRpm    the speed that moves it, as the RPM of a camshaft turning once to the cycle's two
 * @param notePhase where the engine is in its 720 degrees, to keep its note in step, or NaN to say nothing
 */
record CylinderCycle(double look, float camRpm, double notePhase) {

	static @Nullable CylinderCycle read(CylinderBlockEntity cylinder, CylinderStatus status, float renderTime) {
		boolean ported = cylinder.getBlockState()
			.getBlock() instanceof CylinderBlock block && block.ported();
		if (status.lobe() == null)
			return ported && !CylinderFault.BROKEN_CAM.in(status.faults()) ? crankcase(cylinder, status, renderTime) : null;
		if (!(LoadedBlocks.blockEntity(cylinder.getLevel(), status.lobe()) instanceof CamshaftBlockEntity lobe))
			return null;
		float camAngle = (float) Math.abs(lobe.rotation(renderTime) % 360);
		double cycle = CylinderModel.camCycleAngle(camAngle, lobe.lobeAngle() + status.lobeShift());
		CrankshaftBlockEntity crank = cylinder.crankThrow();
		float crankSpeed = crank == null ? 0 : Math.abs(crank.getTheoreticalSpeed());
		// A cam that is not geared to its engine has no fixed place in the cycle and is left out of the note, as it is from
		// the firing angles: a four-stroke's turns once to the crank's twice, a two-stroke's once to each turn
		float wanted = ported ? crankSpeed : crankSpeed / 2;
		boolean geared = crankSpeed != 0 && Math.abs(Math.abs(lobe.getTheoreticalSpeed()) - wanted) <= 0.005f * crankSpeed;
		double phase = Double.NaN;
		if (geared && !ported)
			phase = 2.0 * camAngle;
		else if (geared && onlyTwoStrokes(crank))
			phase = camAngle;
		return new CylinderCycle(ported ? TwoStrokeLook.of(cycle, CamProfile.UNIFLOW) : cycle, lobe.getTheoreticalSpeed(), phase);
	}

	/** A crankcase two-stroke has no cam: its ports follow its piston, so its crank says where it is. */
	private static @Nullable CylinderCycle crankcase(CylinderBlockEntity cylinder, CylinderStatus status, float renderTime) {
		double past = EnginePoses.pastTopDeadCentre(cylinder, renderTime);
		CrankshaftBlockEntity crank = cylinder.crankThrow();
		if (Double.isNaN(past) || crank == null)
			return null;
		float speed = crank.getTheoreticalSpeed();
		double phase = Double.NaN;
		if (onlyTwoStrokes(crank)) {
			double turned = (Math.signum(speed) * status.tdcAngle() + past) % 360;
			phase = turned < 0 ? turned + 360 : turned;
		}
		return new CylinderCycle(TwoStrokeLook.of(TwoStrokeLook.crankcaseCycle(past), CamProfile.CRANKCASE), speed, phase);
	}

	/** Whether the whole engine fires each turn, so that a place in one turn is a place in its note. */
	private static boolean onlyTwoStrokes(CrankshaftBlockEntity crank) {
		EngineSummary engine = crank.engineSummary();
		return engine != null && engine.cylinders() > 0 && engine.sound()
			.strokes()
			.count() == engine.cylinders();
	}
}
