package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

/** A pushrod rises with its valve's lift, and the rocker it pushes tips the way that raises its outer end. */
class PushrodGeometryTest {

	@Test
	void aPushrodRestsAtNoLiftAndRisesByTheCamsStrokeAtFull() {
		assertEquals(0, PushrodGeometry.rise(0));
		assertEquals(PushrodGeometry.LIFT_PX / 16, PushrodGeometry.rise(1), 1e-6);
		assertEquals(PushrodGeometry.rise(1), PushrodGeometry.rise(7), "a lift past full is clamped");
		assertEquals(0, PushrodGeometry.rise(-1), "and so is one below none");
	}

	@Test
	void theRockerTipsFartherTheMoreThePushrodRisesAndRaisesItsOuterEnd() {
		assertEquals(0, PushrodGeometry.rockerAngle(0), 1e-9);
		float half = PushrodGeometry.rockerAngle(0.5);
		float full = PushrodGeometry.rockerAngle(1);
		assertTrue(half < 0 && full < half, "negative about the frame's X axis, and more so at full lift");
		// The arm's outer end, one contact distance out from the pivot, is raised by exactly what the pushrod rose
		double raised = PushrodGeometry.CONTACT_PX * Math.sin(Math.toRadians(-full));
		assertEquals(PushrodGeometry.LIFT_PX, raised, 1e-4);
		assertTrue(-full < 45, "never so far that the arm looks broken");
	}

	@Test
	void theRockerPushesItsValveStemInFartherTheMoreItTipsAndNeverBuriesTheCap() {
		assertEquals(0, PushrodGeometry.stemTravel(0), 1e-9);
		assertTrue(PushrodGeometry.stemTravel(0.5) > 0 && PushrodGeometry.stemTravel(1) > PushrodGeometry.stemTravel(0.5));
		// The cap begins a pixel and a half out from the stem's origin: at full lift it is still outside the head's face
		assertTrue(PushrodGeometry.STEM_BASE_Z + 1.5 - 16 * PushrodGeometry.stemTravel(1) > 16);
		// And at rest its outer face, 2.25 pixels out, meets the finger
		assertEquals(PushrodGeometry.FINGER_Z, PushrodGeometry.STEM_BASE_Z + 2.25, 1e-9);
	}

	@Test
	void thePushrodsForkHoldsThePinThroughTheRockerFromRestToFullLift() throws IOException {
		double pinZ = PushrodGeometry.PIVOT_Z + PushrodGeometry.CONTACT_PX;
		assertTrue(elements("cylinder_head/rocker").stream()
			.anyMatch(e -> Math.abs(e.middle(1) - PushrodGeometry.PIVOT_Y) < 1e-6 && Math.abs(e.middle(2) - pinZ) < 1e-6),
			"the rocker has a pin where the pushrod works it, so pin and rod rise together");

		List<Element> rod = elements("cylinder/pushrod");
		double top = rod.stream().mapToDouble(e -> e.to[1]).max().orElseThrow();
		List<Element> cheeks = rod.stream().filter(e -> e.to[1] == top).toList();
		assertEquals(2, cheeks.size(), "a fork");
		// The rod is modelled in the cylinder's block, the rocker in the head's, one block along the bore
		double headTop = top - 16;
		double liftedZ = PushrodGeometry.PIVOT_Z
			+ PushrodGeometry.CONTACT_PX * Math.cos(Math.toRadians(PushrodGeometry.rockerAngle(1)));
		for (Element cheek : cheeks) {
			assertTrue(headTop > PushrodGeometry.PIVOT_Y, "the cheeks reach past the pin");
			assertTrue(cheek.from[2] <= liftedZ && liftedZ <= cheek.to[2], "the pin swings no farther than the fork is deep");
		}
		double stemHalf = elements("cylinder_head/valve").stream().mapToDouble(e -> (e.to[0] - e.from[0]) / 2).max().orElseThrow();
		assertTrue(headTop + PushrodGeometry.LIFT_PX <= PushrodGeometry.STEM_AT_Y - stemHalf + 1e-6,
			"at full lift the fork stops short of the valve lying over it");
	}

