package com.mx.viewboard.client.mixin;

import com.mx.viewboard.client.tooltip.ViewBoardPopup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class PopupScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void viewboard$scrollPopup(long windowHandle, double horizontal, double vertical, CallbackInfo ci) {
        var minecraft = Minecraft.getInstance();
        var window = minecraft.getWindow();
        if (minecraft.gui.screen() == null || windowHandle != window.handle()) return;
        double x = minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double y = minecraft.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        if (ViewBoardPopup.scroll(minecraft.gui.screen(), x, y, vertical)) ci.cancel();
    }
}
