package com.createengines.client.designer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DesignerCameraTest {

	@Test
	void aPlaceOfTheViewFallsBackOnThePointThatDrewIt() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		for (double turn = -180; turn <= 180; turn += 45)
			for (double tilt = -60; tilt <= 60; tilt += 30) {
				camera.turn(turn - camera.yaw(), tilt - camera.pitch());
				double[] seen = camera.project(3, 4, 11);
				assertArrayEquals(new double[] {3, 4, 11}, camera.at(seen[0], seen[1], seen[2]), 1e-9);
			}
	}

	@Test
	void lookingDownTheRayRunsDownwardsIntoTheDesign() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		double[] near = camera.near(0, 0), far = camera.far(0, 0);
		assertTrue(near[1] > far[1]);
		// The camera's yaw as a player's: the ray and the yaw point the same way across the floor
		double yaw = Math.toRadians(camera.lookYaw());
		double across = Math.hypot(far[0] - near[0], far[2] - near[2]);
		assertEquals((far[0] - near[0]) / across, -Math.sin(yaw), 1e-6);
		assertEquals((far[2] - near[2]) / across, Math.cos(yaw), 1e-6);
		assertEquals(camera.pitch(), camera.lookPitch(), 1e-6);
	}

	@Test
	void aDragDrawsARowAlongTheAxisItRunsWith() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		for (int axis = 0; axis < 3; axis++)
			for (int cells : new int[] {-3, 1, 5}) {
				double[] from = camera.project(8, 2, 8);
				double[] to = camera.project(8 + (axis == 0 ? cells : 0), 2 + (axis == 1 ? cells : 0), 8 + (axis == 2 ? cells : 0));
				int[] wanted = new int[3];
				wanted[axis] = cells;
				assertArrayEquals(wanted, camera.along(to[0] - from[0], to[1] - from[1]));
			}
		assertArrayEquals(new int[3], camera.along(0, 0));
	}

	@Test
	void anAxisSeenEndOnIsNeverDrawnAlong() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		camera.turn(-camera.yaw(), -camera.pitch());
		// Looking straight along z: a drag can only mean across or up
		assertEquals(0, camera.along(30, -40)[2]);
	}

	@Test
	void theWheelGoesToWhatTheMouseIsOn() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		double[] under = camera.at(40, -25, 0);
		camera.zoom(3, 40, -25);
		assertArrayEquals(under, camera.at(40, -25, 0), 1e-9);
	}

	@Test
	void panningCarriesTheDesignWithTheMouse() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		double[] held = camera.at(5, 5, 0);
		camera.pan(12, -7);
		assertArrayEquals(held, camera.at(17, -2, 0), 1e-9);
		for (int i = 0; i < 100; i++)
			camera.pan(500, 500);
		assertTrue(Math.abs(camera.centreX() - 8) <= 10 && Math.abs(camera.centreY() - 2) <= 10 && Math.abs(camera.centreZ() - 8) <= 10,
			"The build cannot be lost off the edge");
	}

	@Test
	void framingPutsEveryCornerInTheView() {
		for (double yaw = 0; yaw < 360; yaw += 30) {
			DesignerCamera camera = new DesignerCamera(8, 2, 8);
			camera.turn(yaw - camera.yaw(), 0);
			camera.frame(new double[] {1, 0, 3}, new double[] {15, 6, 9}, 198, 124);
			for (int corner = 0; corner < 8; corner++) {
				double[] seen = camera.project((corner & 1) == 0 ? 1 : 15, (corner & 2) == 0 ? 0 : 6, (corner & 4) == 0 ? 3 : 9);
				assertTrue(Math.abs(seen[0]) <= 99 && Math.abs(seen[1]) <= 62, "corner " + corner + " at " + seen[0] + ", " + seen[1]);
			}
		}
		DesignerCamera one = new DesignerCamera(8, 2, 8);
		one.frame(new double[] {4, 0, 4}, new double[] {5, 1, 5}, 198, 124);
		assertEquals(DesignerCamera.FRAME_SCALE, one.scale(), "A single block is not blown up");
	}

	@Test
	void theCornersComeRoundInFour() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		for (double corner : new double[] {125, 215, 305, 35}) {
			camera.nextCorner();
			assertEquals(corner, camera.yaw(), 1e-9);
		}
		camera.turn(20, 0);
		camera.nextCorner();
		assertEquals(125, camera.yaw(), 1e-9, "From between two, on to the next");
	}

	@Test
	void aPlaceOfTheViewFallsOnThePlaneAskedFor() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		for (int axis = 0; axis < 3; axis++) {
			double[] at = camera.onPlane(10, 20, axis, 4.5);
			assertEquals(4.5, at[axis], 1e-9);
			double[] seen = camera.project(at[0], at[1], at[2]);
			assertEquals(10, seen[0], 1e-6);
			assertEquals(20, seen[1], 1e-6);
		}
		camera.turn(0, -camera.pitch());
		assertNull(camera.onPlane(10, 20, 1, 4.5), "Looking along a plane, nothing falls on it");
	}

	@Test
	void aViewThatChangesSizeKeepsItsShareOfTheDesign() {
		DesignerCamera camera = new DesignerCamera(8, 2, 8);
		double scale = camera.scale();
		camera.resize(1.5);
		assertEquals(scale * 1.5, camera.scale(), 1e-9);
		for (double bad : new double[] {0, -2, Double.NaN, Double.POSITIVE_INFINITY})
			camera.resize(bad);
		assertEquals(scale * 1.5, camera.scale(), 1e-9);
		camera.resize(1000);
		assertEquals(DesignerCamera.MAX_SCALE, camera.scale());
		camera.resize(1e-6);
		assertEquals(DesignerCamera.MIN_SCALE, camera.scale());
	}

	@Test
	void turningAndZoomingStayInBounds() {
		DesignerCamera camera = new DesignerCamera(0, 0, 0);
		camera.turn(0, 500);
		assertEquals(DesignerCamera.MAX_PITCH, camera.pitch());
		camera.turn(0, -500);
		assertEquals(-DesignerCamera.MAX_PITCH, camera.pitch());
		camera.zoom(100);
		assertEquals(DesignerCamera.MAX_SCALE, camera.scale());
		camera.zoom(-100);
		assertEquals(DesignerCamera.MIN_SCALE, camera.scale());
	}
}
