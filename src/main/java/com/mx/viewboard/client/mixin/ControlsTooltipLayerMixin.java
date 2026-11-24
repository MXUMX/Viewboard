package com.mx.viewboard.client.mixin;

import com.mx.viewboard.client.ViewBoardClientEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draw controls overlays before the screen's final, unclipped tooltip layer. */
@Mixin(Screen.class)
public abstract class ControlsTooltipLayerMixin {
    @Inject(method = "renderWithTooltipAndSubtitles", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
        shift = At.Shift.AFTER))
    private void viewboard$beforeTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if ((Object) this instanceof KeyBindsScreen screen) {
            ViewBoardClientEvents.renderControlsOverlays(screen, graphics, mouseX, mouseY);
        }
    }
    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("HEAD"))
    private void viewboard$beginTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        com.mx.viewboard.client.tooltip.ViewBoardPopup.beginFrame((Screen) (Object) this, mouseX, mouseY);
    }

    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("TAIL"))
    private void viewboard$finishTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        com.mx.viewboard.client.tooltip.ViewBoardPopup.render((Screen) (Object) this, graphics, mouseX, mouseY);
    }
}