	@Test
	void theRollerRestsOnItsLobeAndTheLinkReachesThePushrodAtEveryLift() {
		for (double lift = 0; lift <= 1; lift += 0.05) {
			double reach = PushrodGeometry.BASE_RADIUS + lift * (PushrodGeometry.NOSE_RADIUS - PushrodGeometry.BASE_RADIUS);
			assertEquals(PushrodGeometry.CAM_Z - reach, PushrodGeometry.rollerZ(lift) + PushrodGeometry.ROLLER_RADIUS, 1e-9);
			double length = PushrodGeometry.linkLength(lift);
			assertEquals(PushrodGeometry.LINK_PX, length, PushrodGeometry.LINK_PX / 10, "the straps barely stretch");
			double turn = Math.toRadians(PushrodGeometry.linkAngle(lift));
			assertEquals(PushrodGeometry.ROD_Z, PushrodGeometry.rollerZ(lift) + length * Math.sin(turn), 1e-4);
			assertEquals(PushrodGeometry.EYE_Y + lift * PushrodGeometry.LIFT_PX, PushrodGeometry.CAM_Y + length * Math.cos(turn),
				1e-4, "the link's top stays at the pushrod's foot");
		}
		assertTrue(PushrodGeometry.linkAngle(0) < PushrodGeometry.linkAngle(1), "it stands up as the nose comes round");
	}

	@Test
	void theModelsAreDrawnWhereTheLinkageExpectsThem() throws IOException {
		List<Element> lobe = elements("cam_lobe/intake");
		assertEquals(PushrodGeometry.BASE_RADIUS, 8 - lobe.stream().mapToDouble(e -> e.from[2]).min().orElseThrow(), 1e-9);
		assertEquals(PushrodGeometry.NOSE_RADIUS, lobe.stream().mapToDouble(e -> e.to[2]).max().orElseThrow() - 8, 1e-9);
		assertPin("cylinder/cam_follower", PushrodGeometry.CAM_Y, PushrodGeometry.rollerZ(0));
		assertPin("cylinder/pushrod", PushrodGeometry.EYE_Y, PushrodGeometry.ROD_Z);
		for (Element strap : elements("cylinder/cam_link")) {
			assertEquals(PushrodGeometry.ROD_Z, strap.middle(2), 1e-9);
			assertTrue(strap.from[1] < PushrodGeometry.CAM_Y && strap.to[1] > PushrodGeometry.CAM_Y + PushrodGeometry.LINK_PX,
				"each strap covers both pins");
		}
	}

	private static void assertPin(String model, double y, double z) throws IOException {
		assertTrue(elements(model).stream()
			.anyMatch(e -> Math.abs(e.middle(1) - y) < 1e-6 && Math.abs(e.middle(2) - z) < 1e-6),
			model + " has a pin at " + y + ", " + z);
	}

	@Test
	void theIntakesAndTheExhaustsValveGearNeverOverlap() throws IOException {
		for (String model : new String[] {"cylinder/cam_follower", "cylinder/cam_link", "cylinder/pushrod",
			"cylinder_head/rocker", "cylinder_head/valve"})
			for (Element e : elements(model))
				assertTrue(e.to[0] - e.from[0] <= PushrodGeometry.EXHAUST_AT - PushrodGeometry.INTAKE_AT + 1e-6,
					model + " is wider than the two lie apart");
	}

	/** One box of a model, its corners in pixels. */
	private record Element(double[] from, double[] to) {

		double middle(int axis) {
			return (from[axis] + to[axis]) / 2;
		}
	}

	private static List<Element> elements(String model) throws IOException {
		Path path = Path.of("src/main/resources/assets/create_engines/models/block", model + ".json");
		return List.of(new Gson().fromJson(Files.readString(path), Model.class).elements);
	}

	private record Model(Element[] elements) {
	}

	@Test
	void eachPushrodSitsOverItsOwnLobeWhicheverWayTheFrameFaces() {
		assertEquals(0, PushrodGeometry.across(PushrodGeometry.EXHAUST_AT, 1) + PushrodGeometry.across(PushrodGeometry.EXHAUST_AT, -1));
		assertEquals(-PushrodGeometry.across(PushrodGeometry.INTAKE_AT, 1), PushrodGeometry.across(PushrodGeometry.INTAKE_AT, -1));
		assertEquals(-3f / 16, PushrodGeometry.across(PushrodGeometry.INTAKE_AT, 1), 1e-6);
		assertTrue(Math.abs(PushrodGeometry.across(PushrodGeometry.INTAKE_AT, 1)
			- PushrodGeometry.across(PushrodGeometry.EXHAUST_AT, 1)) >= 2.5f / 16, "the two rods do not touch");
	}
}
