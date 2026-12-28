package dev.chililisoup.creativecraftingmenus.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.chililisoup.creativecraftingmenus.config.ModConfig;
import org.jetbrains.annotations.NotNull;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public @NotNull ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parentScreen -> ModConfig.HANDLER.instance().generateScreen(parentScreen);
    }
}
