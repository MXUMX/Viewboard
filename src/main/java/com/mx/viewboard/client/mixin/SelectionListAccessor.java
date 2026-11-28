package com.mx.viewboard.client.mixin;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(AbstractSelectionList.class)
public interface SelectionListAccessor {
    @Invoker("getRowTop") int viewboard$rowTop(int index);
    @Invoker("getRowBottom") int viewboard$rowBottom(int index);
    @Invoker("getRowLeft") int viewboard$rowLeft();
}
