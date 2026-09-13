package com.mx.viewboard.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public abstract class KeyMappingModifierMixin {
    @Inject(method = "click", at = @At("TAIL"))
    private static void viewboard$filterClick(InputConstants.Key key, CallbackInfo ci) {
        if (!ViewBoardKeybindRules.getInstance().config().groupsEnabled()) {
            return;
        }
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (!ViewBoardKeybindRules.getInstance().allowsInput(mapping, key)) {
                KeyMappingAccessor accessor = (KeyMappingAccessor) mapping;
                accessor.viewboard$setClickCount(Math.max(0, accessor.viewboard$getClickCount() - 1));
            }
        }
    }

    @Inject(method = "set", at = @At("TAIL"))
    private static void viewboard$filterDown(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (!ViewBoardKeybindRules.getInstance().config().groupsEnabled()) {
            return;
        }
        ViewBoardKeybindRules rules = ViewBoardKeybindRules.getInstance();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if ((down && !rules.allowsInput(mapping, key))
                || (mapping.isDown() && !rules.allowsCurrentModifiers(mapping))) {
                mapping.setDown(false);
            }
        }
    }

    @Inject(method = "setAll", at = @At("TAIL"))
    private static void viewboard$filterSetAll(CallbackInfo ci) {
        if (!ViewBoardKeybindRules.getInstance().config().groupsEnabled()) {
            return;
        }
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (!ViewBoardKeybindRules.getInstance().allowsCurrentModifiers(mapping)) {
                mapping.setDown(false);
            }
        }
    }
}
