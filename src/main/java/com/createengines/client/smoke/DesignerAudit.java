package com.createengines.client.smoke;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.lwjgl.glfw.GLFW;

import com.createengines.CreateEngines;
import com.createengines.client.VisualSmokeTest;
import com.createengines.client.designer.BenchtopDesignerScreen;
import com.createengines.client.designer.DesignerLayout;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerCommands;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.engine.sim.Tuning;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEPackBlocks;
import com.createengines.smoke.SmokeReport;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Benchtop Designer's screen, opened in a running game and taken through every view: nothing else draws it under the audit, and
 * no server test can. The client has to be sent the design whole, draw it, its curves and its test run, list its problems and
 * wear, and take a part from the search into a draft. The pointer is moved inside the game only, never the desktop's.
 */
final class DesignerAudit {

	private static boolean wearMode;
	private static volatile int served;
	private static int guiScale;

	private DesignerAudit() {
	}

	/** One tick of the audit, on a designer beside the engine at {@code origin}; true when it is done. */
	static boolean step(SmokeReport report, int t, BlockPos origin) {
		Minecraft minecraft = Minecraft.getInstance();
		BlockPos at = origin.offset(-12, 1, -12);
		if (t == 0) {
			wearMode = Tuning.wearMode;
			guiScale = minecraft.options.guiScale()
				.get();
			minecraft.options.hideGui = false;
			stand(at);
			withDesigner(at, designer -> load(designer, origin, null));
		}
		if (t == 30)
			open(at);
		if (t < 60)
			return false;
		if (!(minecraft.screen instanceof BenchtopDesignerScreen screen)) {
			report.fail("gui", "the Benchtop Designer's screen opens and stays open",
				"on tick " + t + " the screen is " + minecraft.screen);
			restore(report);
			return true;
		}
		DesignerLayout layout = screen.layout();
		double middle = DesignerLayout.VIEW_X + layout.viewWidth() / 2.0;
		double head = DesignerLayout.VIEW_Y + layout.viewHeight() / 2.0 - 21;
		switch (t) {
			case 60 -> {
				int drawn = drawn(at);
				report.metric("blocks in the audit's designer", drawn, "");
				report.check("gui", "the Benchtop Designer's screen is sent the engine the server holds", served > 0 && drawn == served,
					"the server holds " + served + " blocks, the client " + drawn);
				hover(screen, middle - 5, head);
			}
			case 64 -> {
				press(screen, GLFW.GLFW_KEY_TAB);
				press(screen, GLFW.GLFW_KEY_R);
				press(screen, GLFW.GLFW_KEY_C);
				press(screen, GLFW.GLFW_KEY_F);
			}
			case 68 -> scroll(screen, middle, head, 4);
			case 72 -> scroll(screen, middle, head, -4);
			// Turned and turned back, so the sheet is seen from above again
			case 74 -> drag(screen, middle, head, 30, -40);
			case 76 -> drag(screen, middle, head, -30, 40);
			case 78 -> hover(screen, layout.panelX() + 40, 60);
			case 82 -> hover(screen, layout.panelX() + 22, layout.packY() + 7);
			case 86 -> hover(screen, layout.toolX(7), layout.toolY(7));
			case 90 -> {
				for (int i = 0; i < 4; i++)
					press(screen, GLFW.GLFW_KEY_PAGE_DOWN);
			}
			case 94 -> {
				for (int i = 0; i < 4; i++)
					press(screen, GLFW.GLFW_KEY_PAGE_UP);
			}
			// The curves, measured, pinned and pointed at
			case 98 -> {
				hover(screen, 2, 2);
				press(screen, GLFW.GLFW_KEY_2);
			}
			case 180 -> click(screen, DesignerLayout.VIEW_X + layout.viewWidth() - 18, 24);
			case 184 -> hover(screen, 90, 60);
			// The test run
			case 190 -> press(screen, GLFW.GLFW_KEY_3);
			case 230 -> scroll(screen, middle, DesignerLayout.VIEW_Y + 70, 4);
			case 240 -> scroll(screen, middle, DesignerLayout.VIEW_Y + 70, -4);
			// A cylinder at fault, found by its row and its key
			case 250 -> {
				press(screen, GLFW.GLFW_KEY_1);
				withDesigner(at, designer -> load(designer, origin, TestEngine.AIR_INTAKE));
			}
			case 265 -> hover(screen, layout.panelX() + 30, 48);
			case 268 -> click(screen, layout.panelX() + 30, 48);
			case 272 -> {
				press(screen, GLFW.GLFW_KEY_N);
				hover(screen, middle, head);
				press(screen, GLFW.GLFW_KEY_F);
			}
			// A draft: a part searched for, held and set down
			case 276 -> withDesigner(at, designer -> {
				designer.build()
					.clear();
				designer.changed();
			});
			case 285 -> click(screen, layout.panelX() + 16, 9);
			case 295 -> click(screen, layout.pocketsX() + 52, layout.slotsY() + 5);
			case 300 -> "cylinder".chars()
				.forEach(letter -> screen.charTyped((char) letter, 0));
			case 306 -> click(screen, layout.pocketsX() + 9, layout.slotsY() + 22);
			case 312 -> {
				hover(screen, middle, DesignerLayout.VIEW_Y + layout.viewHeight() / 2.0);
				click(screen, middle, DesignerLayout.VIEW_Y + layout.viewHeight() / 2.0);
			}
			case 316 -> hover(screen, middle + 20, DesignerLayout.VIEW_Y + layout.viewHeight() / 2.0 + 10);
			case 330 -> {
				boolean drafting = minecraft.level.getBlockEntity(at) instanceof BenchtopDesignerBlockEntity designer && designer.drafting();
				report.check("gui", "a draft on the Benchtop Designer takes a part from the search", drafting && drawn(at) > 0,
					"drafting " + drafting + ", " + drawn(at) + " blocks drawn");
				click(screen, layout.panelX() + layout.panelWidth() - 13, 9);
			}
			// Worn parts, then a thrown rod, in the wear mode
			case 340 -> withDesigner(at, designer -> {
				Tuning.wearMode = true;
				DesignerCommands.draft(player((ServerLevel) designer.getLevel()), designer, false);
				load(designer, origin, null);
				wear(designer, false);
			});
			case 360 -> {
				hover(screen, middle, head);
				press(screen, GLFW.GLFW_KEY_F);
			}
			case 380 -> hover(screen, middle - 5, head);
			case 384 -> hover(screen, layout.panelX() + 38, 60);
			case 388 -> withDesigner(at, designer -> wear(designer, true));
			case 404 -> hover(screen, middle - 5, head);
			// The smallest screen the window takes, where the layout is the narrow one
			case 410 -> {
				minecraft.options.guiScale()
					.set(4);
				minecraft.resizeDisplay();
			}
			case 420 -> hover(screen, layout.toolX(7), layout.toolY(7));
			case 430 -> press(screen, GLFW.GLFW_KEY_2);
			case 440 -> press(screen, GLFW.GLFW_KEY_1);
			case 450 -> {
				report.pass("gui", "the Benchtop Designer's screen draws every view");
				restore(report);
				return true;
			}
			default -> {
			}
		}
		return false;
	}

