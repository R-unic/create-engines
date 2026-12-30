package com.createengines.client;

import static com.createengines.client.ShowcaseRun.server;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.function.Supplier;

import com.createengines.CreateEngines;
import com.createengines.client.designer.BenchtopDesignerScreen;
import com.createengines.client.designer.DesignerCamera;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerPlacing;
import com.createengines.content.pack.designer.DraftPalette;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * What the film does at the Benchtop Designer's screen, as a hand would, with a pointer of its own: it draws the shop's engine
 * up on an empty designer, then turns to the dynamometer and the test run. Each part is picked from the draft's list, shown by
 * the screen's own preview where it goes, and dragged out as a row where there is a row of them. The blocks then set down are
 * the design's own, so what is drawn up is the engine that was packed. Part of {@link ShowcaseRunFilmTake}.
 */
final class ShowcaseRunFilmDesigner {

	/** One movement of the hand: where it goes, in how long, and what it does as it sets off and as it gets there. */
	private record Gesture(double seconds, Supplier<double[]> to, Runnable begins, Runnable arrives, boolean drags) {
	}

	/** The steps an engine is drawn up in, in order. {@code rows} are laid by dragging the pointer along them. */
	private enum Step {
		CRANK(true), FLYWHEEL(false), CYLINDERS(true), HEADS(true), CAM(true), TURBO(false), EXHAUST(true), INTAKE(true);

		final boolean rows;

		Step(boolean rows) {
			this.rows = rows;
		}

		/** Which step sets a block of the design down. */
		static Step of(BlockState state) {
			if (CEBlocks.CRANK_THROW.has(state) || CEBlocks.CRANKSHAFT.has(state))
				return CRANK;
			if (state.getBlock() instanceof CylinderBlock)
				return CYLINDERS;
			if (state.getBlock() instanceof CylinderHeadBlock)
				return HEADS;
			if (CEBlocks.CAM_LOBE.has(state) || CEBlocks.CAMSHAFT.has(state) || AllBlocks.LARGE_COGWHEEL.has(state))
				return CAM;
			if (CEBlocks.VARIABLE_TURBOCHARGER.has(state) || CEBlocks.AIR_INTAKE.has(state) || CEBlocks.EXHAUST_OUTLET.has(state)
				|| CEBlocks.INTERCOOLER.has(state))
				return TURBO;
			if (CEBlocks.EXHAUST_MANIFOLD.has(state))
				return EXHAUST;
			return CEBlocks.INTAKE_MANIFOLD.has(state) ? INTAKE : FLYWHEEL;
		}

		/** The part held while it is done. */
		Item part(List<PackedDesign.Entry> blocks) {
			return switch (this) {
			case CRANK -> CEBlocks.CRANK_THROW.asItem();
			case FLYWHEEL -> CEBlocks.CAST_FLYWHEEL.asItem();
			case CYLINDERS, HEADS -> blocks.get(0)
				.state()
				.getBlock()
				.asItem();
			case CAM -> CEBlocks.CAM_LOBE.asItem();
			case TURBO -> CEBlocks.VARIABLE_TURBOCHARGER.asItem();
			case EXHAUST -> CEBlocks.EXHAUST_MANIFOLD.asItem();
			case INTAKE -> CEBlocks.INTAKE_MANIFOLD.asItem();
			};
		}
	}

	/** Seconds to a part in the list, from there to its place, along a row, and before the next. */
	private static final double PICK = 0.2;
	private static final double REACH = 0.24;
	private static final double DRAG = 0.3;
	private static final double REST = 0.08;
	/** The most a movement makes up for the one before it having ended late, nanoseconds. */
	private static final long LAG = 250_000_000;
	/** The pointer's picture: white with a dark edge. */
	private static final String[] ARROW = {"#", "##", "#o#", "#oo#", "#ooo#", "#oooo#", "#ooooo#", "#oooooo#", "#oooo####",
		"#oo#o#", "#o# #o#", "##  #o#", "#    #o#", "     ##"};

	private static final Deque<Gesture> HAND = new ArrayDeque<>();
	private static Gesture doing;
	/** When the movement under way began, and when it is to end. */
	private static long since, due;
	private static double[] from, to, pointer;

	private ShowcaseRunFilmDesigner() {
	}

