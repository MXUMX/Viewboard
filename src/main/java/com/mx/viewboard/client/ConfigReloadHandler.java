package com.mx.viewboard.client;

import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import com.mx.viewboard.client.mixin.ScreenRefreshAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

public final class ConfigReloadHandler {
    private ConfigReloadHandler() {}

    public static void tick() {
        Minecraft client = Minecraft.getInstance();
        Screen current = client.screen;
        if (client.options == null || (current instanceof KeyBindsScreen controls && controls.selectedKey != null)
            || (current instanceof LiveConfigScreen view && view.deferConfigReload())) return;
        if (!ViewBoardKeybindRules.getInstance().reloadConfigIfChanged()) return;
        Screen screen = current;
        while (screen instanceof LiveConfigScreen view && !view.configAvailable()) screen = view.configParent();
        if (screen != current) {
            client.setScreen(screen);
        } else if (screen instanceof LiveConfigScreen view) {
            view.refreshConfig();
        } else if (screen instanceof KeyBindsScreen) {
            // Use the public initialization lifecycle so loader and other-mod controls are reattached.
            ScreenRefreshAccess access = (ScreenRefreshAccess) screen;
            access.viewboard$clearWidgets();
            access.viewboard$setInitialized(false);
            screen.init(client, screen.width, screen.height);
        }
    }
}
