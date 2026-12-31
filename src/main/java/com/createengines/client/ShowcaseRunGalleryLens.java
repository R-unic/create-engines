package com.createengines.client;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;

import net.minecraft.client.Minecraft;

/**
 * What the shader pack is told for each of the gallery's views, over tools/gallery_shaders.txt: to focus on the engine and blur what
 * lies well behind it, and to lead the sun across whichever half of the sky the camera has at its back, since a machine seen from its
 * shaded side is a dark one. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryLens {

	/** The distances and strengths the pack offers. */
	private static final int[] FOCUS = {2, 3, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24};
	private static final int[] BLUR = {64, 96, 128, 192, 256, 384};

	private static List<String> told = List.of();

	private ShowcaseRunGalleryLens() {
	}

	static void set(ShowcaseRunGallerySites.View view) {
		List<String> options = List.of("WB_DOF_FOCUS=" + nearest(FOCUS, view.distance()), "WB_DOF_I=" + nearest(BLUR, view.distance() * 20) + ".0",
			"SUN_ANGLE=" + (Math.cos(Math.toRadians(view.yaw())) > 0 ? 40 : -40));
		if (options.equals(told))
			return;
		told = options;
		Path packs = Minecraft.getInstance().gameDirectory.toPath()
			.resolve("shaderpacks");
		try (DirectoryStream<Path> files = Files.newDirectoryStream(packs, "*.zip.txt")) {
			for (Path file : files) {
				List<String> lines = new ArrayList<>(Files.readAllLines(file));
				for (String option : options) {
					lines.removeIf(line -> line.startsWith(option.substring(0, option.indexOf('=') + 1)));
					lines.add(option);
				}
				Files.write(file, lines);
			}
			// Iris is only in the shader run, so it is not there to compile against
			Class.forName("net.irisshaders.iris.Iris")
				.getMethod("reload")
				.invoke(null);
		} catch (IOException | ReflectiveOperationException e) {
			CreateEngines.LOGGER.error("Gallery: the shader pack was not told {}", options, e);
		}
	}

	private static int nearest(int[] offered, double wanted) {
		int best = offered[0];
		for (int value : offered)
			if (Math.abs(value - wanted) < Math.abs(best - wanted))
				best = value;
		return best;
	}
}
