package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEPackBlocks;

import io.netty.buffer.Unpooled;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a client is sent of a large design. Minecraft reads a block entity's tag that comes with its chunk, and a tag on an item,
 * under a quota of 2 MiB of memory: over it the player is disconnected, and again on every join. A designer can hold far more
 * blocks than that takes, so what goes to a client has to stay under it however full the design is.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SentDesignGameTests {

	private static final BlockPos AT = new BlockPos(2, 2, 2);

	private static BlockState part() {
		return CEBlocks.CYLINDER_HEAD.getDefaultState();
	}

	/** Every cell of a designer's grid filled. */
	private static PackedDesign full(GameTestHelper helper) {
		SchematicLevel level = new SchematicLevel(PackedEngine.CORNER, helper.getLevel());
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos cell : BlockPos.betweenClosed(0, 0, 0, DesignerGrid.WIDTH - 1, DesignerGrid.HEIGHT - 1, DesignerGrid.DEPTH - 1)) {
			BlockPos at = DesignerGrid.at(cell);
			level.setBlock(at, part(), 3);
			blocks.add(at);
		}
		return PackedDesign.kept(level, blocks);
	}

	/** Reads {@code tag} back as a client reads a block entity's tag out of a chunk. */
	private static void arrives(GameTestHelper helper, CompoundTag tag, String what) {
		FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
		buffer.writeNbt(tag);
		try {
			buffer.readNbt();
		} catch (RuntimeException e) {
			helper.fail(what + " is more than a client will read with its chunk: " + e.getMessage());
		} finally {
			buffer.release();
		}
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aFullDesignerStillArrivesWithItsChunk(GameTestHelper helper) {
		helper.setBlock(AT, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
		BenchtopDesignerBlockEntity designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(AT);
		for (BlockPos cell : BlockPos.betweenClosed(0, 0, 0, DesignerGrid.WIDTH - 1, DesignerGrid.HEIGHT - 1, DesignerGrid.DEPTH - 1))
			designer.build()
				.level()
				.setBlock(DesignerGrid.at(cell), part(), 3);
		designer.changed();
		arrives(helper, designer.getUpdateTag(helper.getLevel()
			.registryAccess()), "A full designer");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aVeryLargePackStillArrivesWithItsChunk(GameTestHelper helper) {
		helper.setBlock(AT, CEPackBlocks.PACKED_ENGINE.getDefaultState());
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(AT);
		pack.pack(full(helper), PackSize.NINTH);
		arrives(helper, pack.getUpdateTag(helper.getLevel()
			.registryAccess()), "A very large pack");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aVeryLargePackItemStillArrives(GameTestHelper helper) {
		PackedDesign design = full(helper);
		ItemStack stack = BenchtopDesigner.packedItem(design, PackSize.NINTH,
			PackedEngine.casing(helper.getLevel(), design, PackSize.NINTH));
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel()
			.registryAccess());
		ItemStack.STREAM_CODEC.encode(buffer, stack);
		ItemStack read = null;
		try {
			read = ItemStack.STREAM_CODEC.decode(buffer);
		} catch (RuntimeException e) {
			helper.fail("A very large pack item is more than a client will read: " + e.getMessage());
		} finally {
			buffer.release();
		}
		helper.assertTrue(read.get(CEComponents.PACKED_DESIGN.get())
			.equals(stack.get(CEComponents.PACKED_DESIGN.get())), "the design arrives as it left");
		helper.succeed();
	}
}
