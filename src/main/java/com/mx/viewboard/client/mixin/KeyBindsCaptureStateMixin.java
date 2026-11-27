package com.mx.viewboard.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Capture buffers belong to one binding session, including sessions completed by other screens. */
@Mixin(KeyBindsScreen.class)
public abstract class KeyBindsCaptureStateMixin {
    @Shadow public KeyMapping selectedKey;
    @Shadow private InputConstants.Key lastPressedKey;
    @Shadow private InputConstants.Key lastPressedModifier;
    @Shadow private boolean isLastKeyHeldDown;
    @Shadow private boolean isLastModifierHeldDown;

    @Inject(method = {"keyPressed", "keyReleased", "mouseClicked"}, at = {@At("HEAD"), @At("RETURN")})
    private void viewboard$resetIdleCapture(CallbackInfoReturnable<Boolean> cir) {
        if (this.selectedKey == null) {
            this.lastPressedKey = InputConstants.UNKNOWN;
            this.lastPressedModifier = InputConstants.UNKNOWN;
            this.isLastKeyHeldDown = false;
            this.isLastModifierHeldDown = false;
        }
    }
}
