package com.mx.viewboard.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finish the native foreground tooltip pass before subsequent UI callbacks. */
@Mixin(Screen.class)
public abstract class ControlsTooltipLayerMixin {
    @Inject(method = "renderWithTooltip", at = @At("TAIL"))
    private void viewboard$finishTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if ((Object) this instanceof KeyBindsScreen) {
            // Submit all foreground tooltip text before later render callbacks can change clipping.
            graphics.flush();
        }
    }
}
