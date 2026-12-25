package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The Bits 'n' Bobs row's own ignore list covers the one class Struts asks a dedicated server for, and nothing wider. */
class BitsNBobsLogAllowlistTest {

	private static final String LIST = "log-allowlist-bits-n-bobs.txt";

	private static String asked(String type) {
		return "[25Dec2026 12:36:42.369] [main/ERROR] [net.neoforged.fml.common.asm.RuntimeDistCleaner/DISTXFORM]: "
			+ "Attempted to load class " + type + " for invalid dist DEDICATED_SERVER";
	}

	private static final String STRUTS = asked("com/mojang/blaze3d/systems/RenderSystem");

	private static List<LogScanner.Finding> scan(String list, String line) throws IOException {
		return new LogScanner().configure(Files.readString(Path.of("src/smoke", list), StandardCharsets.UTF_8))
			.scan(List.of(line));
	}

	@Test
	void theStrutsErrorIsIgnored() throws IOException {
		assertTrue(scan(LIST, STRUTS).isEmpty());
	}

	@Test
	void anyOtherClientClassStillFails() throws IOException {
		for (String type : new String[] {"net/minecraft/client/Minecraft", "com/mojang/blaze3d/vertex/PoseStack",
			"com/mojang/blaze3d/systems/RenderSystem$AutoStorageIndexBuffer"})
			assertFalse(scan(LIST, asked(type)).isEmpty(), type);
	}

	@Test
	void theSharedListDoesNotIgnoreIt() throws IOException {
		assertFalse(scan("log-allowlist.txt", STRUTS).isEmpty());
	}

	@Test
	void theRowAndItsScoreUseTheList() throws IOException {
		for (Path rows : new Path[] {Path.of("gradle/compat-rows.gradle"), Path.of("src/smoke/compat-rows.json")})
			assertTrue(Files.readString(rows, StandardCharsets.UTF_8)
				.contains("src/smoke/" + LIST), rows.toString());
	}
}
