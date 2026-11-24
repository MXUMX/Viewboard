package com.mx.viewboard.client.mixin;

import com.mx.viewboard.client.KeybindTooltips;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Tooltip.class)
public abstract class ViewBoardTooltipMixin {
    @Inject(method = "toCharSequence", at = @At("HEAD"), cancellable = true)
    private void viewboard$queueOwnedTooltip(Minecraft minecraft, CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
        var lines = KeybindTooltips.ownedTooltipLines((Tooltip) (Object) this, minecraft);
        if (lines != null) {
            cir.setReturnValue(lines);
        }
    }
}
