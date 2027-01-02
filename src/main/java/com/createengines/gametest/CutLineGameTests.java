package com.createengines.gametest;

import java.util.function.ToIntFunction;

import com.createengines.CreateEngines;
import com.createengines.content.CutLine;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The cut line of a long problem in the designer's list. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CutLineGameTests {

	/**
	 * Modern UI builds every text it is asked about, a width included, in one shared buffer: a width asked for while a line
	 * is being read for drawing crashed the game. The widths here refuse to be asked then.
	 */
	@GameTest(template = "empty")
	public static void aCutLineMeasuresNothingWhileItIsRead(GameTestHelper helper) {
		boolean[] read = {false};
		boolean[] measuredInside = {false};
		ToIntFunction<FormattedCharSequence> width = letter -> {
			measuredInside[0] |= read[0];
			return 6;
		};
		FormattedCharSequence cut = CutLine.to(FormattedCharSequence.forward("Piston rings", Style.EMPTY), width, 33);

		StringBuilder drawn = new StringBuilder();
		read[0] = true;
		cut.accept((index, style, letter) -> {
			drawn.appendCodePoint(letter);
			return true;
		});
		read[0] = false;

		helper.assertTrue(drawn.toString()
			.equals("Pisto"), "33 pixels hold five letters of 6, drew '" + drawn + "'");
		helper.assertFalse(measuredInside[0], "a width was asked for while the line was being read");
		helper.succeed();
	}
}
