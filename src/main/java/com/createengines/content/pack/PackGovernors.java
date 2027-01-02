package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.SentReading;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.governor.VariableGovernorBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The governors of a packed engine's design. In the world each moves its spindle or lever by ticking on the client with what
 * it was sent, which neither happens to one in a miniature, so the server reads them here, the pack's updates carry that, and
 * the client hands it to the governors it draws and steps them.
 */
final class PackGovernors {

	private static final String GOVERNORS = "Governors";

	private final SchematicLevel level;
	private final List<GovernorBlockEntity> governors;
	/** The speed, the speed held and the signal each had when clients were last told. */
	private final List<SentReading> told = new ArrayList<>();
	/** The signal each lever was last seen at. */
	private final int[] levers;

	private PackGovernors(SchematicLevel level) {
		this.level = level;
		this.governors = in(level);
		for (int i = 0; i < governors.size(); i++)
			told.add(new SentReading(2, 2, 1));
		this.levers = new int[governors.size()];
	}

	private static List<GovernorBlockEntity> in(SchematicLevel level) {
		List<GovernorBlockEntity> found = new ArrayList<>();
		for (BlockEntity entity : level.getBlockEntities())
			if (entity instanceof GovernorBlockEntity governor)
				found.add(governor);
		return found;
	}

	/** The governors of {@code level}: {@code last}, when that is what it holds. */
	static PackGovernors of(@Nullable PackGovernors last, SchematicLevel level) {
		return last != null && last.level == level ? last : new PackGovernors(level);
	}

	/** On the server: whether any has moved enough since clients were told to be worth telling them. */
	boolean look() {
		boolean moved = false;
		for (int i = 0; i < governors.size(); i++) {
			GovernorBlockEntity governor = governors.get(i);
			float speed = governor.readSpeed();
			float held = governor.readHeld();
			int command = governor.command();
			SentReading sent = told.get(i);
			if (!sent.outOfDate(speed, held, command))
				continue;
			sent.sent(speed, held, command);
			moved = true;
		}
		return moved;
	}

	/** On the server, each tick: whether a hand throttle's signal has changed, which its lever shows at once. */
	boolean signalled() {
		boolean moved = false;
		for (int i = 0; i < governors.size(); i++) {
			if (!(governors.get(i) instanceof VariableGovernorBlockEntity governor))
				continue;
			int command = governor.command();
			moved |= command != levers[i];
			levers[i] = command;
		}
		return moved;
	}

	/** Puts every governor in an update: there are one or two, and a look sent afresh has to be told again. */
	void write(CompoundTag tag) {
		if (governors.isEmpty())
			return;
		ListTag list = new ListTag();
		for (GovernorBlockEntity governor : governors) {
			BlockPos at = governor.getBlockPos()
				.subtract(PackedEngine.CORNER);
			CompoundTag one = new CompoundTag();
			one.putIntArray("pos", new int[] {at.getX(), at.getY(), at.getZ()});
			one.putFloat("Speed", governor.readSpeed());
			one.putFloat("Held", governor.readHeld());
			one.putInt("Command", governor.command());
			list.add(one);
		}
		tag.put(GOVERNORS, list);
	}

	/** On the client: hands the governors drawn in {@code view}'s miniature what an update says of them. */
	static void read(CompoundTag tag, PackView view) {
		ListTag list = tag.getList(GOVERNORS, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag one = list.getCompound(i);
			int[] at = one.getIntArray("pos");
			if (at.length == 3 && view.level()
				.getBlockEntity(new BlockPos(at[0], at[1], at[2])) instanceof GovernorBlockEntity drawn)
				drawn.show(one.getFloat("Speed"), one.getFloat("Held"), one.getInt("Command"));
		}
	}

	/** One client tick of every drawn governor; with the pack standing still, their spindles run down. */
	static void animate(SchematicLevel miniature, boolean turning) {
		for (BlockEntity entity : miniature.getBlockEntities())
			if (entity instanceof GovernorBlockEntity governor)
				governor.animate(turning);
	}
}
