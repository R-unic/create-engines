package com.createengines.content.pack.designer;

import com.createengines.engine.Diagnosis;

import net.minecraft.core.BlockPos;

/** A cylinder that did not fire on the designer's run of the build, and why. {@code cell} is the designer's cell of its block. */
public record DesignerFinding(BlockPos cell, Diagnosis.Cause cause) {
}
