package com.arrowclickfx.config;

import com.arrowclickfx.gui.ButtonOnlyClickGuiScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Optional Mod Menu hook — opens custom Button GUI.
 * No Cloth Config. Requires Mod Menu only if present at runtime.
 */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new ButtonOnlyClickGuiScreen();
    }
}
