package com.createengines.content.airflow;

import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The block entity of a manifold, a throttle or a sensor, which is where its {@link RunLock} is kept. A block state
 * turns by itself; this is turned by Create when a contraption or a schematic places the pipe turned, and by
 * {@code BlueprintTurner} for a blueprint. Anything else that turns blocks (a structure block, WorldEdit, a Sable
 * structure) turns only the state, which {@link #runLock()} puts right from the pipes joined to this one.
 */
public interface RunLockedBlockEntity extends TransformableBlockEntity {

	/** The lock and its place in the block entity's data, for the classes that carry it to share. */
	final class Cell {

		private static final String KEY = "RunLock";

		private RunLock lock = RunLock.NONE;

		/** A pipe with no lock writes nothing, so it saves what it always did. */
		public void write(CompoundTag tag) {
			if (lock != RunLock.NONE)
				write(tag, lock);
		}

		/** A block entity's data for a pipe locked so, or said to be unlocked by {@link RunLock#NONE}. */
		public static void write(CompoundTag tag, RunLock lock) {
			tag.putString(KEY, lock.getSerializedName());
		}

		public void read(CompoundTag tag) {
			lock = RunLock.byName(tag.getString(KEY));
		}
	}

	Cell lockCell();

	/**
	 * The pipe's lock. No other pipe can be joined on a side a lock shuts, so one that is means the pipe was turned a
	 * quarter and the lock left behind: it is turned to match, and kept so.
	 */
	default RunLock runLock() {
		Cell cell = lockCell();
		BlockEntity self = (BlockEntity) this;
		Level level = self.getLevel();
		if (level != null && cell.lock.shutsAnyPipe(level, self.getBlockPos(), self.getBlockState())) {
			RunLock turned = cell.lock.turned(Rotation.CLOCKWISE_90);
			if (turned != cell.lock && !turned.shutsAnyPipe(level, self.getBlockPos(), self.getBlockState())) {
				cell.lock = turned;
				self.setChanged();
			}
		}
		return cell.lock;
	}

	/** Locks or unlocks the pipe and tells clients. It leaves the connections to the caller. */
	default void setRunLock(RunLock lock) {
		if (lock == lockCell().lock)
			return;
		lockCell().lock = lock;
		BlockEntity self = (BlockEntity) this;
		self.setChanged();
		Level level = self.getLevel();
		if (level != null)
			level.sendBlockUpdated(self.getBlockPos(), self.getBlockState(), self.getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Only a turn about the upright axis turns a manifold's connections, so only that turns its lock. */
	@Override
	default void transform(BlockEntity entity, StructureTransform transform) {
		// The stored lock: the state has been turned already, so runLock() would turn it a second time
		if (transform.rotationAxis == Direction.Axis.Y)
			setRunLock(lockCell().lock.turned(transform.rotation));
	}
}
