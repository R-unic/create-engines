package com.createengines.client.designer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