	/** Draws the engine up, part by part, on the designer {@link ShowcaseRunFilmShop#blank} has emptied. */
	static void design(BlockPos engine) {
		PackedDesign design = ShowcaseRunFilmPacks.four;
		if (design == null) {
			CreateEngines.LOGGER.error("Film: there is no engine to draw up");
			return;
		}
		List<PackedDesign.Entry> placed = new ArrayList<>();
		Item last = null;
		for (Step step : Step.values()) {
			List<PackedDesign.Entry> blocks = design.entries()
				.stream()
				.filter(entry -> Step.of(entry.state()) == step)
				.toList();
			if (blocks.isEmpty())
				continue;
			Item part = step.part(blocks);
			// A row goes along the blocks of the part held, from one end to the other
			List<BlockPos> cells = blocks.stream()
				.filter(entry -> !step.rows || entry.state()
					.getBlock()
					.asItem() == part)
				.map(entry -> ShowcaseRunFilmShop.cell(entry.offset()))
				.sorted(Comparator.comparingInt(BlockPos::getX))
				.toList();
			if (cells.isEmpty())
				cells = List.of(ShowcaseRunFilmShop.cell(blocks.get(0)
					.offset()));
			BlockPos first = cells.get(0), end = cells.get(cells.size() - 1);
			Runnable set = () -> {
				placed.addAll(blocks);
				List<PackedDesign.Entry> so = List.copyOf(placed);
				server(server -> ShowcaseRunFilmShop.draw(server.overworld(), engine, so));
				sound(SoundEvents.NETHERITE_BLOCK_PLACE);
			};
			pick(part);
			if (step.rows && cells.size() > 1) {
				move(REACH, () -> over(first), () -> {
				}, ShowcaseRunFilmDesigner::press);
				HAND.add(new Gesture(DRAG, () -> over(end), () -> {
				}, () -> {
					letGo();
					set.run();
				}, true));
			} else
				move(REACH, () -> over(first), () -> {
				}, set);
			move(REST, () -> pointer.clone(), () -> {
			}, () -> {
			});
			last = part;
		}
		// Picked a second time, a part is put down, and no preview of it is left under the pointer
		if (last != null)
			pick(last);
		// Off the list, so no name stands over the finished engine
		move(REACH, () -> aside(screen()), () -> {
		}, () -> {
		});
	}

	/** A place in the view's lower corner, where nothing answers to the pointer. */
	private static double[] aside(BenchtopDesignerScreen screen) {
		Object view = field(screen, "view");
		return new double[] {(int) field(view, "x") + (int) field(view, "width") * 0.7,
			(int) field(view, "y") + (int) field(view, "height") * 0.82};
	}

	/** Clicks the screen's tab of that number: 1 the build, 2 the dyno, 3 the test run. */
	static void tab(int number) {
		move(0.3, () -> {
			BenchtopDesignerScreen screen = screen();
			Object view = field(screen, "view");
			// The three tabs end where the view does, 31 pixels apart
			return new double[] {(int) field(view, "x") + (int) field(view, "width") - 92 + (number - 1) * 31 + 15,
				screen.getGuiTop() + 10};
		}, () -> {
		}, ShowcaseRunFilmDesigner::click);
	}

	/** Turns the wheel over the test run's throttle (row 0) or load (row 1); a notch is a twentieth of the slider. */
	static void slide(int row, int notches) {
		move(0.2, () -> {
			Object run = field(screen(), "run");
			// Over the slider's track; its rows are eleven pixels high
			return new double[] {(int) field(run, "x") + 60, (int) field(run, "y") + 4 + row * 11};
		}, () -> {
		}, () -> {
			for (int i = 0; i < Math.abs(notches); i++)
				screen().mouseScrolled(pointer[0], pointer[1], 0, Math.signum(notches));
		});
	}

	/** Once a frame of the shot: the hand moves on, and the screen is told where the mouse is. */
	static void frame() {
		Minecraft minecraft = Minecraft.getInstance();
		if (!(minecraft.screen instanceof BenchtopDesignerScreen screen))
			return;
		if (pointer == null)
			pointer = aside(screen);
		if (doing == null && !HAND.isEmpty()) {
			doing = HAND.poll();
			// A movement begins when the one before it was due to end, so a slow frame does not put the whole hand behind
			since = Math.max(due, System.nanoTime() - LAG);
			due = since + (long) (doing.seconds() * 1e9);
			from = pointer.clone();
			to = doing.to()
				.get();
			doing.begins()
				.run();
		}
		if (doing != null) {
			double u = Math.min(1, (System.nanoTime() - since) / 1e9 / doing.seconds());
			double eased = u * u * (3 - 2 * u);
			// A hand's way is a little bowed
			double bow = Math.sin(Math.PI * u) * 0.07;
			double x = from[0] + (to[0] - from[0]) * eased - (to[1] - from[1]) * bow;
			double y = from[1] + (to[1] - from[1]) * eased + (to[0] - from[0]) * bow;
			double dx = x - pointer[0], dy = y - pointer[1];
			pointer = new double[] {x, y};
			if (doing.drags())
				screen.mouseDragged(x, y, 0, dx, dy);
			if (u >= 1) {
				Runnable arrives = doing.arrives();
				doing = null;
				arrives.run();
			}
		}
		put(minecraft.mouseHandler, "xpos", pointer[0] * minecraft.getWindow()
			.getScreenWidth() / minecraft.getWindow()
				.getGuiScaledWidth());
		put(minecraft.mouseHandler, "ypos", pointer[1] * minecraft.getWindow()
			.getScreenHeight() / minecraft.getWindow()
				.getGuiScaledHeight());
	}

