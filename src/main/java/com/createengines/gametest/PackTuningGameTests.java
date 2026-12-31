package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.registry.CEDataMaps;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A packed engine's weight and the server's {@code [packed]} settings on a pack that runs. Each batch changes settings every pack
 * reads, so each is alone in its own. The packs are ticked by hand, so a test is over in one tick and always puts them back.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackTuningGameTests {

	private static final int TICKS = 400;

	private static PackedEngine start(GameTestHelper helper, PackedDesign design, PackSize size) {
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), design, size);
		helper.assertTrue(pack != null, "The design should start at " + size);
		return pack;
	}

	private static float capacity(GameTestHelper helper, PackedDesign design, PackSize size) {
		PackedEngine pack = start(helper, design, size);
		for (int i = 0; i < TICKS; i++)
			pack.tick();
		float capacity = pack.capacity();
		pack.close();
		return capacity;
	}

	@GameTest(template = "empty", batch = "pack-tuning-weight")
	public static void aPacksCrankIsAsLightAsItsSizeSays(GameTestHelper helper) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		double[] full = new double[1];
		for (PackSize size : PackSize.values()) {
			PackedEngine pack = start(helper, design, size);
			// The first report comes some ticks in
			for (int i = 0; i < 40; i++)
				pack.tick();
			// Cylinders, crank blocks and flywheel alike: each size's inertia over its weight is the same full engine's
			double whole = pack.summary()
				.inertia() / CEDataMaps.packFigures(size)
					.weight();
			pack.close();
			if (full[0] == 0)
				full[0] = whole;
			helper.assertTrue(whole > 0 && Math.abs(whole - full[0]) < 0.001 * full[0],
				size + " should have its share of one engine's weight: " + whole + " against " + full[0]);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-tuning-output", timeoutTicks = 600)
	public static void theOutputSettingsChangeWhatAPackOffers(GameTestHelper helper) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		float third = capacity(helper, design, PackSize.THIRD);
		float fifth = capacity(helper, design, PackSize.FIFTH);
		double output = CEConfig.PACKED_OUTPUT.get();
		double ofThirds = CEConfig.THIRD_OUTPUT.get();
		try {
			set(CEConfig.PACKED_OUTPUT, 1.5);
			float stronger = capacity(helper, design, PackSize.FIFTH);
			helper.assertTrue(stronger > 1.3f * fifth, "At 1.5 a fifth should offer about half as much again: " + stronger + " against " + fifth);
			set(CEConfig.PACKED_OUTPUT, output);
			set(CEConfig.THIRD_OUTPUT, 0.5);
			float weaker = capacity(helper, design, PackSize.THIRD);
			helper.assertTrue(weaker < 0.7f * third, "Thirds alone turned down should offer about half: " + weaker + " against " + third);
			float same = capacity(helper, design, PackSize.FIFTH);
			helper.assertTrue(Math.abs(same - fifth) < 0.02f * fifth, "and a fifth what it did: " + same + " against " + fifth);
		} finally {
			set(CEConfig.PACKED_OUTPUT, output);
			set(CEConfig.THIRD_OUTPUT, ofThirds);
		}
		helper.succeed();
	}

	/** The packed block starts a stale pack again from what it has run, so a changed setting is felt with nothing reloaded. */
	@GameTest(template = "empty", batch = "pack-tuning-live")
	public static void aRunningPackIsToldOfAChangedSetting(GameTestHelper helper) {
		PackedEngine pack = start(helper, PackedEngineGameTests.design(helper), PackSize.THIRD);
		double spinUp = CEConfig.PACKED_SPIN_UP.get();
		try {
			for (int i = 0; i < 40; i++)
				pack.tick();
			helper.assertTrue(!pack.stale(), "With nothing changed a pack carries on");
			set(CEConfig.PACKED_SPIN_UP, 2.0);
			for (int i = 0; i < 40; i++)
				pack.tick();
			helper.assertTrue(pack.stale(), "A changed setting has the pack started again");
		} finally {
			set(CEConfig.PACKED_SPIN_UP, spinUp);
			pack.close();
		}
		helper.succeed();
	}

	private static void set(net.neoforged.neoforge.common.ModConfigSpec.DoubleValue setting, double value) {
		GameTestConfig.save(setting, value);
		CEConfig.applyTuning();
	}
}
