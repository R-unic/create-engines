package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.CEClientConfig;
import com.createengines.content.EffectRate;
import com.createengines.content.EngineNoteSound;
import com.createengines.content.airflow.PortKind;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.effects.EngineEffects;
import com.createengines.content.effects.ExhaustFire;
import com.createengines.content.effects.ExhaustJet;
import com.createengines.content.effects.ExhaustLook;
import com.createengines.content.effects.GasParticleOptions;
import com.createengines.content.effects.GroundDust;
import com.createengines.content.effects.GroundWash;
import com.createengines.content.effects.Pitches;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.sim.Muffling;
import com.createengines.registry.CESounds;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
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
	/** Where the engine is heard from, see {@link PackCasing#heardFrom}. */
	private final Vec3 heard;
	/** One bang, and one of anti-lag's pops, at a time: see {@link EffectRate}. */
	private final EffectRate bangs = new EffectRate(EffectRate.BANG_INTERVAL);
	private final EffectRate pops = new EffectRate(EffectRate.BANG_INTERVAL * 2);
	private double owed;
	private @Nullable EngineState last;

	private PackEffects(PackedEngineBlockEntity pack, PackView view, PackCasing casing) {
		this.view = view;
		this.exhausts = mouths(pack, view, casing, PortKind.EXHAUST);
		this.intakes = mouths(pack, view, casing, PortKind.INTAKE);
		this.heard = casing.heardFrom(pack.getBlockPos(), exhausts.stream()
			.map(Mouth::at)
			.toList());
	}

	/** Called each client tick by a pack: makes what its engine gives off, and tells its voice where it breathes. */
	static @Nullable PackEffects show(PackedEngineBlockEntity pack, @Nullable PackVoiceCrank voice, @Nullable PackEffects effects) {
		EngineSummary summary = pack.summary();
		PackView view = pack.view();
		PackCasing casing = pack.casing();
		if (summary == null || view == null || casing == null)
			return effects;
		if (effects == null || effects.view != view)
			effects = new PackEffects(pack, view, casing);
		if (voice != null)
			voice.offerExhaust(effects.heard);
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
		if (level == null
			|| level.getNearestPlayer(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, SEEN_WITHIN, EngineEffects.SPECTATORS_TOO) == null)
			return;
		double scale = 1.0 / pack.size()
			.divisor();
		boolean shown = CEClientConfig.particles();
		if (broke && shown)
			for (Mouth mouth : exhausts)
				for (int i = 0; i < 8; i++)
					level.addParticle(ParticleTypes.LARGE_SMOKE, mouth.at().x, mouth.at().y, mouth.at().z, mouth.normal().x * 0.02, 0.02,
						mouth.normal().z * 0.02);
		boolean burning = state == EngineState.RUNNING || state == EngineState.OVERLOADED;
		if (pack.boost()
			.has(PackBoost.ANTI_LAG) && !exhausts.isEmpty() && pops.allow(level)) {
			Mouth mouth = exhausts.get(level.random.nextInt(exhausts.size()));
			pop(pack, engine, mouth, ExhaustLook.ANTI_LAG_LOUDNESS, 1.25f);
		}
		if (!burning)
			return;
		owed = Math.min(MOST_A_TICK, owed + engine.firingsPerCycle() * Math.abs(engine.rpm()) / 120 / 20);
		for (; owed >= 1; owed--) {
			bang(level, pack, engine);
			if (!exhausts.isEmpty())
				fire(level, pack, engine, catching, scale, shown);
		}
	}

	/** A firing's bang, for a pack not heard through a note: its cylinders are not in the world to make their own. */
	private void bang(Level level, PackedEngineBlockEntity pack, EngineSummary engine) {
		float volume = CEClientConfig.bangVolume() * Muffling.volume(engine.muffling()) * pack.size()
			.loudness();
		if (volume > 0 && !EngineNoteSound.heard(pack.getBlockPos()) && bangs.allow(level))
			level.playLocalSound(heard.x, heard.y, heard.z, CESounds.CYLINDER_FIRE.get(), SoundSource.BLOCKS, volume, Pitches.near(pack.size()
				.pitch(), level.random.nextFloat()), false);
	}

	/** Fuel going off in the pipe, as loud as the pack is. A note that plays it is that quiet already. */
	private static void pop(PackedEngineBlockEntity pack, EngineSummary engine, Mouth mouth, float loudness, float pitch) {
		BlockPos at = pack.getBlockPos();
		float quiet = EngineNoteSound.isPlayingFor(at) ? 1 : pack.size()
			.loudness();
		EngineEffects.afterfire(pack.getLevel(), at, mouth.at(), mouth.normal(), loudness * quiet * Muffling.volume(engine.muffling()),
			pitch * pack.size()
				.pitch(), () -> {
				});
	}

	/** One firing out of one of the openings. */
	private void fire(Level level, PackedEngineBlockEntity pack, EngineSummary engine, boolean catching, double scale, boolean shown) {
		RandomSource random = level.random;
		Mouth mouth = exhausts.get(random.nextInt(exhausts.size()));
		float load = engine.availableTorque() > 0 ? Mth.clamp(engine.loadTorque() / engine.availableTorque(), 0, 1.3f) : 0;
		// A smaller engine blows that much less hard
		GroundDust.blow(level, mouth.at(), mouth.normal(),
			(float) Math.sqrt(scale) * GroundWash.strength(Math.abs(engine.rpm()) / TOP_RPM, load, engine.boost()));
		ExhaustLook look = ExhaustLook.of(new ExhaustLook.Engine(CycleResult.FIRED, false, false, 1, load,
			Math.abs(engine.rpm()) / TOP_RPM, engine.temperature(), engine.thinning(), engine.firing() > 0, catching));
		if (engine.sound()
			.strokes()
			.crankcase() > 0)
			look = look.oily();
		look = look.inColdAir(EngineEffects.chill(level, mouth.at()));
		if (look.puffs() == 0)
			return;
		float roll = random.nextFloat();
		if (roll < look.pop())
			pop(pack, engine, mouth, ExhaustLook.BACKFIRE_LOUDNESS, 1);
		if (!shown)
			return;
		float small = (float) (0.25 + scale);
		// Smaller puffs are gone sooner and rise less, or a ninth-size engine smokes as far as a full-size one
		GasParticleOptions gas = new GasParticleOptions(look.red(), look.green(), look.blue(), look.scale() * small, look.alpha(),
			look.lift() * small, Math.max(6, Math.round(look.lifetime() * (0.4f + 0.6f * small))))
				.blown(ExhaustJet.decay(ExhaustJet.firingsPerSecond(engine.firingsPerCycle(), engine.rpm(), exhausts.size())));
		// Blown out as far as the pack is small, or a ninth-size engine's smoke starts beside it
		double thrown = look.speed() * scale;
		int puffs = Math.min(2, look.puffs());
		for (int i = 0; i < puffs; i++) {
			double speed = thrown * (1.1 - 0.4 * i / puffs + random.nextDouble() * 0.15);
			Vec3 velocity = mouth.normal()
				.scale(speed)
				.add(jitter(random, 0.35 * speed));
			Vec3 at = mouth.at()
				.add(jitter(random, 0.2 * scale));
			level.addParticle(gas, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
		}
		if (roll >= look.pop() && roll < look.pop() + look.flame())
			ExhaustFire.flames(level, mouth.at(), mouth.normal(), 1, 0.13 * small);
	}

	private static List<Mouth> mouths(PackedEngineBlockEntity pack, PackView view, PackCasing casing, PortKind kind) {
		List<Mouth> mouths = new ArrayList<>();
		Vec3 origin = casing.origin(pack.getBlockPos(), pack.size());
		double scale = 1.0 / pack.size()
			.divisor();
		SchematicLevel drawn = view.level();
		for (PackedDesign.Entry entry : view.seen()
			.entries()) {
			BlockState state = entry.state();
			if (!(state.getBlock() instanceof PortOpeningBlock opening) || opening.kind() != kind)
				continue;
			// An outlet has its mouth, an intake each side of its filter that the design leaves open
			for (Direction side : PortOpeningBlock.openSides(drawn, entry.offset(), state)) {
				Vec3 normal = Vec3.atLowerCornerOf(side.getNormal());
				Vec3 middle = Vec3.atCenterOf(entry.offset())
					.add(normal.scale(MOUTH))
					.scale(scale);
				mouths.add(new Mouth(origin.add(middle), normal));
			}
		}
		return mouths;
	}

	private static Vec3 jitter(RandomSource random, double size) {
		return new Vec3((random.nextDouble() - 0.5) * size, (random.nextDouble() - 0.5) * size,
			(random.nextDouble() - 0.5) * size);
	}
}
