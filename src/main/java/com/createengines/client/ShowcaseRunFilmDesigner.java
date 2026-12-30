package com.createengines.client;

import java.lang.reflect.Field;

import org.lwjgl.glfw.GLFW;

import com.createengines.CreateEngines;
import com.createengines.client.designer.BenchtopDesignerScreen;

import net.minecraft.client.Minecraft;

/**
 * What the film does at the Benchtop Designer's screen, as a hand would: its tabs by their number keys, and the test run's
 * sliders by the wheel. Part of {@link ShowcaseRunFilmTake}.
 */
final class ShowcaseRunFilmDesigner {

	private ShowcaseRunFilmDesigner() {
	}

	/** Turns to the screen's tab of that number: 1 the build, 2 the dyno, 3 the test run. */
	static void tab(int number) {
		if (Minecraft.getInstance().screen instanceof BenchtopDesignerScreen screen)
			screen.keyPressed(GLFW.GLFW_KEY_1 + number - 1, 0, 0);
		else
			CreateEngines.LOGGER.error("Film: the designer is not open");
	}

	/** Turns the wheel over the test run's throttle (row 0) or load (row 1); a notch is a twentieth of the slider. */
	static void slide(int row, int notches) {
		if (!(Minecraft.getInstance().screen instanceof BenchtopDesignerScreen screen)) {
			CreateEngines.LOGGER.error("Film: the designer is not open");
			return;
		}
		try {
			Object run = field(screen, "run");
			// Over the slider's track; its rows are eleven pixels high
			double x = (int) field(run, "x") + 60;
			double y = (int) field(run, "y") + 4 + row * 11;
			for (int i = 0; i < Math.abs(notches); i++)
				screen.mouseScrolled(x, y, 0, Math.signum(notches));
		} catch (ReflectiveOperationException e) {
			CreateEngines.LOGGER.error("Film: could not work the designer's sliders", e);
		}
	}

	private static Object field(Object of, String name) throws ReflectiveOperationException {
		Field field = of.getClass()
			.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(of);
	}
}
