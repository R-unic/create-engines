package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.display.EngineReadout;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.ApiBridge;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.Tuning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The parts and stores of an engine, full size or packed, asked for by any block of it: what a Display Link and a computer read
 * that the engine's own summary does not hold. Server only, like the engines themselves. Tables are maps of plain values, keyed
 * as a computer sees them.
 */
public final class EngineStats {

	private EngineStats() {
	}

	/** An engine's blocks, in the level they run in, with the corner their places are counted from. */
	private record Blocks(Level level, Iterable<BlockPos> blocks, BlockPos corner) {
	}

	/** The engine the block at {@code pos} is of or stands for: a pack's own design, or the world's blocks round a crankshaft. */
	private static @Nullable Blocks at(Level level, BlockPos pos) {
		PackedEngineBlockEntity pack = pack(level, pos);
		if (pack != null) {
			PackedDesign design = pack.design();
			return design == null || pack.engine() == null ? null
				: new Blocks(pack.engine()
					.level(), PackService.blocks(design), PackedEngine.CORNER);
		}
		CrankshaftBlockEntity crank = ApiBridge.engineAt(level, pos);
		EngineController controller = crank == null ? null : crank.controller();
		return controller == null ? null : new Blocks(level, controller.layout()
			.members(), crank.getBlockPos());
	}

	private static @Nullable PackedEngineBlockEntity pack(Level level, BlockPos pos) {
		return PackReadouts.holder(LoadedBlocks.blockEntity(level, pos));
	}

	/** What wants servicing, or null if the block is no part of an engine. A pack whose engine will not start still says. */
	public static @Nullable List<PackNeed> needs(Level level, BlockPos pos) {
		PackedEngineBlockEntity pack = pack(level, pos);
		if (pack != null)
			return pack.design() == null ? null : pack.needs();
		Blocks engine = at(level, pos);
		return engine == null ? null : PackNeed.of(engine.level(), engine.blocks(), engine.corner());
	}

	/** The wear mode's total for the whole engine, 0 new to 1 spent; 0 with the mode off, null for no engine that has reported. */
	public static @Nullable Float wear(Level level, BlockPos pos) {
		PackedEngineBlockEntity pack = pack(level, pos);
		CrankshaftBlockEntity crank = pack == null ? ApiBridge.engineAt(level, pos) : null;
		EngineSummary summary = pack != null ? pack.summary() : crank != null ? crank.summary() : null;
		return summary == null ? null : EngineReadout.wear(summary);
	}

	/** {@link #needs} as tables: the part, how worn, what puts it right and where it is. */
	public static @Nullable List<Map<String, Object>> service(Level level, BlockPos pos) {
		List<PackNeed> needs = needs(level, pos);
		if (needs == null)
			return null;
		List<Map<String, Object>> list = new ArrayList<>(needs.size());
		for (PackNeed need : needs) {
			Map<String, Object> one = table(need.cell());
			one.put("part", need.kind()
				.id());
			one.put("wear", need.wear());
			one.put("fix", need.kit() ? "service_kit" : "new_part");
			list.add(one);
		}
		return list;
	}

