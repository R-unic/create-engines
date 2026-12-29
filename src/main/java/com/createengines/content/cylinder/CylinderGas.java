package com.createengines.content.cylinder;

import org.joml.Vector3f;

import com.createengines.config.CEClientConfig;
import com.createengines.content.EnginePoses;
import com.createengines.content.effects.ExhaustLook;
import com.createengines.content.effects.GlowParticleOptions;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.topology.CylinderFault;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The gas moving in one cylinder's bore, one look per stroke: cool air drawn in, charge heating as it is squeezed, flame
 * and embers pushing the piston down, then spent gas swept out. What is burnt follows the last cycle's result, and a
 * blocked valve shows nothing moving through it. A two-stroke's air comes in through the ports low in its barrel, and the
 * crankcase engine's spent gas leaves through them too. Client only.
 */
final class CylinderGas {

	/** The piston's crown above its wrist pin, in blocks (the 6/16 top of the piston model). */
	static final float PISTON_CROWN = 6 / 16f;
	/** The head's face, in blocks from the cylinder's centre along the bore. */
	static final double ROOF = 0.5;
	/** How far from the bore's axis gas is drawn, which keeps it between the frame posts. */
	private static final double LATERAL = 0.3;
	/** Half the width of the piston (10 of 16 pixels), which the gas volume fills out to. */
	static final double CHAMBER_RADIUS = 5.2 / 16f;
	/** Where the ports stand along the bore, from the cylinder's centre: the middle of the sawn band. */
	private static final double PORTS = -3 / 16d;

	/** The smoke of a charge that burned oil with its fuel, as a crankcase two-stroke's does. */
	private static final int OILY_SMOKE = 0x66728C;

	private CylinderGas() {
	}

