package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;

import org.lwjgl.glfw.GLFW;

import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.registry.CELang;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * The buttons and keys that move the whole build: turn it a quarter either way, slide it a cell, lift or lower it. They lie in the
 * view's bottom left corner, above the line about the block pointed at. Left and right mean the screen's, whichever way the view
 * has been turned.
 */
final class DesignerPad {

	private static final int SIZE = 13, STEP = SIZE + 1;
	/** Between the arrows across the floor and the two for height. */
	private static final int APART = 3;
	/** Left under it for the line about the block pointed at. */
	private static final int ABOVE = 13;

	private static final String[] AWAY = {"...#...", "..###..", ".#####.", "#######", "..###..", "..###..", "..###.."};
	private static final String[] TOWARD = {"..###..", "..###..", "..###..", "#######", ".#####.", "..###..", "...#..."};
	private static final String[] LEFT = {"...#...", "..##...", ".######", "#######", ".######", "..##...", "...#..."};
	private static final String[] RIGHT = {"...#...", "...##..", "######.", "#######", "######.", "...##..", "...#..."};
	private static final String[] CLOCKWISE = {"..###..", ".#...#.", "#.....#", "#...###", "#....#.", ".#.....", "..###.."};
	private static final String[] ANTICLOCKWISE = {"..###..", ".#...#.", "#.....#", "###...#", ".#....#", ".....#.", "..###.."};
	private static final String[] LIFT = {"#######", ".......", "...#...", "..###..", ".#####.", "...#...", "...#..."};
	private static final String[] LOWER = {"...#...", "...#...", ".#####.", "..###..", "...#...", ".......", "#######"};

	private final DesignerViewport view;
	/** Sends a button's kind and argument to the server. */
	private final ObjIntConsumer<Integer> send;
	private final List<DesignerButton> buttons = new ArrayList<>();

	DesignerPad(DesignerViewport view, BooleanSupplier there, ObjIntConsumer<Integer> send) {
		this.view = view;
		this.send = send;
		int x = view.x + 2, y = view.y + view.height - ABOVE - 2 * STEP;
		turn(x, y, ANTICLOCKWISE, "turn_left", -1);
		button(x + STEP, y, AWAY, "away", () -> away());
		turn(x + 2 * STEP, y, CLOCKWISE, "turn_right", 1);
		button(x, y + STEP, LEFT, "left", () -> right().getOpposite());
		button(x + STEP, y + STEP, TOWARD, "toward", () -> away().getOpposite());
		button(x + 2 * STEP, y + STEP, RIGHT, "right", this::right);
		button(x + 3 * STEP + APART, y, LIFT, "up", () -> Direction.UP);
		button(x + 3 * STEP + APART, y + STEP, LOWER, "down", () -> Direction.DOWN);
		buttons.forEach(button -> button.shown(there));
	}

	private void turn(int x, int y, String[] art, String key, int way) {
		add(x, y, art, key, () -> send.accept(DesignerAction.ROTATE, way));
	}

	private void button(int x, int y, String[] art, String key, Supplier<Direction> way) {
		add(x, y, art, key, () -> nudge(way.get())).when(() -> view.room(way.get()));
	}

	private DesignerButton add(int x, int y, String[] art, String key, Runnable press) {
		Component name = CELang.translate("designer.screen.pad." + key)
			.component();
		DesignerButton button = new DesignerButton(x, y, SIZE, SIZE, name, null, () -> name, press).art(art);
		buttons.add(button);
		return button;
	}

	private Direction right() {
		return view.camera.rightward();
	}

	private Direction away() {
		return right().getCounterClockWise();
	}

	private void nudge(Direction way) {
		send.accept(DesignerAction.NUDGE, way.get3DDataValue());
	}

	List<DesignerButton> buttons() {
		return buttons;
	}

	/** Whether the mouse is on one of the buttons, so the view under it is not pointed at. */
	boolean holds(double mouseX, double mouseY) {
		return buttons.stream()
			.anyMatch(button -> button.under(mouseX, mouseY));
	}

	/**
	 * With Ctrl held: the arrows slide the build, Page Up and Down lift and lower it, R turns it, with Shift the other way.
	 *
	 * @return whether the key was one of these
	 */
	boolean key(int key, boolean shift) {
		if (key == GLFW.GLFW_KEY_R) {
			send.accept(DesignerAction.ROTATE, shift ? -1 : 1);
			return true;
		}
		Direction way = switch (key) {
			case GLFW.GLFW_KEY_RIGHT -> right();
			case GLFW.GLFW_KEY_LEFT -> right().getOpposite();
			case GLFW.GLFW_KEY_UP -> away();
			case GLFW.GLFW_KEY_DOWN -> away().getOpposite();
			case GLFW.GLFW_KEY_PAGE_UP -> Direction.UP;
			case GLFW.GLFW_KEY_PAGE_DOWN -> Direction.DOWN;
			default -> null;
		};
		if (way == null)
			return false;
		nudge(way);
		return true;
	}
}
