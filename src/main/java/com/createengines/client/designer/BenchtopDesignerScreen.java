package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CELang;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Benchtop Designer's editor: the build in the view, its buttons and the designer's verdict beside it, the stash and the player's
 * inventory below. The stack on the cursor is what an edit uses: left click uses or places it, right click takes a block out,
 * shift and right click a part, the middle button or R turns a block, a drag circles the build and the wheel zooms (with shift,
 * it changes the layer shown). Every edit is made by the server.
 */
public class BenchtopDesignerScreen extends AbstractContainerScreen<BenchtopDesignerMenu> {

	private static final int WIDTH = 276;
	private static final int HEIGHT = 240;
	private static final int PANEL_X = 180;
	private static final int PANEL_WIDTH = 90;
	private static final int STATUS_Y = 98;
	/** Most cylinder faults the panel names: the rest are on the goggles. */
	private static final int FAULTS_TOLD = 2;
	/** Pixels the mouse moves before a press is a drag, not a click. */
	private static final double DRAG = 3;

	private DesignerViewport view;
	private final List<Button> sizes = new ArrayList<>();
	private int drawn = -1;

	/** The button held down over the view, or -1; and how far the mouse has moved since. */
	private int pressed = -1;
	private double moved;

	public BenchtopDesignerScreen(BenchtopDesignerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = WIDTH;
		imageHeight = HEIGHT;
		titleLabelX = 8;
		titleLabelY = 5;
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		// Only the designer's name, light on the dark panel: the inventory needs none, and there is no room for one
		graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFE8E0C8, false);
	}

	@Override
	protected void init() {
		super.init();
		DesignerViewport old = view;
		view = new DesignerViewport(leftPos + 6, topPos + 16, 170, 136);
		if (old != null) {
			view.camera.turn(old.camera.yaw() - view.camera.yaw(), old.camera.pitch() - view.camera.pitch());
		}
		drawn = -1;
		sizes.clear();
		int x = leftPos + PANEL_X, y = topPos + 16;
		for (PackSize size : PackSize.values()) {
			Button chosen = button(x + size.ordinal() * 30, y, 30, Component.literal(BenchtopDesigner.sizeName(size)),
				() -> send(DesignerAction.SIZE, size.ordinal()));
			// What the size does to the engine inside, the line goggles give a pack
			PackSize.Figures figures = CEDataMaps.packFigures(size);
			chosen.setTooltip(Tooltip.create(CELang.translate("goggles.pack.figures", Math.round(figures.output() * 100),
				Math.round((figures.fuel() - 1) * 100), Math.round(figures.cooling() * 100))
				.component()));
			sizes.add(chosen);
		}
		button(x, y + 16, 45, label("layer_down"), () -> view.slice(-1));
		button(x + 45, y + 16, 45, label("layer_up"), () -> view.slice(1));
		button(x, y + 32, 45, label("pack"), () -> send(DesignerAction.PACK, 0));
		button(x + 45, y + 32, 45, label("load"), () -> send(DesignerAction.LOAD, 0));
		button(x, y + 48, 45, label("record"), () -> send(DesignerAction.RECORD, 0));
		button(x + 45, y + 48, 45, label("clear"), () -> send(DesignerAction.CLEAR, 0));
		button(x, y + 64, PANEL_WIDTH, label("print"), () -> send(DesignerAction.PRINT, 0));
	}

	private Button button(int x, int y, int width, Component text, Runnable press) {
		return addRenderableWidget(Button.builder(text, pressed -> press.run())
			.bounds(x, y, width, 14)
			.build());
	}

	private static Component label(String key) {
		return CELang.translate("designer.screen." + key)
			.component();
	}

	private void send(int kind, int argument) {
		PacketDistributor.sendToServer(DesignerAction.button(menu.containerId, kind, argument));
	}

	private void edit(DesignerEditor.Op op, double mouseX, double mouseY) {
		DesignerEditor.Aim aim = view.aim(mouseX, mouseY);
		if (aim != null)
			PacketDistributor.sendToServer(DesignerAction.edit(menu.containerId, op, aim));
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		BenchtopDesignerBlockEntity designer = menu.designer();
		if (drawn != designer.sent() && minecraft != null && minecraft.level != null) {
			drawn = designer.sent();
			view.show(DesignerBuild.view(designer.seen(), minecraft.level));
		}
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF0303036);
		graphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xFF8A7A55);
		for (Slot slot : menu.slots) {
			graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF55555C);
			graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF222226);
		}
		for (PackSize size : PackSize.values())
			sizes.get(size.ordinal()).active = designer.packSize() != size;
		List<BlockPos> marked = new ArrayList<>(designer.report()
			.offenders());
		marked.addAll(designer.report()
			.faulty());
		view.render(graphics, view.aim(mouseX, mouseY), marked);
		graphics.drawString(font, CELang.translate("designer.screen.layer", view.slice() + 1)
			.component(), view.x + 3, view.y + 3, 0xFFB0B0B0);
		status(graphics, designer.report());
	}

	/** What the designer says of the build, under the buttons. */
	private void status(GuiGraphics graphics, DesignerReport report) {
		List<Component> said = new ArrayList<>();
		if (report.empty())
			said.add(label("empty"));
		else if (!report.packs()) {
			said.add(report.cells() < 0 ? label("too_big") : CELang.translate("designer.status." + report.reason()
				.name()
				.toLowerCase(java.util.Locale.ROOT))
				.component());
		} else {
			said.add(CELang.translate("designer.screen.cylinders", report.cylinders())
				.component());
			// What is wrong with a cylinder, as goggles would say it; the cylinders at fault are marked in the view
			int told = 0;
			for (CylinderFault fault : CylinderFault.values())
				if (fault.in(report.faults()) && told++ < FAULTS_TOLD)
					said.add(CELang.translate(fault.langKey())
						.component());
			said.add(CELang.translate("designer.screen.casing", report.cells())
				.component());
			if (report.figures() != null) {
				said.add(CELang.translate("designer.screen.torque", MakerPlateBlockEntity.compact(report.figures()
					.peakTorque()), report.figures()
						.torqueRpm())
					.component());
				said.add(CELang.translate("designer.screen.power", MakerPlateBlockEntity.compact(report.figures()
					.peakPower()), report.figures()
						.powerRpm())
					.component());
			} else
				said.add(label(report.measured() ? "no_power" : report.fuelled() ? "measuring" : "no_fuel"));
		}
		int y = topPos + STATUS_Y;
		for (Component line : said)
			for (FormattedCharSequence part : font.split(line, PANEL_WIDTH)) {
				graphics.drawString(font, part, leftPos + PANEL_X, y, report.packs() ? 0xFFD8D8D8 : 0xFFE0C080);
				y += 9;
			}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		// The controls, on the question mark beside the title
		int help = leftPos + imageWidth - 14, top = topPos + 4;
		graphics.drawString(font, "?", help, top, 0xFFB0B0B0);
		if (mouseX >= help - 3 && mouseX < help + 9 && mouseY >= top - 2 && mouseY < top + 10)
			graphics.renderTooltip(font, font.split(label("help"), 180), mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (view.holds(mouseX, mouseY)) {
			pressed = button;
			moved = 0;
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (pressed >= 0) {
			moved += Math.abs(dragX) + Math.abs(dragY);
			if (moved > DRAG)
				view.camera.turn(dragX, dragY);
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (pressed < 0)
			return super.mouseReleased(mouseX, mouseY, button);
		if (button == pressed && moved <= DRAG)
			edit(switch (button) {
				case 0 -> DesignerEditor.Op.USE;
				case 1 -> hasShiftDown() ? DesignerEditor.Op.TAKE_PART : DesignerEditor.Op.TAKE_BLOCK;
				default -> DesignerEditor.Op.TURN;
			}, mouseX, mouseY);
		pressed = -1;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!view.holds(mouseX, mouseY))
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		// With shift held some systems send the wheel sideways
		double notches = scrollY != 0 ? scrollY : scrollX;
		if (hasShiftDown())
			view.slice((int) Math.signum(notches));
		else
			view.camera.zoom(notches);
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_R && minecraft != null) {
			double mouseX = minecraft.mouseHandler.xpos() * width / minecraft.getWindow()
				.getScreenWidth();
			double mouseY = minecraft.mouseHandler.ypos() * height / minecraft.getWindow()
				.getScreenHeight();
			edit(DesignerEditor.Op.TURN, mouseX, mouseY);
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}
}