	/**
	 * Every part that wears, worn or not: {@code part}, {@code wear} from 0 to 1, {@code failed} and its place from the engine's
	 * corner (a pack) or crankshaft (a full engine). Wear reads 0 with the wear mode off.
	 */
	public static @Nullable List<Map<String, Object>> parts(Level level, BlockPos pos) {
		Blocks engine = at(level, pos);
		if (engine == null)
			return null;
		List<Map<String, Object>> list = new ArrayList<>();
		for (BlockPos block : engine.blocks()) {
			BlockPos cell = block.subtract(engine.corner());
			BlockEntity entity = engine.level()
				.getBlockEntity(block);
			if (entity instanceof CylinderBlockEntity body) {
				BlockState state = body.getBlockState();
				if (state.getValue(CylinderBlock.HAS_PISTON) || body.showsThrown())
					part(list, cell, "piston", body.pistonWear(), body.showsSeized() || body.showsThrown());
				if (state.getValue(CylinderBlock.HAS_ROD) || body.showsThrown())
					part(list, cell, "rod", body.rodWear(), body.showsThrown());
			} else if (entity instanceof CylinderHeadBlockEntity head) {
				part(list, cell, "head", 0, head.showsBroken() || head.showsWarped());
				part(list, cell, "gasket", head.gasketWear(), head.showsBlown());
				if (head.getBlockState()
					.getValue(CylinderHeadBlock.HAS_SPARK_PLUG))
					part(list, cell, "plug", head.plugWear(), false);
			} else if (entity instanceof RotorHousingBlockEntity housing) {
				part(list, cell, "seals", housing.apexWear(), housing.showsApexFailed());
				if (housing.getBlockState()
					.getValue(RotorHousingBlock.HAS_SPARK_PLUG))
					part(list, cell, "plug", housing.plugWear(), false);
			} else if (entity instanceof TurbochargerBlockEntity turbo)
				part(list, cell, "turbo", turbo.wear(), turbo.showsFailed() || turbo.showsSealLeak());
			else if (entity instanceof BatteryBlockEntity battery)
				part(list, cell, "battery", battery.wear(), false);
		}
		return list;
	}

	private static void part(List<Map<String, Object>> list, BlockPos cell, String name, double wear, boolean failed) {
		Map<String, Object> one = table(cell);
		one.put("part", name);
		one.put("wear", failed ? 1.0 : Tuning.wearMode ? wear : 0.0);
		one.put("failed", failed);
		list.add(one);
	}

	private static Map<String, Object> table(BlockPos cell) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("x", cell.getX());
		map.put("y", cell.getY());
		map.put("z", cell.getZ());
		return map;
	}

	/**
	 * What only a packed engine has to say for itself: its {@code size}, what its tanks hold ({@code fluids}), and its
	 * {@code battery} if it has one. Null for any other block.
	 */
	public static @Nullable Map<String, Object> packed(Level level, BlockPos pos) {
		PackedEngineBlockEntity pack = pack(level, pos);
		if (pack == null || pack.design() == null)
			return null;
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("size", pack.size()
			.name()
			.toLowerCase(java.util.Locale.ROOT));
		PackedEngine engine = pack.engine();
		if (engine == null)
			return map;
		List<Map<String, Object>> fluids = new ArrayList<>();
		IFluidHandler handler = engine.fluids();
		for (int tank = 0; tank < handler.getTanks(); tank++) {
			FluidStack held = handler.getFluidInTank(tank);
			if (held.isEmpty())
				continue;
			Map<String, Object> one = new LinkedHashMap<>();
			one.put("fluid", BuiltInRegistries.FLUID.getKey(held.getFluid())
				.toString());
			one.put("amount", held.getAmount());
			one.put("capacity", handler.getTankCapacity(tank));
			fluids.add(one);
		}
		map.put("fluids", fluids);
		List<BatteryBlockEntity> batteries = engine.inside(BatteryBlockEntity.class);
		if (!batteries.isEmpty()) {
			float charge = 0, capacity = 0;
			for (BatteryBlockEntity battery : batteries) {
				charge += battery.charge();
				capacity += battery.capacity();
			}
			map.put("battery", Map.of("charge", charge, "capacity", capacity));
		}
		List<SumpBlockEntity> sumps = engine.inside(SumpBlockEntity.class);
		if (!sumps.isEmpty()) {
			int oil = 0, used = 0, coolant = 0, pilot = 0;
			for (SumpBlockEntity sump : sumps) {
				oil += sump.tank()
					.getFluidAmount();
				used += sump.usedTank()
					.getFluidAmount();
				coolant += sump.coolantTank()
					.getFluidAmount();
				pilot += sump.pilotTank()
					.getFluidAmount();
			}
			map.put("sumps", Map.of("oil", oil, "used", used, "coolant", coolant, "pilot", pilot));
		}
		return map;
	}
}
