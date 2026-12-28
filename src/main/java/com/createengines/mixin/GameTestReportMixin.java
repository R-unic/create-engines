package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.SystemReport;
import oshi.SystemInfo;

/**
 * Leaves the hardware out of crash reports in a GameTest run. The game makes a whole report, hardware and all, for every
 * NBT it cannot read, and on Windows each one asks the system about the processor, graphics cards and disks. The codec
 * fuzz test reads hundreds of bad ones on purpose, which held the server for 45 seconds. Only the GameTest runs set the
 * property that turns this on (gradle/compat-rows.gradle); in a game anybody plays, nothing changes.
 */
@Mixin(SystemReport.class)
public abstract class GameTestReportMixin {

	@Inject(method = "putHardware", at = @At("HEAD"), cancellable = true)
	private void createengines$skipHardware(SystemInfo info, CallbackInfo ci) {
		if (Boolean.getBoolean("create_engines.bareCrashReports"))
			ci.cancel();
	}
}
