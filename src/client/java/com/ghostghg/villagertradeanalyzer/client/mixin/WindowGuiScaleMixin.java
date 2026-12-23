package com.ghostghg.villagertradeanalyzer.client.mixin;

import com.ghostghg.villagertradeanalyzer.client.GuiScaleOverrideState;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public abstract class WindowGuiScaleMixin {
	@Inject(method = "calculateScale(IZ)I", at = @At("RETURN"), cancellable = true)
	private void villagerTradeAnalyzer$capGuiScale(int maxScale, boolean enforceUnicode, CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(GuiScaleOverrideState.cap(cir.getReturnValue()));
	}
}
