package com.mx.viewboard.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Remove the separate collision stripe without changing whether a binding conflicts. */
@Mixin(KeyBindsList.KeyEntry.class)
public abstract class KeybindConflictStripeMixin {
    @Redirect(method = "renderContent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), require = 1)
    private void viewboard$omitConflictStripe(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
        // Conflict colors and details remain in the key button and tooltip.
    }
}
