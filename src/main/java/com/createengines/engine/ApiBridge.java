package com.createengines.engine;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import com.createengines.api.EngineSourceProvider;
import com.createengines.api.EngineStatus;
import com.createengines.api.EngineView;
import com.createengines.api.FiringStep;
import com.createengines.content.EnginePoses;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.flywheel.DataFlywheelBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.pack.PackReadouts;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEDataMaps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;

/**
 * Where the public API ({@code com.createengines.api}) meets the mod. Every class of the API calls only this one, so the
 * frozen surface names no internal class and the engine's insides can be split or renamed without touching an API file.
 * What each method promises an addon is written on the API method that calls it.
 */
public final class ApiBridge {

	private ApiBridge() {
	}

	public static Optional<EngineView> viewAt(Level level, BlockPos pos) {
		// A packed engine answers for itself from any cell of its casing
		PackedEngineBlockEntity pack = PackReadouts.holder(LoadedBlocks.blockEntity(level, pos));
		CrankshaftBlockEntity crank = pack == null ? engineAt(level, pos) : null;
		EngineSummary summary = pack != null ? pack.summary() : crank != null ? crank.summary() : null;
		if (summary == null)
			return Optional.empty();
		return Optional.of(new EngineView(EngineStatus.valueOf(summary.state()
			.name()), summary.rpm(), summary.availableTorque(), summary.loadTorque(), summary.cylinders(), summary.firing(),
			summary.temperature(), summary.condition(), summary.boost(), lower(summary.health()), lower(summary.cause())));
	}

	public static List<FiringStep> firingOrder(Level level, BlockPos pos) {
		if (level.isClientSide())
			return List.of();
		PackedEngineBlockEntity pack = PackReadouts.holder(LoadedBlocks.blockEntity(level, pos));
		CrankshaftBlockEntity crank = pack == null ? engineAt(level, pos)
			: pack.engine() == null ? null : pack.engine()
				.crank();
		if (crank == null || crank.summary() == null || crank.controller() == null)
			return List.of();
		return FiringReadout.of(crank.controller(), crank.summary()
			.state()
			.turning());
	}

	public static float crankAngle(Level level, BlockPos pos, float renderTime) {
		if (!(level.getBlockEntity(pos) instanceof CrankshaftBlockEntity crank))
			return Float.NaN;
		float angle = EnginePoses.crankAngle(crank, renderTime);
		return angle < 0 ? angle + 360 : angle;
	}

	public static int crankDirection(Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof CrankshaftBlockEntity crank))
			return 0;
		return (int) Math.signum(crank.getTheoreticalSpeed());
	}

	public static void register(EngineSourceProvider provider) {
		EngineProviders.add(provider);
	}

	public static void unregister(EngineSourceProvider provider) {
		EngineProviders.remove(provider);
	}

	public static void rebuild(Level level, BlockPos pos) {
		if (level.isClientSide())
			return;
		CrankshaftBlockEntity crank = engineAt(level, pos);
		if (crank != null)
			crank.rebuildEngine();
	}

	public static boolean timeCamLobe(Level level, BlockPos lobe, Direction bore, Direction.Axis crankAxis) {
		if (level.isClientSide() || !(level.getBlockEntity(lobe) instanceof CamshaftBlockEntity cam))
			return false;
		double topDeadCentre = CrankGeometry.topDeadCentreAngle(crankAxis, 0, bore);
		double angle = ((topDeadCentre / 2) % 180 + 180) % 180;
		cam.lobeAngle.setValue((int) Math.round(angle / CamshaftBlockEntity.LOBE_ANGLE_STEP));
		return true;
	}

	public static Block cylinder(BlockBehaviour.Properties properties) {
		return new CylinderBlock(properties);
	}

	public static Block cylinderHead(BlockBehaviour.Properties properties) {
		return new CylinderHeadBlock(properties);
	}

	public static Block flywheel(BlockBehaviour.Properties properties) {
		return new DataFlywheelBlock(properties);
	}

	public static void registerPart(IEventBus modBus, Supplier<? extends Block> block) {
		PartRegistrar.register(modBus, block);
	}

	public static Optional<ResourceLocation> partEffect(Block block) {
		String effect = CEDataMaps.partEffect(block);
		return effect == null ? Optional.empty() : Optional.of(ResourceLocation.parse(effect));
	}

	/** The crankshaft that runs the engine the block at {@code pos} belongs to, or null if there is none. */
	public static CrankshaftBlockEntity engineAt(Level level, BlockPos pos) {
		Set<BlockPos> seeds = EngineScanner.crankSeeds(level, pos);
		if (seeds.isEmpty())
			return null;
		EngineLayout layout = EngineScanner.scan(level, seeds.iterator()
			.next());
		return layout != null && level.getBlockEntity(layout.primary()) instanceof CrankshaftBlockEntity crank ? crank : null;
	}

	private static String lower(Enum<?> value) {
		return value.name()
			.toLowerCase(Locale.ROOT);
	}
}
