package com.createengines.content.effects;

import com.createengines.compat.sable.SableCompat;
import com.createengines.config.CEClientConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What an exhaust throws up from whatever it blows on: sand, gravel, dirt, snow and leaves fly, water ripples and spits.
 * Everything is found and drawn where the outlet is in the world, which on a moving structure is not where its blocks are
 * kept. Client only.
 */
public final class GroundDust {

	/** How far apart the points along the blast are looked at. */
	private static final double STEP = 0.4;

	private GroundDust() {
	}

	/**
	 * One firing's blast out of the mouth at {@code mouth}, the way {@code normal} points.
	 *
	 * @param strength see {@link GroundWash#strength}
	 */
	public static void blow(Level level, Vec3 mouth, Vec3 normal, float strength) {
		if (strength <= 0 || !CEClientConfig.particles() || !CEClientConfig.exhaustDust())
			return;
		RandomSource random = level.random;
		if (random.nextFloat() >= 0.25f + 0.6f * strength)
			return;
		Vec3 from = SableCompat.worldPosition(level, mouth);
		Vec3 way = SableCompat.worldPosition(level, mouth.add(normal))
			.subtract(from)
			.normalize();
		float reach = GroundWash.reach(strength);
		BlockPos last = null;
		for (double distance = 0; distance <= reach; distance += STEP) {
			Vec3 point = from.add(way.scale(distance));
			BlockPos pos = BlockPos.containing(point);
			if (pos.equals(last))
				continue;
			last = pos;
			if (!level.isLoaded(pos))
				return;
			BlockState state = level.getBlockState(pos);
			if (state.isAir())
				continue;
			float left = GroundWash.at(strength, (float) distance);
			Vec3 back = point.subtract(way.scale(0.25));
			if (state.getFluidState()
				.is(FluidTags.WATER) && state.getCollisionShape(level, pos)
					.isEmpty()) {
				splash(level, back, way, left);
				return;
			}
			if (loose(state)) {
				kick(level, pos, state, back, way, left);
				return;
			}
			// A plant or a torch does not stop the blast; a wall does
			if (!state.getCollisionShape(level, pos)
				.isEmpty())
				return;
		}
	}

	private static boolean loose(BlockState state) {
		return state.is(BlockTags.SAND) || state.is(BlockTags.DIRT) || state.is(BlockTags.SNOW) || state.is(BlockTags.LEAVES)
			|| state.is(Blocks.GRAVEL) || state.is(Blocks.SUSPICIOUS_GRAVEL) || state.is(Blocks.SOUL_SAND)
			|| state.is(Blocks.SOUL_SOIL) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND)
			|| state.getBlock() instanceof ConcretePowderBlock;
	}

	private static void kick(Level level, BlockPos pos, BlockState state, Vec3 at, Vec3 way, float strength) {
		RandomSource random = level.random;
		boolean snow = state.is(BlockTags.SNOW);
		boolean leaves = state.is(BlockTags.LEAVES);
		int count = 1 + Math.round(2 * strength);
		for (int i = 0; i < count; i++) {
			Vec3 out = along(random, way).scale(0.04 + 0.1 * strength * random.nextDouble());
			Vec3 from = at.add((random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3,
				(random.nextDouble() - 0.5) * 0.3);
			// Flecks of the block itself
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), from.x, from.y, from.z, out.x, out.y + 0.05,
				out.z);
			if (snow)
				level.addParticle(ParticleTypes.SNOWFLAKE, from.x, from.y, from.z, out.x, out.y + 0.03, out.z);
		}
		// Leaves fly but raise no dust
		if (leaves)
			return;
		int colour = snow ? 0xF4F6FA : state.is(BlockTags.DIRT) ? 0x8A7256 : state.getMapColor(level, pos).col;
		Vec3 out = along(random, way).scale(0.03 + 0.05 * strength);
		level.addParticle(new GasParticleOptions((colour >> 16 & 0xFF) / 255f, (colour >> 8 & 0xFF) / 255f, (colour & 0xFF) / 255f,
			0.5f + 0.7f * strength, 0.25f + 0.3f * strength, 0.02f, 18 + Math.round(20 * strength)), at.x, at.y, at.z, out.x,
			out.y + 0.01, out.z);
	}

	private static void splash(Level level, Vec3 at, Vec3 way, float strength) {
		RandomSource random = level.random;
		int count = 2 + Math.round(5 * strength);
		for (int i = 0; i < count; i++) {
			Vec3 out = along(random, way).scale(0.05 + 0.15 * strength * random.nextDouble());
			level.addParticle(ParticleTypes.SPLASH, at.x + out.x * 3, at.y + 0.1, at.z + out.z * 3, out.x, 0.05, out.z);
		}
		Vec3 ripple = along(random, way).scale(0.04 + 0.08 * strength);
		level.addParticle(ParticleTypes.FISHING, at.x, at.y + 0.05, at.z, ripple.x, 0.01, ripple.z);
	}

	/** A way along the surface the blast has hit, a little of it bounced back. */
	private static Vec3 along(RandomSource random, Vec3 way) {
		Vec3 any = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);
		Vec3 flat = any.subtract(way.scale(any.dot(way)));
		if (flat.lengthSqr() < 1e-4)
			flat = way.cross(new Vec3(0, 1, 0));
		return flat.normalize()
			.subtract(way.scale(0.25));
	}
}
