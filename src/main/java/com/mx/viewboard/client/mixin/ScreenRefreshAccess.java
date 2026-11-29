package com.mx.viewboard.client.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Screen.class)
public interface ScreenRefreshAccess {
    @Invoker("clearWidgets")
    void viewboard$clearWidgets();

    @Accessor("initialized")
    void viewboard$setInitialized(boolean initialized);
}
