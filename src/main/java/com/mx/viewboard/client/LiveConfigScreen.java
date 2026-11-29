package com.mx.viewboard.client;

import net.minecraft.client.gui.screens.Screen;

/** Keep navigation and user-entered search text when disk settings change. */
public interface LiveConfigScreen {
    Screen configParent();
    void refreshConfig();
    default boolean configAvailable() { return true; }
    default boolean deferConfigReload() { return false; }
}
