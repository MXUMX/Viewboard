package com.mx.viewboard.client.mixin;

import com.mx.viewboard.client.tooltip.ViewBoardPopup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Observe capture before native or Controlling input handling completes/cancels it. */
@Mixin(value = KeyBindsScreen.class, priority = 1100)
public abstract class RebindingTooltipMixin {
    @Inject(method = {"keyPressed", "mouseClicked"}, at = @At("HEAD"))
    private void viewboard$beforeBindingInput(CallbackInfoReturnable<Boolean> cir) {
        ViewBoardPopup.noteCapture((Screen) (Object) this);
    }
}
