package com.mx.viewboard.client.mixin;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(KeyBindsList.KeyEntry.class)
public interface KeyEntryAccessor {
    @Accessor("name") Component viewboard$name();
    @Accessor("hasCollision") void viewboard$setCollision(boolean collision);
    @Accessor("key") KeyMapping viewboard$mapping();
    @Accessor("changeButton") Button viewboard$changeButton();
    @Accessor("resetButton") Button viewboard$resetButton();
}