	/** How many blocks the screen has to draw of the designer at {@code at}: what the client was told stands on it. */
	private static int drawn(BlockPos at) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!(minecraft.level.getBlockEntity(at) instanceof BenchtopDesignerBlockEntity designer))
			return -1;
		var view = DesignerBuild.view(designer.seen(), minecraft.level);
		int blocks = 0;
		for (BlockPos cell : BlockPos.betweenClosed(0, 0, 0, DesignerGrid.WIDTH - 1, DesignerGrid.HEIGHT - 1, DesignerGrid.DEPTH - 1))
			if (!view.getBlockState(DesignerGrid.at(cell))
				.isAir())
				blocks++;
		return blocks;
	}

	private static void restore(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.screen instanceof BenchtopDesignerScreen)
			minecraft.player.closeContainer();
		minecraft.options.guiScale()
			.set(guiScale);
		minecraft.resizeDisplay();
		minecraft.options.hideGui = true;
		boolean was = wearMode;
		// After the designer's last task on the server, which may have turned it on
		VisualSmokeTest.server(server -> Tuning.wearMode = was);
	}

	/** Puts the player beside where the designer goes, on footing of its own. */
	private static void stand(BlockPos at) {
		VisualSmokeTest.server(server -> {
			ServerLevel level = server.overworld();
			level.setBlock(at.below(), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
			level.setBlock(at.offset(0, -1, -2), Blocks.BARRIER.defaultBlockState(), 3);
			level.setBlock(at, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState(), 3);
			VisualSmokeTest.command(server, "tp @a " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() - 1.5) + " 0 30");
		});
	}

	private static void open(BlockPos at) {
		VisualSmokeTest.server(server -> {
			ServerLevel level = server.overworld();
			level.getBlockState(at)
				.useWithoutItem(level, player(level), new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
		});
	}

	private static ServerPlayer player(ServerLevel level) {
		return level.getServer()
			.getPlayerList()
			.getPlayers()
			.get(0);
	}

	private static void withDesigner(BlockPos at, Consumer<BenchtopDesignerBlockEntity> task) {
		VisualSmokeTest.server(server -> {
			if (server.overworld()
				.getBlockEntity(at) instanceof BenchtopDesignerBlockEntity designer)
				task.accept(designer);
		});
	}

	/** The audit's first engine on the designer's sheet, without its motor and the part at {@code left} out. */
	private static void load(BenchtopDesignerBlockEntity designer, BlockPos origin, BlockPos left) {
		ServerLevel level = (ServerLevel) designer.getLevel();
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(0, 1, 1), origin.offset(7, 6, 5)))
			if (!level.getBlockState(pos)
				.isAir() && !level.getBlockState(pos)
					.is(Blocks.BARRIER) && !pos.equals(origin.offset(TestEngine.MOTOR))
				&& (left == null || !pos.equals(origin.offset(left))))
				blocks.add(pos.immutable());
		designer.build()
			.load(PackedDesign.capture(level, blocks), new BlockPos(4, 0, 6));
		designer.changed();
		served = designer.build()
			.blocks()
			.size();
		if (served == 0)
			CreateEngines.LOGGER.warn("The designer audit found no engine at {}", origin);
	}

	private static void wear(BenchtopDesignerBlockEntity designer, boolean thrown) {
		for (BlockPos pos : designer.build()
			.blocks()) {
			var entity = designer.build()
				.level()
				.getBlockEntity(pos);
			if (entity instanceof CylinderBlockEntity body) {
				body.fitPiston(0.24);
				body.fitRod(0.62);
				if (thrown)
					body.throwRod();
			} else if (entity instanceof CylinderHeadBlockEntity cylinderHead) {
				cylinderHead.addGasketWear(0.24);
				if (thrown)
					cylinderHead.breakHead();
			}
		}
		designer.changed();
	}

	// The screen, in places from its own corner

	private static double[] on(AbstractContainerScreen<?> screen, double x, double y) {
		return new double[] {screen.getGuiLeft() + x, screen.getGuiTop() + y};
	}

	private static void hover(AbstractContainerScreen<?> screen, double x, double y) {
		Minecraft minecraft = Minecraft.getInstance();
		double[] at = on(screen, x, y);
		pointer("xpos", at[0] * minecraft.getWindow()
			.getScreenWidth() / screen.width);
		pointer("ypos", at[1] * minecraft.getWindow()
			.getScreenHeight() / screen.height);
	}

	private static void pointer(String field, double value) {
		try {
			var place = MouseHandler.class.getDeclaredField(field);
			place.setAccessible(true);
			place.setDouble(Minecraft.getInstance().mouseHandler, value);
		} catch (ReflectiveOperationException e) {
			CreateEngines.LOGGER.warn("The pointer could not be moved", e);
		}
	}

	private static void click(AbstractContainerScreen<?> screen, double x, double y) {
		hover(screen, x, y);
		double[] at = on(screen, x, y);
		screen.mouseClicked(at[0], at[1], 0);
		screen.mouseReleased(at[0], at[1], 0);
	}

	private static void drag(AbstractContainerScreen<?> screen, double x, double y, double across, double down) {
		double[] at = on(screen, x, y);
		screen.mouseClicked(at[0], at[1], 0);
		screen.mouseDragged(at[0] + across, at[1] + down, 0, across, down);
		screen.mouseReleased(at[0] + across, at[1] + down, 0);
	}

	private static void scroll(AbstractContainerScreen<?> screen, double x, double y, int notches) {
		hover(screen, x, y);
		double[] at = on(screen, x, y);
		screen.mouseScrolled(at[0], at[1], 0, notches);
	}

	private static void press(AbstractContainerScreen<?> screen, int key) {
		screen.keyPressed(key, 0, 0);
	}
}
