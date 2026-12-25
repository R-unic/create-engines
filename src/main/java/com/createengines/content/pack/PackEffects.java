package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.CEClientConfig;
import com.createengines.content.airflow.PortKind;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.effects.EngineEffects;
import com.createengines.content.effects.ExhaustFire;
import com.createengines.content.effects.ExhaustJet;
import com.createengines.content.effects.ExhaustLook;
import com.createengines.content.effects.GasParticleOptions;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.sim.Muffling;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A packed engine's smoke and flame, out of the openings of its miniature, smaller. The client has no cylinders to ask, only
 * what the pack's engine reports, so it shows a warm engine's exhaust at that load and speed; a pack that breaks puffs black
 * from its openings once. Client only, one kept by each pack.
 */
final class PackEffects {

	/** How far in front of an opening's middle its gas appears, in the design's blocks. */
	private static final double MOUTH = 0.55;
	/** The speed a full-size engine's exhaust look counts as flat out. */
	private static final float TOP_RPM = 256;
	/** Most firings shown in one tick, however many cylinders the pack has. */
	private static final int MOST_A_TICK = 2;
	/** How far away a pack's smoke is worth making. */
	private static final double SEEN_WITHIN = 48;

	/** An opening of the miniature, in the world: its mouth and the way it faces. */
	private record Mouth(Vec3 at, Vec3 normal) {
	}

	private final PackView view;
	private final List<Mouth> exhausts;
	private final List<Mouth> intakes;
	private double owed;
	private @Nullable EngineState last;

	private PackEffects(PackedEngineBlockEntity pack, PackView view, PackCasing casing) {
		this.view = view;
		this.exhausts = mouths(pack, view, casing, PortKind.EXHAUST);
		this.intakes = mouths(pack, view, casing, PortKind.INTAKE);
	}

	/** Called each client tick by a pack: makes what its engine gives off, and tells its voice where it breathes in. */
	static @Nullable PackEffects show(PackedEngineBlockEntity pack, @Nullable PackVoiceCrank voice, @Nullable PackEffects effects) {
		EngineSummary summary = pack.summary();
		PackView view = pack.view();
		PackCasing casing = pack.casing();
		if (summary == null || view == null || casing == null)
			return effects;
		if (effects == null || effects.view != view)
			effects = new PackEffects(pack, view, casing);
		if (voice != null && !effects.intakes.isEmpty())
			voice.offerIntake(effects.intakes.get(0)
				.at());
		effects.tick(pack, summary, voice != null && voice.catching());
		return effects;
	}

	private void tick(PackedEngineBlockEntity pack, EngineSummary engine, boolean catching) {
		EngineState state = engine.state();
		boolean broke = state == EngineState.BROKEN && last != null && last != EngineState.BROKEN;
		last = state;
		Level level = pack.getLevel();
		BlockPos at = pack.getBlockPos();
		if (level == null || !CEClientConfig.particles()
			|| level.getNearestPlayer(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, SEEN_WITHIN, EngineEffects.SPECTATORS_TOO) == null)
			return;
		double scale = 1.0 / pack.size()
			.divisor();
		if (broke)
			for (Mouth mouth : exhausts)
				for (int i = 0; i < 8; i++)
					level.addParticle(ParticleTypes.LARGE_SMOKE, mouth.at().x, mouth.at().y, mouth.at().z, mouth.normal().x * 0.02, 0.02,
						mouth.normal().z * 0.02);
		boolean burning = state == EngineState.RUNNING || state == EngineState.OVERLOADED;
		if (!burning || exhausts.isEmpty())
			return;
		owed = Math.min(MOST_A_TICK, owed + engine.cylinders() * Math.abs(engine.rpm()) / 120 / 20);
		for (; owed >= 1; owed--)
			fire(level, engine, catching, scale, pack.turning());
	}

	/** One firing out of one of the openings. */
	private void fire(Level level, EngineSummary engine, boolean catching, double scale, float turning) {
		RandomSource random = level.random;
		Mouth mouth = exhausts.get(random.nextInt(exhausts.size()));
		float load = engine.availableTorque() > 0 ? Mth.clamp(engine.loadTorque() / engine.availableTorque(), 0, 1.3f) : 0;
		ExhaustLook look = ExhaustLook.of(new ExhaustLook.Engine(CycleResult.FIRED, false, false, 1, load,
			Math.abs(engine.rpm()) / TOP_RPM, engine.temperature(), engine.thinning(), engine.firing() > 0, catching));
		if (look.puffs() == 0)
			return;
		float small = (float) (0.25 + scale);
		GasParticleOptions gas = new GasParticleOptions(look.red(), look.green(), look.blue(), look.scale() * small, look.alpha(),
			look.lift(), look.lifetime())
				.blown(ExhaustJet.decay(ExhaustJet.firingsPerSecond(engine.cylinders(), engine.rpm(), exhausts.size())));
		int puffs = Math.min(2, look.puffs());
		for (int i = 0; i < puffs; i++) {
			double speed = look.speed() * small * (1.1 - 0.4 * i / puffs + random.nextDouble() * 0.15);
			Vec3 velocity = mouth.normal()
				.scale(speed)
				.add(jitter(random, 0.35 * speed));
			Vec3 at = mouth.at()
				.add(jitter(random, 0.2 * scale));
			level.addParticle(gas, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
		}
		float roll = random.nextFloat();
		if (roll < look.pop())
			EngineEffects.afterfire(level, BlockPos.containing(mouth.at()), mouth.at(), mouth.normal(),
				ExhaustLook.BACKFIRE_LOUDNESS * (float) scale * Muffling.volume(engine.muffling()), 1 + 0.4f * (float) (1 - scale), () -> {
				});
		else if (roll < look.pop() + look.flame())
			ExhaustFire.flames(level, mouth.at(), mouth.normal(), 1, 0.13 * small);
	}

	private static List<Mouth> mouths(PackedEngineBlockEntity pack, PackView view, PackCasing casing, PortKind kind) {
		List<Mouth> mouths = new ArrayList<>();
		BlockPos corner = casing.corner(pack.getBlockPos());
		double scale = 1.0 / pack.size()
			.divisor();
		SchematicLevel drawn = view.level();
		for (PackedDesign.Entry entry : view.seen()
			.entries()) {
			BlockState state = entry.state();
			if (!(state.getBlock() instanceof PortOpeningBlock opening) || opening.kind() != kind
				|| !PortOpeningBlock.isOpen(drawn, entry.offset(), state))
				continue;
			Direction facing = state.getValue(PortOpeningBlock.FACING);
			Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
			Vec3 middle = Vec3.atCenterOf(entry.offset())
				.add(normal.scale(MOUTH))
				.scale(scale);
			mouths.add(new Mouth(Vec3.atLowerCornerOf(corner)
				.add(middle), normal));
		}
		return mouths;
	}

	private static Vec3 jitter(RandomSource random, double size) {
		return new Vec3((random.nextDouble() - 0.5) * size, (random.nextDouble() - 0.5) * size,
			(random.nextDouble() - 0.5) * size);
	}
}
