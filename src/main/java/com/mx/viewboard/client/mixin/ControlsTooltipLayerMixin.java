package com.mx.viewboard.client.mixin;

import com.mx.viewboard.client.ViewBoardClientEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draw controls overlays before the screen's final, unclipped tooltip layer. */
@Mixin(Screen.class)
public abstract class ControlsTooltipLayerMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
        shift = At.Shift.AFTER))
    private void viewboard$beforeTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if ((Object) this instanceof KeyBindsScreen screen) {
            ViewBoardClientEvents.renderControlsOverlays(screen, graphics, mouseX, mouseY);
        }
    }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void viewboard$beginTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        com.mx.viewboard.client.tooltip.ViewBoardPopup.beginFrame((Screen) (Object) this, mouseX, mouseY);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void viewboard$finishTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        com.mx.viewboard.client.tooltip.ViewBoardPopup.render((Screen) (Object) this, graphics, mouseX, mouseY);
    }
}
