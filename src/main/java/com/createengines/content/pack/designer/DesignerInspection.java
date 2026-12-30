package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.sim.CycleResult;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * One short run of an accepted build, to learn what only a running engine knows: which cam times which cylinder and which crank
 * each block belongs to, without which the view cannot draw it in time, and why a cylinder does not fire. The build itself is
 * never ticked; the run is of a copy, thrown away at once.
 */
final class DesignerInspection {

	/** Ticks of the run: long enough for the engine to tell its parts what they do twice over. */
	private static final int TICKS = 21;

	/** What a part is told by its engine, and so what the view needs of the run. Everything else it keeps as built. */
	private static final List<String> LEARNT = List.of("Status", "Chamber0", "Chamber1", "Chamber2", "Primary", "Sense", "Ratio",
		"Locked", "TwoStroke", "Rack", "Actuated", "Timing");

	/**
	 * @param seen     the build as the view should see it, as {@link DesignerBuild#seen} tags it
	 * @param findings the cylinders that did not fire, and why
	 */
	record Result(CompoundTag seen, List<DesignerFinding> findings) {
	}

	private DesignerInspection() {
	}

	/** Null when there is no engine to run, or the copy could not be run. */
	static @Nullable Result of(Level world, BlockPos at, DesignerBuild build, PackSize size) {
		BlockPos corner = build.corner();
		if (corner == null)
			return null;
		PackedEngine copy = PackedEngine.start(world, at, PackedDesign.capture(build.level(), build.blocks()), size);
		if (copy == null)
			return null;
		try {
			chargeWhatItWould(copy);
			releaseGovernors(copy);
			for (int tick = 0; tick < TICKS; tick++)
				copy.tick();
			return new Result(learnt(build, copy, corner), findings(copy, corner));
		} finally {
			copy.close();
		}
	}

	/**
	 * A battery set down flat on an engine with an alternator fills as the starter turns it over, which takes longer than this
	 * run does: the copy's batteries start full, so a sound spark engine is not said to have no spark. With no alternator a flat
	 * one stays flat, and that is found.
	 */
	static void chargeWhatItWould(PackedEngine copy) {
		List<BlockEntity> entities = blockEntities(copy);
		if (entities.stream()
			.noneMatch(entity -> entity instanceof AlternatorBlockEntity))
			return;
		for (BlockEntity entity : entities)
			if (entity instanceof BatteryBlockEntity battery)
				battery.charge(Float.MAX_VALUE);
	}

	/** The copy is turning as a starter would have it, past most governed speeds: a rack shut for that is no lack of fuel. */
	private static void releaseGovernors(PackedEngine copy) {
		for (BlockEntity entity : blockEntities(copy))
			if (entity instanceof GovernorBlockEntity governor)
				governor.release();
	}

	/** The build's own tag, with what each part learnt on the run written over it. */
	private static CompoundTag learnt(DesignerBuild build, PackedEngine copy, BlockPos corner) {
		CompoundTag seen = build.seen();
		if (!seen.contains(DesignerBuild.DESIGN))
			return seen;
		PackedDesign own = PackedDesign.loadKept(seen.getCompound(DesignerBuild.DESIGN), copy.level()
			.registryAccess());
		Map<BlockPos, CompoundTag> ran = new HashMap<>();
		for (PackedDesign.Entry entry : copy.seen()
			.entries())
			if (entry.data() != null)
				ran.put(entry.offset(), entry.data());
		List<PackedDesign.Entry> entries = new ArrayList<>();
		for (PackedDesign.Entry entry : own.entries()) {
			CompoundTag told = ran.get(entry.offset());
			CompoundTag data = entry.data();
			if (told != null && data != null) {
				data = data.copy();
				for (String key : LEARNT)
					if (told.contains(key))
						data.put(key, moved(key, told.get(key)
							.copy(), corner));
			}
			entries.add(new PackedDesign.Entry(entry.offset(), entry.state(), data));
		}
		seen.put(DesignerBuild.DESIGN, own.with(entries)
			.save());
		return seen;
	}

	/**
	 * A part names its crank and cam by where they stand in the copy, which has the build's lowest corner at its own corner; the
	 * view has it in {@code corner} of the grid, so each name is moved over by that much.
	 */
	private static Tag moved(String key, Tag told, BlockPos corner) {
		if (key.equals("Primary") && told instanceof IntArrayTag place && place.getAsIntArray().length == 3) {
			int[] at = place.getAsIntArray();
			return NbtUtils.writeBlockPos(new BlockPos(at[0], at[1], at[2]).offset(corner));
		}
		if (told instanceof CompoundTag status) {
			for (String name : List.of("Primary", "Lobe"))
				if (status.contains(name))
					status.put(name, moved("Primary", status.get(name), corner));
		}
		return told;
	}

	private static List<DesignerFinding> findings(PackedEngine copy, BlockPos corner) {
		List<DesignerFinding> found = new ArrayList<>();
		BlockPos from = PackedEngine.CORNER;
		for (BlockEntity entity : blockEntities(copy)) {
			List<CylinderStatus> statuses = new ArrayList<>();
			if (entity instanceof CylinderBlockEntity cylinder && cylinder.status() != null)
				statuses.add(cylinder.status());
			else if (entity instanceof RotorHousingBlockEntity housing)
				for (int chamber = 0; chamber < RotorHousingBlock.CHAMBERS; chamber++)
					if (housing.chamber(chamber) != null)
						statuses.add(housing.chamber(chamber));
			BlockPos cell = entity.getBlockPos()
				.subtract(from)
				.offset(corner);
			// A rotor's chambers share their ports and feed, and one that has not come round to them yet says it lacks them:
			// with any chamber firing the housing is sound
			if (entity instanceof RotorHousingBlockEntity && statuses.stream()
				.anyMatch(status -> status.result() == CycleResult.FIRED))
				continue;
			for (CylinderStatus status : statuses) {
				// A cylinder with a fault is listed by the fault, and a shut rack is not a fault at all
				if (status.faults() != 0 || status.fuelCut())
					continue;
				Diagnosis.Cause cause = Diagnosis.ofCylinder(0, status.result());
				DesignerFinding finding = new DesignerFinding(cell, cause);
				if (cause != Diagnosis.Cause.NONE && !found.contains(finding) && found.size() < DesignerReport.MAX_OFFENDERS)
					found.add(finding);
			}
		}
		return found;
	}

	private static List<BlockEntity> blockEntities(PackedEngine copy) {
		List<BlockEntity> entities = new ArrayList<>();
		copy.level()
			.getBlockEntities()
			.forEach(entities::add);
		return entities;
	}
}
