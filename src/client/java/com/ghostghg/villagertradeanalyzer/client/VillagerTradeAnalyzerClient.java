package com.ghostghg.villagertradeanalyzer.client;

import com.ghostghg.villagertradeanalyzer.VillagerTradeAnalyzer;
import com.ghostghg.villagertradeanalyzer.client.trade.NearbyVillagerTracker;
import com.ghostghg.villagertradeanalyzer.client.trade.TradeScreenDetector;
import com.ghostghg.villagertradeanalyzer.client.trade.VanillaTradePriceMatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.KeyEvent;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;

import java.io.IOException;

public class VillagerTradeAnalyzerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		AnalyzerConfig.load();
		ClientTickEvents.END_CLIENT_TICK.register(GuiScaleOverrideController::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GuiScaleOverrideController.clear(client, GuiScaleOverrideState.Event.DISCONNECT));
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
				Identifier.fromNamespaceAndPath("villager-trade-analyzer", "panel_theme_detection"),
				(ResourceManagerReloadListener) PanelTheme::refreshAuto);
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("villager-trade-analyzer", "main"));
		KeyMapping settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.villager_trade_analyzer.settings", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
		ClientTickEvents.END_CLIENT_TICK.register(client -> { while (settingsKey.consumeClick()) if (client.gui.screen() == null) client.gui.setScreen(new AnalyzerSettingsScreen(null)); });
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof MerchantScreen) {
				GuiScaleOverrideController.tick(client);
				ScreenEvents.remove(screen).register(removed -> GuiScaleOverrideController.clear(client, GuiScaleOverrideState.Event.CLEAR));
				ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> {
				if (settingsKey.matches(event)) {
					GuiScaleOverrideController.clear(client, GuiScaleOverrideState.Event.CLEAR);
					client.gui.setScreen(new AnalyzerSettingsScreen(current));
					return false;
				}
				return true;
				});
			}
		});
		try {
			VanillaTradePriceMatcher priceMatcher = VanillaTradePriceMatcher.load();
			TradeScreenDetector.register(priceMatcher);
			NearbyVillagerTracker.register(priceMatcher);
			VillagerTradeAnalyzer.LOGGER.info(
					"Loaded {} distinct Wiki trade references.",
					priceMatcher.referenceCount()
			);
		} catch (IOException exception) {
			VillagerTradeAnalyzer.LOGGER.error("Could not load the Wiki villager trade references.", exception);
			throw new IllegalStateException("Villager trade reference data could not be loaded.", exception);
		}
	}
}