	static void tick(CylinderBlockEntity cylinder, CylinderStatus current, double cycle, float renderTime) {
		Level level = cylinder.getLevel();
		if (level == null || !CEClientConfig.chamberGas())
			return;
		if (level.getNearestPlayer(cylinder.getBlockPos()
			.getX() + 0.5, cylinder.getBlockPos()
			.getY() + 0.5, cylinder.getBlockPos()
			.getZ() + 0.5, 24, com.createengines.content.effects.EngineEffects.SPECTATORS_TOO) == null)
			return;
		EnginePoses.CylinderPose pose = EnginePoses.cylinder(cylinder, renderTime);
		if (!pose.showPiston())
			return;
		Direction bore = cylinder.getBlockState()
			.getValue(CylinderBlock.FACING);
		int axis = bore.getAxis()
			.ordinal();
		int sign = bore.getAxisDirection()
			.getStep();
		float wrist = pose.piston()
			.transformPosition(0.5f, 0, 0.5f, new Vector3f())
			.get(axis);
		double crown = (wrist - 0.5) * sign + PISTON_CROWN;
		if (ROOF - crown < 0.08)
			return;

		boolean ported = cylinder.getBlockState()
			.getBlock() instanceof CylinderBlock block && block.ported();
		// With no cam there is no exhaust valve: the spent gas goes out through the barrel, and burned oil with it
		boolean crankcase = ported && current.lobe() == null;
		RandomSource random = level.random;
		Vec3 along = Vec3.atLowerCornerOf(bore.getNormal());
		CycleResult result = current.result();
		boolean fired = result == CycleResult.FIRED;
		int faults = current.faults();

		double depth = ROOF - crown;
		// The old dust motes stay on top of the volume as fine detail: a speck of the stroke's colour now and then
		if (random.nextInt(2) == 0) {
			float mix = cycle < 180 ? 0 : cycle < 360 ? (float) (cycle - 180) / 180 : 1;
			boolean hot = fired && cycle >= 360 && cycle < 540;
			float red = hot ? 1f : Mth.lerp(mix, 0.78f, 1f);
			float green = hot ? 0.45f : Mth.lerp(mix, 0.9f, 0.5f);
			float blue = hot ? 0.1f : Mth.lerp(mix, 1f, 0.15f);
			if (cycle >= 540 || (cycle >= 360 && !fired))
				red = green = blue = current.rich() ? 0.1f : 0.45f;
			dust(level, point(cylinder, bore, crown + random.nextDouble() * depth), jitter(random, 0.012), red, green, blue,
				0.4f);
		}
		if (cycle < 180) {
			if (CylinderFault.intakeShut(faults))
				return;
			for (int i = 0; i < 3; i++) {
				// Cool air pours in past the valve at the roof, swirling as it falls after the piston; a two-stroke's
				// comes in through the ports and climbs
				Vec3 at = ported ? port(cylinder, bore, random) : point(cylinder, bore, ROOF - random.nextDouble() * 0.1);
				Vec3 v = ported ? along.scale(0.05 + 0.04 * random.nextDouble()).add(inward(cylinder, at, along, 0.03))
					: along.scale(-(0.05 + 0.04 * random.nextDouble())).add(swirl(cylinder, at, along, 0.03));
				level.addParticle(GlowParticleOptions.mist(0xD8F0FF, 0x6FA8E8, 0.085f, 0.5f, 0.7f, 8), at.x, at.y, at.z, v.x, v.y, v.z);
			}
		} else if (cycle < 360) {
			// The charge is squeezed and heats: pale blue haze turning to a hot orange glow as the crown rises
			float squeeze = (float) (cycle - 180) / 180;
			int count = 1 + (int) (squeeze * 3);
			int cold = blend(0x9CCBFF, 0xFFA040, squeeze);
			int warm = blend(0x5C8CD0, 0xC0300C, squeeze);
			for (int i = 0; i < count && !CEClientConfig.photosensitive(); i++) {
				Vec3 at = point(cylinder, bore, crown + random.nextDouble() * depth);
				Vec3 v = swirl(cylinder, at, along, 0.02 + 0.03 * squeeze);
				level.addParticle(GlowParticleOptions.fire(cold, warm, 0.07f + 0.05f * squeeze, 0.18f + 0.4f * squeeze, 1.1f, 7),
					at.x, at.y, at.z, v.x, v.y, v.z);
			}
		} else if (cycle < 540) {
			if (CEClientConfig.photosensitive() && fired) {
				// Nothing glows in photosensitive mode: the burn and the cooling gas are left out
			} else if (fired && cycle < 450) {
				// The burn: a churning white-yellow to red fireball filling the space the piston is leaving
				float burn = (float) (cycle - 360) / 90;
				for (int i = 0; i < 4; i++) {
					Vec3 at = point(cylinder, bore, crown + random.nextDouble() * depth);
					Vec3 v = along.scale(-0.012).add(swirl(cylinder, at, along, 0.035));
					level.addParticle(GlowParticleOptions.fire(blend(0xFFF2C0, 0xFFB040, burn), blend(0xFF6A18, 0x7A1404, burn),
						0.13f, 0.7f - 0.3f * burn, 1.25f, 7), at.x, at.y, at.z, v.x, v.y, v.z);
				}
			} else if (fired) {
				// Spent gas glowing as it cools
				Vec3 at = point(cylinder, bore, crown + random.nextDouble() * depth);
				Vec3 v = swirl(cylinder, at, along, 0.015);
				level.addParticle(GlowParticleOptions.fire(0xFF7424, 0x3A1006, 0.1f, 0.4f, 1.0f, 9), at.x, at.y, at.z, v.x, v.y, v.z);
			} else if (ExhaustLook.unlit(result)) {
				Vec3 at = point(cylinder, bore, crown + random.nextDouble() * depth);
				Vec3 v = swirl(cylinder, at, along, 0.01);
				level.addParticle(GlowParticleOptions.mist(0x9A9A9A, 0x555555, 0.09f, 0.35f, 1.1f, 9), at.x, at.y, at.z, v.x, v.y, v.z);
			}
		} else {
			if (CylinderFault.exhaustShut(faults))
				return;
			if (!fired && !ExhaustLook.unlit(result))
				return;
			// Smoke swept up out of the bore ahead of the rising piston and out through the valve
			int smoke = current.rich() ? 0x1C1C1C : fired ? crankcase ? OILY_SMOKE : 0x6A6A6A : 0x9C9C9C;
			for (int i = 0; i < 3; i++) {
				Vec3 at = crankcase ? port(cylinder, bore, random) : point(cylinder, bore, crown + random.nextDouble() * 0.15);
				Vec3 v = crankcase ? inward(cylinder, at, along, -(0.03 + 0.02 * random.nextDouble()))
					: along.scale(0.05 + 0.03 * random.nextDouble()).add(swirl(cylinder, at, along, 0.025));
				level.addParticle(GlowParticleOptions.mist(smoke, blend(smoke, 0x202020, 0.5f), 0.09f, 0.45f, 1.3f, 8),
					at.x, at.y, at.z, v.x, v.y, v.z);
			}
			if (fired && random.nextInt(3) == 0 && !CEClientConfig.photosensitive()) {
				Vec3 at = point(cylinder, bore, crown + random.nextDouble() * 0.15);
				level.addParticle(GlowParticleOptions.fire(0xFF8A30, 0x501408, 0.05f, 0.5f, 0.8f, 7), at.x, at.y, at.z,
					along.x * 0.05, along.y * 0.05, along.z * 0.05);
			}
		}
	}

