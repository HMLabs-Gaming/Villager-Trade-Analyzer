package com.ghostghg.villagertradeanalyzer.client;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screens.Screen;
public final class ModMenuIntegration implements ModMenuApi {
 @Override public com.terraformersmc.modmenu.api.ConfigScreenFactory<?> getModConfigScreenFactory(){ return AnalyzerSettingsScreen::new; }
}
