package com.createengines.forge.shim;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import org.slf4j.Logger;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraftforge.common.crafting.conditions.ICondition;

/**
 * A NeoForge data map, read on 1.20.1 from the same files: {@code data/<namespace>/data_maps/<registry>/<name>.json}, with
 * {@code values} keyed by an id or a {@code #tag}, {@code replace}, per-entry {@code replace} wrappers and {@code remove}.
 * Packs are applied lowest first, as NeoForge does. Tags are matched when asked, so they may load after this. The files are
 * read on the server; a client of a dedicated server is sent the maps that say so ({@link DataMapSync}).
 */
public final class DataMapType<R, T> {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final List<DataMapType<?, ?>> TYPES = new ArrayList<>();

	private final ResourceLocation id;
	private final ResourceKey<Registry<R>> registry;
	private final Codec<T> codec;
	/** How an entry goes to a client, or null for a map only the server reads. */
	private Codec<T> networkCodec;
	private volatile Map<ResourceLocation, T> byId = Map.of();
	private volatile Map<TagKey<R>, T> byTag = Map.of();

	private DataMapType(ResourceLocation id, ResourceKey<Registry<R>> registry, Codec<T> codec) {
		this.id = id;
		this.registry = registry;
		this.codec = codec;
	}

	public static <R, T> Builder<R, T> builder(ResourceLocation id, ResourceKey<Registry<R>> registry, Codec<T> codec) {
		return new Builder<>(new DataMapType<>(id, registry, codec));
	}

	public static final class Builder<R, T> {
		private final DataMapType<R, T> type;

		private Builder(DataMapType<R, T> type) {
			this.type = type;
		}

		public Builder<R, T> synced(Codec<T> networkCodec, boolean mandatory) {
			type.networkCodec = networkCodec;
			return this;
		}

		public DataMapType<R, T> build() {
			return type;
		}
	}

	static synchronized void register(DataMapType<?, ?> type) {
		TYPES.add(type);
	}

	public ResourceLocation id() {
		return id;
	}

	/** The maps a client is sent. */
	public static List<DataMapType<?, ?>> synced() {
		return TYPES.stream()
			.filter(type -> type.networkCodec != null)
			.toList();
	}

	/** Every entry as a client is sent it. */
	public CompoundTag write() {
		CompoundTag ids = new CompoundTag(), tags = new CompoundTag(), all = new CompoundTag();
		byId.forEach((name, value) -> put(ids, name, value));
		byTag.forEach((tag, value) -> put(tags, tag.location(), value));
		all.put("ids", ids);
		all.put("tags", tags);
		return all;
	}

	private void put(CompoundTag into, ResourceLocation name, T value) {
		networkCodec.encodeStart(NbtOps.INSTANCE, value)
			.resultOrPartial(error -> LOGGER.error("Data map {}, entry {} cannot be sent: {}", id, name, error))
			.ifPresent(tag -> into.put(name.toString(), tag));
	}

	/** Takes what a server sent in place of what this map held. An entry that does not read is left out and logged. */
	public void receive(CompoundTag sent) {
		Map<ResourceLocation, T> ids = new HashMap<>();
		Map<TagKey<R>, T> tags = new HashMap<>();
		each(sent.getCompound("ids"), ids::put);
		each(sent.getCompound("tags"), (name, value) -> tags.put(TagKey.create(registry, name), value));
		byId = Map.copyOf(ids);
		byTag = Map.copyOf(tags);
	}

	private void each(CompoundTag from, BiConsumer<ResourceLocation, T> to) {
		for (String key : from.getAllKeys()) {
			ResourceLocation name = ResourceLocation.tryParse(key);
			if (name != null)
				networkCodec.parse(NbtOps.INSTANCE, from.get(key))
					.resultOrPartial(error -> LOGGER.error("Data map {}, entry {} from the server: {}", id, key, error))
					.ifPresent(value -> to.accept(name, value));
		}
	}

	/** The entry for what the holder holds, by its id first and then by the tags it is in; null if neither names it. */
	public T get(Holder<R> holder) {
		T direct = holder.unwrapKey()
			.map(key -> byId.get(key.location()))
			.orElse(null);
		if (direct != null)
			return direct;
		for (Map.Entry<TagKey<R>, T> tagged : byTag.entrySet())
			if (holder.is(tagged.getKey()))
				return tagged.getValue();
		return null;
	}

	static PreparableReloadListener loader(ICondition.IContext conditions) {
		return (ResourceManagerReloadListener) manager -> TYPES.forEach(type -> type.load(manager));
	}

	private void load(ResourceManager manager) {
		Map<ResourceLocation, T> ids = new HashMap<>();
		Map<TagKey<R>, T> tags = new HashMap<>();
		// 1.20.1 names the folder by the registry's path, as NeoForge does for a vanilla registry
		ResourceLocation file = new ResourceLocation(id.getNamespace(),
			"data_maps/" + registry.location()
				.getPath() + "/" + id.getPath() + ".json");
		for (Resource resource : manager.getResourceStack(file)) {
			try (Reader reader = resource.openAsReader()) {
				read(JsonParser.parseReader(reader)
					.getAsJsonObject(), ids, tags);
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Could not read data map {} from pack {}", file, resource.sourcePackId(), e);
			}
		}
		byId = Map.copyOf(ids);
		byTag = Map.copyOf(tags);
	}

	private void read(JsonObject root, Map<ResourceLocation, T> ids, Map<TagKey<R>, T> tags) {
		if (root.has("replace") && root.get("replace")
			.getAsBoolean()) {
			ids.clear();
			tags.clear();
		}
		if (root.has("values"))
			for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("values")
				.entrySet()) {
				String key = entry.getKey();
				boolean tag = key.startsWith("#");
				ResourceLocation name = new ResourceLocation(tag ? key.substring(1) : key);
				JsonElement value = entry.getValue();
				if (value.isJsonObject() && value.getAsJsonObject()
					.has("value"))
					value = value.getAsJsonObject()
						.get("value");
				T parsed = codec.parse(JsonOps.INSTANCE, value)
					.resultOrPartial(error -> LOGGER.error("Data map {}, entry {}: {}", id, key, error))
					.orElse(null);
				if (parsed == null)
					continue;
				if (tag)
					tags.put(TagKey.create(registry, name), parsed);
				else
					ids.put(name, parsed);
			}
		if (root.has("remove"))
			for (JsonElement removed : root.getAsJsonArray("remove")) {
				String key = removed.getAsString();
				if (key.startsWith("#"))
					tags.remove(TagKey.create(registry, new ResourceLocation(key.substring(1))));
				else
					ids.remove(new ResourceLocation(key));
			}
	}
}
