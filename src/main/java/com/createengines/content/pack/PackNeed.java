package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CELang;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * One thing in an engine that wants a hand: a worn or failed part, or one that is missing. It is what a Packed Engine's goggles,
 * a Display Link and a computer list, and what a Service Kit or a new part used on a pack goes to ({@link PackService}). A part
 * on the designer is told the same way ({@link DesignerWear}); this adds the missing parts, which a placed engine has to say.
 *
 * @param cell the block it is in, counted from the engine's own corner
 * @param wear how worn it is, 0 to 1; 1 for a failed or missing part
 * @param kit  a Service Kit sets it right, or clears it out of the way; otherwise it takes a new part
 */
public record PackNeed(BlockPos cell, Kind kind, double wear, boolean kit) {

	/** The kinds of {@link DesignerWear.Kind} by the same names, and after the worn ones what stops a cylinder outright. */
	public enum Kind {
		PISTON, ROD, GASKET, PLUG, PLASMA, SEALS, TURBO, BATTERY,
		ROD_THROWN, PISTON_SEIZED, HEAD_BROKEN, HEAD_WARPED, GASKET_BLOWN, SEALS_FAILED, TURBO_FAILED, TURBO_LEAKING,
		NO_PISTON, NO_ROD;

		/** Whether the part has failed or is gone, not only worn. */
		public boolean failure() {
			return ordinal() >= ROD_THROWN.ordinal();
		}

		/** The lower case name, as a computer and the lang keys use it. */
		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		private String langKey() {
			return (this == NO_PISTON || this == NO_ROD ? "pack.need." : "designer.wear.") + id();
		}
	}

	/** How many percent worn, as shown. */
	public int percent() {
		return (int) Math.round(wear * 100);
	}

	/**
	 * Everything among {@code blocks} that wants a hand, failures first and then the most worn. Wear and failures count only in
	 * the wear mode; a missing piston or rod counts either way.
	 */
	public static List<PackNeed> of(Level level, Iterable<BlockPos> blocks, BlockPos corner) {
		List<PackNeed> needs = new ArrayList<>();
		List<DesignerWear> worn = new ArrayList<>();
		for (BlockPos pos : blocks) {
			BlockEntity entity = level.getBlockEntity(pos);
			if (entity == null)
				continue;
			BlockPos cell = pos.subtract(corner);
			if (Tuning.wearMode) {
				worn.clear();
				DesignerWear.read(cell, entity, worn);
				for (DesignerWear part : worn)
					needs.add(new PackNeed(cell, Kind.valueOf(part.kind()
						.name()), part.wear(), part.kit()));
			}
			if (entity instanceof CylinderBlockEntity body && !body.showsThrown()) {
				if (!body.getBlockState()
					.getValue(CylinderBlock.HAS_PISTON))
					needs.add(new PackNeed(cell, Kind.NO_PISTON, 1, false));
				if (!body.getBlockState()
					.getValue(CylinderBlock.HAS_ROD))
					needs.add(new PackNeed(cell, Kind.NO_ROD, 1, false));
			}
		}
		needs.sort(Comparator.comparing((PackNeed need) -> !need.kind()
			.failure())
			.thenComparing(Comparator.comparingDouble(PackNeed::wear)
				.reversed())
			.thenComparing(PackNeed::kind)
			.thenComparing(PackNeed::cell));
		return List.copyOf(needs);
	}

	/**
	 * The list in words, one line for each kind of part and way of putting it right: "Piston 42% worn: use a Service Kit",
	 * "2 x Gasket blown: fit a new one". Without {@code fix}, only what is wrong, for a display board's short rows.
	 */
	public static List<MutableComponent> lines(List<PackNeed> needs, boolean fix) {
		Map<String, List<PackNeed>> groups = new LinkedHashMap<>();
		for (PackNeed need : needs)
			groups.computeIfAbsent(need.kind() + " " + need.kit(), key -> new ArrayList<>())
				.add(need);
		List<MutableComponent> lines = new ArrayList<>(groups.size());
		for (List<PackNeed> group : groups.values()) {
			PackNeed worst = group.get(0);
			Component name = line(worst.kind()
				.langKey());
			MutableComponent what;
			if (worst.kind()
				.failure())
				what = group.size() == 1 ? line(worst.kind()
					.langKey()) : line("designer.wear.many", group.size(), name);
			else
				what = group.size() == 1 ? line("designer.wear.worn", name, worst.percent())
					: line("designer.wear.worn.many", group.size(), name, worst.percent());
			lines.add(fix ? line(worst.kit() ? "designer.wear.use_kit" : "designer.wear.fit_new", what) : what);
		}
		return lines;
	}

	private static MutableComponent line(String key, Object... args) {
		return CELang.translate(key, args)
			.component();
	}

	/** The list as a client is told of it: wear to the whole percent. */
	static ListTag write(List<PackNeed> needs) {
		ListTag list = new ListTag();
		for (PackNeed need : needs) {
			CompoundTag one = new CompoundTag();
			one.putIntArray("Cell", new int[] {need.cell.getX(), need.cell.getY(), need.cell.getZ()});
			one.putString("Kind", need.kind.name());
			one.putInt("Percent", need.percent());
			one.putBoolean("Kit", need.kit);
			list.add(one);
		}
		return list;
	}

	static List<PackNeed> read(CompoundTag tag, String key) {
		ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
		List<PackNeed> needs = new ArrayList<>(list.size());
		for (int i = 0; i < list.size(); i++) {
			CompoundTag one = list.getCompound(i);
			int[] cell = one.getIntArray("Cell");
			for (Kind kind : Kind.values())
				if (cell.length == 3 && kind.name()
					.equals(one.getString("Kind")))
					needs.add(new PackNeed(new BlockPos(cell[0], cell[1], cell[2]), kind, one.getInt("Percent") / 100.0,
						one.getBoolean("Kit")));
		}
		return List.copyOf(needs);
	}
}
