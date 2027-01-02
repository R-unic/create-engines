package com.createengines.content;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** A line of wrapped text cut to a width, to leave room for what follows it. */
public final class CutLine {

	private record Letter(int index, Style style, int codepoint) {
	}

	private CutLine() {
	}

	/**
	 * As much of {@code line} as {@code wide} pixels hold, by the widths {@code width} gives, in the order it is drawn in.
	 * It is measured here, before anything reads the result: Modern UI builds every text it is asked about, a width
	 * included, in one shared buffer, so a line that measured while it was being drawn crashed the game.
	 */
	public static FormattedCharSequence to(FormattedCharSequence line, ToIntFunction<FormattedCharSequence> width, int wide) {
		List<Letter> letters = new ArrayList<>();
		line.accept((index, style, codepoint) -> letters.add(new Letter(index, style, codepoint)));

		int fit = 0;
		for (int taken = 0; fit < letters.size(); fit++) {
			Letter letter = letters.get(fit);
			taken += width.applyAsInt(FormattedCharSequence.codepoint(letter.codepoint(), letter.style()));
			if (taken > wide)
				break;
		}

		List<Letter> kept = List.copyOf(letters.subList(0, fit));
		return sink -> {
			for (Letter letter : kept)
				if (!sink.accept(letter.index(), letter.style(), letter.codepoint()))
					return false;
			return true;
		};
	}
}
