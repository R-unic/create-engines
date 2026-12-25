package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackRules;
import com.createengines.engine.sim.PlateFigures;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * What the designer says of what stands on it (benchtop designer, docs/ROADMAP-3.0.md, stage 2): the verdict of the real scanner
 * ({@link PackRules}), the blocks at fault, and, for a design that would pack, how big its casing is and what it makes at the
 * designer's size. Worked out on the server and sent to the screen.
 *
 * @param empty     nothing stands on the designer
 * @param reason    why it would not pack, or {@link PackRules.Reason#NONE}
 * @param offenders the cells of the blocks at fault
 * @param cylinders cylinders (or rotor chambers) of the engine found, 0 with none
 * @param faults    what is wrong with any of them, as {@code CylinderFault} bits: a cylinder with no head, no injector and so on
 * @param faulty    the cells of the cylinders at fault
 * @param cells     cells the packed engine would stand in, 0 when it would not pack; -1 when it is too big to pack
 * @param fuelled   whether a head or rotor housing holds fuel: with none there is nothing to rate
 * @param measured  the engine has been run and its curve taken
 * @param figures   peak torque and power at the designer's size; null until measured, and for an engine that makes none
 */
public record DesignerReport(boolean empty, PackRules.Reason reason, List<BlockPos> offenders, int cylinders, int faults,
	List<BlockPos> faulty, int cells, boolean fuelled, boolean measured, @Nullable PlateFigures figures) {

	/** Most offending blocks the report names. */
	public static final int MAX_OFFENDERS = 64;

	public static final DesignerReport EMPTY = new DesignerReport(true, PackRules.Reason.NONE, List.of(), 0, 0, List.of(), 0, false,
		false, null);

	/** Whether the designer would pack this. */
	public boolean packs() {
		return !empty && reason == PackRules.Reason.NONE && cells > 0;
	}

	public DesignerReport withFigures(@Nullable PlateFigures taken) {
		return new DesignerReport(empty, reason, offenders, cylinders, faults, faulty, cells, fuelled, true, taken);
	}

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("empty", empty);
		tag.putString("reason", reason.name());
		tag.putLongArray("offenders", longs(offenders));
		tag.putInt("cylinders", cylinders);
		tag.putInt("faults", faults);
		tag.putLongArray("faulty", longs(faulty));
		tag.putInt("cells", cells);
		tag.putBoolean("fuelled", fuelled);
		tag.putBoolean("measured", measured);
		if (figures != null) {
			tag.putFloat("torque", figures.peakTorque());
			tag.putInt("torque_rpm", figures.torqueRpm());
			tag.putFloat("power", figures.peakPower());
			tag.putInt("power_rpm", figures.powerRpm());
		}
		return tag;
	}

	private static long[] longs(List<BlockPos> cells) {
		return cells.stream()
			.mapToLong(BlockPos::asLong)
			.toArray();
	}

	private static List<BlockPos> cells(long[] packed) {
		List<BlockPos> cells = new ArrayList<>();
		for (long cell : packed)
			if (cells.size() < MAX_OFFENDERS)
				cells.add(BlockPos.of(cell));
		return cells;
	}

	/** Reads what {@link #save} wrote; a reason this build does not know reads as no engine. */
	public static DesignerReport load(CompoundTag tag) {
		if (!tag.contains("reason"))
			return EMPTY;
		PackRules.Reason reason = PackRules.Reason.NO_ENGINE;
		for (PackRules.Reason each : PackRules.Reason.values())
			if (each.name()
				.equals(tag.getString("reason")))
				reason = each;
		PlateFigures figures = tag.contains("torque")
			? new PlateFigures(tag.getFloat("torque"), tag.getInt("torque_rpm"), tag.getFloat("power"), tag.getInt("power_rpm"))
			: null;
		return new DesignerReport(tag.getBoolean("empty"), reason, cells(tag.getLongArray("offenders")), tag.getInt("cylinders"),
			tag.getInt("faults"), cells(tag.getLongArray("faulty")), tag.getInt("cells"), tag.getBoolean("fuelled"),
			tag.getBoolean("measured"), figures);
	}
}
