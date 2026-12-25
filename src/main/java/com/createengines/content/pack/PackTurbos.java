package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.engine.TurboStatus;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The turbos, superchargers and Nitrous Vaporisers of a packed engine's design. In the world each turns and is heard by ticking,
 * which nothing in a design level does, so the server reads them here ({@link PackBoost}) and the client turns the wheels it draws
 * by what it is sent.
 */
final class PackTurbos {

	private final SchematicLevel level;
	private final List<TurbochargerBlockEntity> turbos = new ArrayList<>();
	private final List<SuperchargerBlockEntity> blowers = new ArrayList<>();
	private final List<NitrousVaporiserBlockEntity> vaporisers = new ArrayList<>();

	private PackTurbos(SchematicLevel level) {
		this.level = level;
		for (BlockEntity entity : level.getBlockEntities())
			if (entity instanceof TurbochargerBlockEntity turbo)
				turbos.add(turbo);
			else if (entity instanceof SuperchargerBlockEntity blower)
				blowers.add(blower);
			else if (entity instanceof NitrousVaporiserBlockEntity vaporiser)
				vaporisers.add(vaporiser);
	}

	/** The turbos of {@code level}: {@code last}, when that is what it holds. */
	static PackTurbos of(@Nullable PackTurbos last, SchematicLevel level) {
		return last != null && last.level == level ? last : new PackTurbos(level);
	}

	/** On the server: how they stand now. */
	PackBoost read() {
		if (turbos.isEmpty() && blowers.isEmpty() && vaporisers.isEmpty())
			return PackBoost.NONE;
		TurbochargerBlockEntity fastest = null;
		TurboStatus status = null;
		for (TurbochargerBlockEntity turbo : turbos)
			if (turbo.status() != null && (status == null || turbo.status()
				.spool() > status.spool())) {
				fastest = turbo;
				status = turbo.status();
			}
		int flags = 0;
		if (fastest == null || status.offThrottle())
			flags |= PackBoost.LIFTED;
		if (fastest != null) {
			if (status.wastegate() > TurbochargerBlockEntity.OPEN_WASTEGATE)
				flags |= PackBoost.OPEN;
			if (fastest.dumping())
				flags |= PackBoost.DUMPING;
			if (status.antiLag())
				flags |= PackBoost.ANTI_LAG;
			if (fastest.showsSealLeak())
				flags |= PackBoost.LEAKING;
		}
		for (NitrousVaporiserBlockEntity vaporiser : vaporisers) {
			if (vaporiser.ready())
				flags |= PackBoost.SPRAYING;
			if (vaporiser.drawnOn())
				flags |= PackBoost.FEEDING;
		}
		float shaft = 0;
		float blown = 0;
		for (SuperchargerBlockEntity blower : blowers)
			if (blower.onEngine() && blower.shaftRpm() > shaft) {
				shaft = (float) blower.shaftRpm();
				blown = blower.boost();
			}
		return new PackBoost(status == null ? 0 : status.spool(), status == null ? 0 : status.boost(), flags, shaft, blown);
	}

	/** One client tick of every wheel. */
	void turn(float spool) {
		for (TurbochargerBlockEntity turbo : turbos)
			turbo.turnWheel(spool);
	}
}