	/** A random spot inside the bore {@code distance} from the block's centre along it, towards the head if positive. */
	static Vec3 point(CylinderBlockEntity cylinder, Direction bore, double distance) {
		RandomSource random = cylinder.getLevel().random;
		int axis = bore.getAxis()
			.ordinal();
		double[] offset = new double[3];
		for (int i = 0; i < 3; i++)
			offset[i] = 0.5 + (random.nextDouble() - 0.5) * 2 * LATERAL;
		offset[axis] = 0.5 + distance * bore.getAxisDirection()
			.getStep();
		return new Vec3(cylinder.getBlockPos()
			.getX() + offset[0], cylinder.getBlockPos()
			.getY() + offset[1], cylinder.getBlockPos()
			.getZ() + offset[2]);
	}

	/** A spot just inside one of the four ported faces, at the height of the ports. */
	private static Vec3 port(CylinderBlockEntity cylinder, Direction bore, RandomSource random) {
		int axis = bore.getAxis()
			.ordinal();
		int face = (axis + 1 + random.nextInt(2)) % 3;
		double[] offset = new double[3];
		offset[axis] = 0.5 + (PORTS + (random.nextDouble() - 0.5) * 0.12) * bore.getAxisDirection()
			.getStep();
		offset[face] = random.nextBoolean() ? 0.5 + LATERAL : 0.5 - LATERAL;
		int across = 3 - axis - face;
		offset[across] = 0.5 + (random.nextDouble() - 0.5) * 2 * LATERAL;
		return new Vec3(cylinder.getBlockPos()
			.getX() + offset[0], cylinder.getBlockPos()
			.getY() + offset[1], cylinder.getBlockPos()
			.getZ() + offset[2]);
	}

	/** Straight towards the bore's axis from {@code at}, {@code speed} a tick; outwards when negative. */
	private static Vec3 inward(CylinderBlockEntity cylinder, Vec3 at, Vec3 along, double speed) {
		Vec3 radial = radial(cylinder, at, along);
		return radial.lengthSqr() < 1e-6 ? Vec3.ZERO : radial.normalize()
			.scale(-speed);
	}

	/** Gas circling the bore: the tangent about its axis at {@code at}, {@code speed} per 0.25 blocks out from the axis. */
	static Vec3 swirl(CylinderBlockEntity cylinder, Vec3 at, Vec3 along, double speed) {
		return along.cross(radial(cylinder, at, along))
			.scale(speed * 4);
	}

	/** From the bore's axis out to {@code at}. */
	private static Vec3 radial(CylinderBlockEntity cylinder, Vec3 at, Vec3 along) {
		Vec3 radial = at.subtract(Vec3.atCenterOf(cylinder.getBlockPos()));
		return radial.subtract(along.scale(radial.dot(along)));
	}

	/** The colour {@code mix} of the way from one 0xRRGGBB to another. */
	private static int blend(int from, int to, float mix) {
		int out = 0;
		for (int shift = 16; shift >= 0; shift -= 8)
			out |= Math.round(Mth.lerp(mix, from >> shift & 255, to >> shift & 255)) << shift;
		return out;
	}

	private static Vec3 jitter(RandomSource random, double size) {
		return new Vec3((random.nextDouble() - 0.5) * size, (random.nextDouble() - 0.5) * size,
			(random.nextDouble() - 0.5) * size);
	}

	private static void dust(Level level, Vec3 at, Vec3 velocity, float red, float green, float blue, float size) {
		level.addParticle(new DustParticleOptions(new Vector3f(red, green, blue), size), at.x, at.y, at.z, velocity.x,
			velocity.y, velocity.z);
	}
}