	/** The pointer over the screen: the take records none of the machine's own. */
	static void draw(ScreenEvent.Render.Post event) {
		if (pointer == null || !(event.getScreen() instanceof BenchtopDesignerScreen))
			return;
		GuiGraphics graphics = event.getGuiGraphics();
		graphics.pose()
			.pushPose();
		graphics.pose()
			.translate(pointer[0], pointer[1], 2000);
		graphics.pose()
			.scale(0.75f, 0.75f, 1);
		for (int y = 0; y < ARROW.length; y++)
			for (int x = 0; x < ARROW[y].length(); x++)
				if (ARROW[y].charAt(x) != ' ')
					graphics.fill(x, y, x + 1, y + 1, ARROW[y].charAt(x) == 'o' ? 0xFFFFFFFF : 0xFF101010);
		graphics.pose()
			.popPose();
	}

	/** The shot is over: what was left to do is forgotten. */
	static void away() {
		HAND.clear();
		doing = null;
		pointer = null;
	}

	private static void move(double seconds, Supplier<double[]> to, Runnable begins, Runnable arrives) {
		HAND.add(new Gesture(seconds, to, begins, arrives, false));
	}

	/** Goes to a part in the draft's list and clicks it, the list scrolled to its row first. */
	private static void pick(Item part) {
		int index = DraftPalette.items()
			.indexOf(part);
		if (index < 0) {
			CreateEngines.LOGGER.error("Film: a draft cannot be built with {}", part);
			return;
		}
		// The list shows three rows of nine, eighteen pixels square, under its search box
		int row = index / 9;
		move(PICK, () -> {
			Object parts = field(screen(), "parts");
			return new double[] {(int) field(parts, "x") + index % 9 * 18 + 9,
				(int) field(parts, "y") + 14 + (row - scroll(row)) * 18 + 9};
		}, () -> {
			Object parts = field(screen(), "parts");
			put(parts, "scrolled", scroll(row));
		}, ShowcaseRunFilmDesigner::click);
	}

	/** The rows the list is scrolled by to show that row in its middle. */
	private static int scroll(int row) {
		int rows = (DraftPalette.items()
			.size() + 8) / 9;
		return Math.max(0, Math.min(rows - 3, row - 1));
	}

	private static void click() {
		screen().mouseClicked(pointer[0], pointer[1], 0);
		screen().mouseReleased(pointer[0], pointer[1], 0);
		sound(SoundEvents.UI_BUTTON_CLICK.value());
	}

	/** Takes hold in the view, to draw a row. */
	private static void press() {
		screen().mouseClicked(pointer[0], pointer[1], 0);
	}

	/** Gives the row up as far as the screen goes: the blocks set down are the design's own. */
	private static void letGo() {
		put(screen(), "row", null);
		put(screen(), "pressed", -1);
	}

	/**
	 * The place of the view from which the part in the hand would go in a cell: the screen's own preview is asked, outwards from
	 * the middle of the cell's floor.
	 */
	private static double[] over(BlockPos cell) {
		BenchtopDesignerScreen screen = screen();
		Object view = field(screen, "view");
		DesignerCamera camera = (DesignerCamera) field(view, "camera");
		double[] seen = camera.project(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
		double x = (int) field(view, "x") + (int) field(view, "width") / 2.0 + seen[0];
		double y = (int) field(view, "y") + ((int) field(view, "height") - (int) field(view, "cover")) / 2.0 + seen[1];
		Object preview = field(screen, "preview");
		for (int out = 0; out <= 24; out += 2)
			for (int turn = 0; turn < (out == 0 ? 1 : 16); turn++) {
				double[] at = {x + out * Math.cos(turn * Math.PI / 8), y - out * Math.sin(turn * Math.PI / 8)};
				try {
					Method aim = view.getClass()
						.getDeclaredMethod("aim", double.class, double.class, boolean.class);
					aim.setAccessible(true);
					Method placing = preview.getClass()
						.getDeclaredMethod("placing", DesignerEditor.Aim.class);
					placing.setAccessible(true);
					if (placing.invoke(preview, aim.invoke(view, at[0], at[1], true)) instanceof DesignerPlacing would && would.fits()
						&& would.cell()
							.equals(cell))
						return at;
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException("Film: the designer's preview cannot be asked", e);
				}
			}
		return new double[] {x, y};
	}

	private static BenchtopDesignerScreen screen() {
		if (Minecraft.getInstance().screen instanceof BenchtopDesignerScreen screen)
			return screen;
		throw new IllegalStateException("Film: the designer is not open");
	}

	private static void sound(SoundEvent sound) {
		Minecraft.getInstance()
			.getSoundManager()
			.play(SimpleSoundInstance.forUI(sound, 1, 0.5f));
	}

	private static Object field(Object of, String name) {
		try {
			return reach(of, name).get(of);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Film: no " + name + " on " + of.getClass(), e);
		}
	}

	private static void put(Object of, String name, Object value) {
		try {
			reach(of, name).set(of, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Film: no " + name + " on " + of.getClass(), e);
		}
	}

	private static Field reach(Object of, String name) throws NoSuchFieldException {
		Field field = of.getClass()
			.getDeclaredField(name);
		field.setAccessible(true);
		return field;
	}
}
