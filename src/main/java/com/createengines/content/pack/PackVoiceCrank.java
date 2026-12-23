package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.EngineNoteSound;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The crank a packed engine is heard through (benchtop designer, docs/ROADMAP-3.0.md). The engine note is made for a
 * crankshaft; this one stands at the pack's own block without being in the world, and is told what the pack's engine reports, as
 * it is to sound at the pack's size: quicker to fire, out of shorter pipes, and quieter. Client only.
 */
public final class PackVoiceCrank extends CrankshaftBlockEntity {

	private final float loudness;
	private boolean silenced;

	private PackVoiceCrank(BlockPos pos, BlockState state, float loudness) {
		super(CEBlockEntities.CRANKSHAFT.get(), pos, state);
		this.loudness = loudness;
	}

	public float loudness() {
		return loudness;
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
		if (summary == null)
			return voice;
		PackSize size = pack.size();
		if (voice == null || voice.loudness != size.loudness()) {
			if (voice != null)
				voice.silence();
			voice = new PackVoiceCrank(pack.getBlockPos(), CEBlocks.CRANKSHAFT.getDefaultState(), size.loudness());
			voice.setLevel(pack.getLevel());
		}
		voice.setSpeed(pack.turning() * size.pitch());
		voice.updateSummary(summary.heardAs(summary.rpm() * size.pitch(), summary.sound()
			.shrunk(size.divisor())));
		if (summary.state()
			.turning())
			EngineNoteSound.ensurePlaying(voice);
		return voice;
	}
}
