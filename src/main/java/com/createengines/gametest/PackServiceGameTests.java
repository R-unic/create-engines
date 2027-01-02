package com.createengines.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.api.EngineApi;
import com.createengines.content.WearService;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.EngineStats;
import com.createengines.content.pack.PackAim;
import com.createengines.content.pack.PackNeed;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDisplaySources;
import com.createengines.registry.CEItems;
import com.simibubi.create.api.behaviour.display.DisplaySource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A placed pack serviced where it stands: kits and new parts used on it go to the part of the miniature aimed at, or the one
 * that wants them, at their cost on a full engine; and what it wants and what it is made of can be read off it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackServiceGameTests {

	// The wear mode is a global and the tests of a batch run together: a batch for each setting
	private static final String ON = "pack-service-on";
	private static final String OFF = "pack-service-off";

	@AfterBatch(batch = ON)
	public static void restoreTheMode(ServerLevel level) {
		GameTestConfig.wearMode(false);
		GameTestConfig.wearRate(1);
	}

	@AfterBatch(batch = OFF)
	public static void restoreTheRate(ServerLevel level) {
		GameTestConfig.wearRate(1);
	}

	/** A running pack, with nothing wearing further, so what a test sets is what it finds. */
	private static PackedEngineBlockEntity pack(GameTestHelper helper, boolean wear) {
		GameTestConfig.wearMode(wear);
		GameTestConfig.wearRate(0);
		return PackUnpackGameTests.runningPack(helper, PackedEngineGameTests.design(helper), PackSize.THIRD);
	}

	/** The design's block of {@code type}, as it runs, and its place in the design. */
	private static <T extends BlockEntity> T part(PackedEngineBlockEntity pack, Class<T> type) {
		for (PackedDesign.Entry entry : pack.design()
			.entries()) {
			BlockEntity entity = pack.engine()
				.level()
				.getBlockEntity(PackedEngine.CORNER.offset(entry.offset()));
			if (type.isInstance(entity))
				return type.cast(entity);
		}
		throw new AssertionError("No " + type.getSimpleName() + " in the pack");
	}

	private static BlockPos cell(BlockEntity entity) {
		return entity.getBlockPos()
			.subtract(PackedEngine.CORNER);
	}

	/** Uses what the player holds on the top of the miniature's block {@code cell}, as a click in the world would. */
	private static void click(GameTestHelper helper, PackedEngineBlockEntity pack, Player player, BlockPos cell) {
		AABB box = PackAim.box(pack.casing()
			.origin(pack.getBlockPos(), pack.size()), pack.size()
				.divisor(), cell);
		Vec3 point = new Vec3(box.getCenter().x, box.maxY, box.getCenter().z);
		BlockPos at = BlockPos.containing(box.getCenter());
		// Looking straight down at it, which is how a pack tells the part meant
		player.setPos(point.x, point.y + 1 - player.getEyeHeight(), point.z);
		helper.getLevel()
			.getBlockState(at)
			.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(point, Direction.UP, at, false));
	}

	private static Player player(GameTestHelper helper, ItemStack held) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static boolean near(double one, double other) {
		return Math.abs(one - other) < 1e-6;
	}

	/** Whether the player carries an item like {@code one} worn {@code wear}. */
	private static boolean carries(Player player, ItemStack one, double wear) {
		return player.getInventory().items.stream()
			.anyMatch(stack -> stack.is(one.getItem()) && near(WearService.wearOf(stack), wear));
	}

	private static boolean running(PackedEngineBlockEntity pack) {
		return pack.engine() != null && pack.summary() != null && pack.summary()
			.state() == EngineState.RUNNING;
	}

	/** A pack's outline is rounded out to pixels, over half a block of the design at a ninth: a look still reads its part. */
	@GameTest(template = "empty_large", batch = OFF, timeoutTicks = 600)
	public static void aLookDownOnAPartOfAMiniatureReadsThatPart(GameTestHelper helper) {
		GameTestConfig.wearRate(0);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackedEngineGameTests.design(helper),
			PackSize.NINTH);
		helper.runAfterDelay(20, () -> {
			Level built = pack.design()
				.build(helper.getLevel(), PackedEngine.CORNER);
			// The highest block of each column of the design, which nothing of it hides from above
			Map<BlockPos, BlockPos> tops = new HashMap<>();
			for (PackedDesign.Entry entry : pack.design()
				.entries())
				if (!shape(built, entry.offset()).isEmpty())
					tops.merge(entry.offset()
						.atY(0), entry.offset(), (one, other) -> one.getY() > other.getY() ? one : other);
			int read = 0;
			for (BlockPos top : tops.values()) {
				if (shape(built, top).toAabbs()
					.stream()
					.noneMatch(box -> box.minX < 0.5 && box.maxX > 0.5 && box.minZ < 0.5 && box.maxZ > 0.5))
					continue;
				Vec3 middle = PackAim.box(pack.casing()
					.origin(pack.getBlockPos(), pack.size()), pack.size()
						.divisor(), top)
					.getCenter();
				// From just inside the casing's roof, under whatever the rig has standing on the pack
				Vec3 eye = new Vec3(middle.x, pack.casing()
					.corner(pack.getBlockPos())
					.getY() + pack.casing()
						.cells()
						.getY() - 1e-3, middle.z);
				BlockHitResult hit = helper.getLevel()
					.clip(new ClipContext(eye, middle.add(0, -1, 0), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
						player(helper, ItemStack.EMPTY)));
				helper.assertTrue(hit.getBlockPos()
					.equals(pack.getBlockPos()) || pack.isPart(hit.getBlockPos()), "The look on " + top + " lands on the pack");
				BlockPos cell = PackAim.cell(pack, eye, hit.getLocation(), hit.getDirection());
				helper.assertTrue(top.equals(cell), "A look down on " + top + " reads " + cell);
				read++;
			}
			helper.assertTrue(read > 2, "Parts seen from above: " + read);
			helper.succeed();
		});
	}

	private static VoxelShape shape(Level built, BlockPos offset) {
		BlockPos pos = PackedEngine.CORNER.offset(offset);
		return built.getBlockState(pos)
			.getShape(built, pos);
	}

	@GameTest(template = "empty_large", batch = ON, timeoutTicks = 600)
	public static void aKitServicesTheAimedPartFirstAndTheEngineRunsOn(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, true);
		Player player = player(helper, CEItems.SERVICE_KIT.asStack());
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(running(pack), "The pack runs before it is serviced: " + pack.summary());
			part(pack, CylinderBlockEntity.class).fitPiston(0.2);
			part(pack, CylinderHeadBlockEntity.class).addGasketWear(0.2);
		});
		helper.runAfterDelay(180, () -> {
			// Sorted, the piston would come first: the click is aimed at the head, so the gasket does
			click(helper, pack, player, cell(part(pack, CylinderHeadBlockEntity.class)));
			helper.assertTrue(player.getMainHandItem()
				.getDamageValue() == 1, "One use of the kit: " + player.getMainHandItem()
					.getDamageValue());
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(near(part(pack, CylinderHeadBlockEntity.class).gasketWear(), 0.1)
				&& near(part(pack, CylinderBlockEntity.class).pistonWear(), 0.2), "The part aimed at is the one serviced");
			// The crankshaft wants nothing, so the kit goes to what does
			click(helper, pack, player, cell(part(pack, com.createengines.content.crankshaft.CrankshaftBlockEntity.class)));
		});
		helper.runAfterDelay(220, () -> {
			helper.assertTrue(near(part(pack, CylinderBlockEntity.class).pistonWear(), 0.1) && player.getMainHandItem()
				.getDamageValue() == 2, "The piston is serviced from anywhere on the pack");
			helper.assertTrue(pack.needs()
				.isEmpty(), "Nothing else wants doing: " + pack.needs());
			click(helper, pack, player, cell(part(pack, CylinderBlockEntity.class)));
			helper.assertTrue(player.getMainHandItem()
				.getDamageValue() == 2, "A kit that does nothing is not used up");
		});
		helper.runAfterDelay(280, () -> {
			helper.assertTrue(running(pack), "and the engine runs on: " + pack.summary());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = ON, timeoutTicks = 600)
	public static void aNewPartTakesAWornOnesPlaceAndHandsItBack(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, true);
		Player player = player(helper, CEItems.CONNECTING_ROD.asStack(2));
		helper.runAfterDelay(150, () -> {
			CylinderBlockEntity body = part(pack, CylinderBlockEntity.class);
			body.fitRod(0.6);
			body.fitPiston(0.5);
		});
		helper.runAfterDelay(180, () -> {
			helper.assertTrue(pack.needs()
				.size() == 2 && pack.needs()
					.get(0)
					.kind() == PackNeed.Kind.ROD && !pack.needs()
						.get(0)
						.kit(), "The rod first, and it takes a new one: " + pack.needs());
			click(helper, pack, player, cell(part(pack, CylinderBlockEntity.class)));
			helper.assertTrue(carries(player, CEItems.CONNECTING_ROD.asStack(), 0.6), "The old rod comes back as worn as it was");
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(near(part(pack, CylinderBlockEntity.class).rodWear(), 0), "A new rod is in");
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.PISTON.asStack());
			click(helper, pack, player, cell(part(pack, CylinderBlockEntity.class)));
			helper.assertTrue(carries(player, CEItems.PISTON.asStack(), 0.5), "and the old piston");
		});
		helper.runAfterDelay(220, () -> {
			helper.assertTrue(pack.needs()
				.isEmpty(), "Nothing is worn any more: " + pack.needs());
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.PISTON.asStack());
			click(helper, pack, player, cell(part(pack, CylinderBlockEntity.class)));
			helper.assertTrue(player.getMainHandItem()
				.getCount() == 1, "A part nothing wants is kept");
		});
		helper.runAfterDelay(280, () -> {
			helper.assertTrue(running(pack), "and the engine runs on: " + pack.summary());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = ON, timeoutTicks = 800)
	public static void aThrownRodIsSortedOutWithoutUnpacking(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, true);
		Player player = player(helper, CEItems.SERVICE_KIT.asStack());
		BlockPos[] cells = new BlockPos[2];
		helper.runAfterDelay(150, () -> {
			// As a throw leaves it: the parts gone, the wreck in the bore and the head broken
			CylinderBlockEntity body = part(pack, CylinderBlockEntity.class);
			cells[0] = cell(body);
			cells[1] = cell(part(pack, CylinderHeadBlockEntity.class));
			pack.engine()
				.level()
				.setBlockAndUpdate(body.getBlockPos(), CylinderBlock.withoutPiston(body.getBlockState())
					.setValue(CylinderBlock.HAS_ROD, false));
			body.throwRod();
			part(pack, CylinderHeadBlockEntity.class).breakHead();
		});
		helper.runAfterDelay(200, () -> {
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.PISTON.asStack());
			click(helper, pack, player, cells[0]);
			helper.assertTrue(player.getMainHandItem()
				.getCount() == 1, "No piston goes in over the wreck");
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.SERVICE_KIT.asStack());
			click(helper, pack, player, cells[0]);
		});
		helper.runAfterDelay(230, () -> {
			helper.assertTrue(pack.needs()
				.stream()
				.noneMatch(need -> need.kind() == PackNeed.Kind.ROD_THROWN), "The kit clears the wreck out: " + pack.needs());
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.PISTON.asStack());
			click(helper, pack, player, cells[0]);
		});
		helper.runAfterDelay(260, () -> {
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.CONNECTING_ROD.asStack());
			click(helper, pack, player, cells[0]);
		});
		helper.runAfterDelay(290, () -> {
			player.setItemInHand(InteractionHand.MAIN_HAND, CEBlocks.CYLINDER_HEAD.asStack());
			click(helper, pack, player, cells[1]);
			// The old one comes back into the hand the new one left empty
			helper.assertFalse(player.getInventory()
				.contains(CEBlocks.CYLINDER_HEAD.asStack()), "A new head is spent on the broken one");
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 300 && pack.needs()
				.isEmpty(), "Nothing is left to do: " + pack.needs());
			helper.assertTrue(running(pack), "and it runs again: " + pack.summary() + ", refused " + pack.refused());
		});
	}

	@GameTest(template = "empty_large", batch = ON, timeoutTicks = 600)
	public static void aPackSaysWhatItWantsAndWhatItIsMadeOf(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, true);
		// A full engine clear of the pack's rig, to read the same things off
		BlockPos full = new BlockPos(20, 0, 20);
		TestEngine.build(helper.getLevel(), helper.absolutePos(full), true);
		helper.runAfterDelay(150, () -> part(pack, CylinderBlockEntity.class).fitRod(0.6));
		helper.runAfterDelay(200, () -> {
			ServerLevel level = helper.getLevel();
			BlockPos at = pack.getBlockPos();
			// Asked of another cell of the casing, the answer is the same
			BlockPos other = pack.casing()
				.positions(at)
				.stream()
				.filter(pack::isPart)
				.findFirst()
				.orElse(at);
			for (BlockPos asked : List.of(at, other)) {
				List<PackNeed> needs = EngineStats.needs(level, asked);
				helper.assertTrue(needs != null && needs.size() == 1 && needs.get(0)
					.kind() == PackNeed.Kind.ROD, "The worn rod is listed: " + needs);
				helper.assertTrue(EngineStats.parts(level, asked)
					.stream()
					.anyMatch(part -> "rod".equals(part.get("part")) && near((double) part.get("wear"), 0.6)), "with every other part");
				helper.assertTrue(EngineStats.wear(level, asked) > 0, "and the engine's total");
				helper.assertTrue(EngineStats.packed(level, asked)
					.get("size")
					.equals("third"), "and its size");
				helper.assertTrue(EngineApi.viewAt(level, asked)
					.isPresent(), "The addon API sees a pack as an engine");
				helper.assertTrue(!EngineApi.firingOrder(level, asked)
					.isEmpty(), "with its firing order");
				List<DisplaySource> offered = DisplaySource.getAll(level, asked);
				helper.assertTrue(offered.contains(CEDisplaySources.ENGINE_STATUS.get()) && offered.contains(CEDisplaySources.ENGINE_WEAR.get())
					&& offered.contains(CEDisplaySources.ENGINE_SERVICE.get()) && offered.contains(CEDisplaySources.SUMP_LEVELS.get()),
					"A Display Link is offered the engine's readouts: " + offered.size());
			}

			// The same off a full engine
			BlockPos crank = helper.absolutePos(full.offset(TestEngine.PRIMARY));
			helper.assertTrue(DisplaySource.getAll(level, crank)
				.containsAll(List.of(CEDisplaySources.ENGINE_WEAR.get(), CEDisplaySources.ENGINE_SERVICE.get())),
				"A crankshaft offers wear and the service list");
			((CylinderBlockEntity) level.getBlockEntity(helper.absolutePos(full.offset(TestEngine.CYLINDER)))).fitRod(0.6);
			List<PackNeed> own = EngineStats.needs(level, crank);
			helper.assertTrue(own != null && own.size() == 1 && own.get(0)
				.kind() == PackNeed.Kind.ROD, "and lists its own worn rod: " + own);
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = OFF, timeoutTicks = 400)
	public static void withTheModeOffNothingInAPackWantsService(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, false);
		Player player = player(helper, CEItems.SERVICE_KIT.asStack());
		helper.runAfterDelay(150, () -> part(pack, CylinderBlockEntity.class).fitRod(0.9));
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(pack.needs()
				.isEmpty(), "Saved wear does not count: " + pack.needs());
			click(helper, pack, player, cell(part(pack, CylinderBlockEntity.class)));
			helper.assertTrue(player.getMainHandItem()
				.getDamageValue() == 0, "and the kit is not used");
			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.CONNECTING_ROD.asStack());
			click(helper, pack, player, cell(part(pack, CylinderBlockEntity.class)));
			helper.assertTrue(player.getMainHandItem()
				.getCount() == 1 && near(part(pack, CylinderBlockEntity.class).rodWear(), 0.9), "nor is a part");
			helper.succeed();
		});
	}
}
