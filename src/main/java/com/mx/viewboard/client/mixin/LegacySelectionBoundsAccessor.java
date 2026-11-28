package com.mx.viewboard.client.mixin;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(AbstractSelectionList.class)
public interface LegacySelectionBoundsAccessor {
    @Accessor("x0") int viewboard$left();
    @Accessor("x1") int viewboard$right();
    @Accessor("y0") int viewboard$top();
    @Accessor("y1") int viewboard$bottom();
}
