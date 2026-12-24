package com.createengines.content.pack.assembly;

import com.createengines.content.pack.PackSize;

import net.minecraft.world.item.Item;

/**
 * The empty casing an engine of one size is packed into. Packing uses one up and unpacking gives it back; a Deployer holding an
 * Engine Plan of the same size to it starts an assembly.
 */
public class PackCasingItem extends Item {

	private final PackSize size;

	public PackCasingItem(Properties properties, PackSize size) {
		super(properties);
		this.size = size;
	}

	public PackSize size() {
		return size;
	}
}
