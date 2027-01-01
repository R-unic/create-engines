package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.EngineNoteSound;
import com.createengines.content.effects.EngineAmbience;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The crank a packed engine is heard through (benchtop designer, docs/ROADMAP-3.0.md). The engine note is made for a
 * crankshaft; this one stands at the pack's own block without being in the world, and is told what the pack's engine reports, as
 * it is to sound at the pack's size: quicker to fire, out of shorter pipes (a two-stroke keeps its own), and quieter. Client
 * only.
 */
public final class PackVoiceCrank extends CrankshaftBlockEntity {

	private final float loudness;
	private boolean silenced;
	/** The catch, the stall, the squeal, the roar and the ticking of cooling metal, as quiet as the note. */
	private final EngineAmbience ambience;

	private PackVoiceCrank(BlockPos pos, BlockState state, float loudness) {
		super(CEBlockEntities.CRANKSHAFT.get(), pos, state);
		this.loudness = loudness;
		this.ambience = new EngineAmbience(this, loudness);
	}

	public float loudness() {
		return loudness;
	}

	/** Whether the engine caught a moment ago, so its exhaust is thick and dark. */
	@Override
	public boolean catching() {
		return ambience.catching();
	}

	/** An intake mouth of the pack open to the air, where the roar is heard from. */
	@Override
	public void offerIntake(Vec3 mouth) {
		ambience.offerIntake(mouth);
	}

	/** Where the pack's exhaust comes out, which its note is heard from. */
	void offerExhaust(Vec3 mouth) {
		EngineNoteSound.reportMouth(getBlockPos(), mouth);
	}

	/** A voice that has nothing more to say: its note winds up. */
	public void silence() {
		silenced = true;
	}

	@Override
	public boolean isRemoved() {
		return silenced;
	}

	/** Called each client tick by a pack: keeps its voice up to date and its note playing while its engine turns. */
	static @Nullable PackVoiceCrank speak(PackedEngineBlockEntity pack, @Nullable PackVoiceCrank voice) {
		EngineSummary summary = pack.summary();
		return summary == null ? voice : speak(pack.getLevel(), pack.getBlockPos(), summary, pack.size(), pack.turning(), voice);
	}

	/**
	 * The same for anything that sounds as a pack does: an engine of {@code size} heard at {@code at}, its shaft at
	 * {@code turning} rotations a minute. Returns the voice to pass in next tick.
	 */
	public static PackVoiceCrank speak(Level level, BlockPos at, EngineSummary summary, PackSize size, float turning,
		@Nullable PackVoiceCrank voice) {
		if (voice == null || voice.loudness != size.loudness()) {
			if (voice != null)
				voice.silence();
			voice = new PackVoiceCrank(at, CEBlocks.CRANKSHAFT.getDefaultState(), size.loudness());
			voice.setLevel(level);
		}
		voice.setSpeed(turning * size.pitch());
		EngineSummary heard = summary.heardAs(summary.rpm() * size.pitch(), summary.sound()
			.shrunk(size.divisor()));
		voice.updateSummary(heard);
		if (summary.state()
			.turning())
			EngineNoteSound.ensurePlaying(voice);
		voice.ambience.tick(heard);
		return voice;
	}
}
