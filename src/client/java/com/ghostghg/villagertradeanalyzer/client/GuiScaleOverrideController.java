package com.ghostghg.villagertradeanalyzer.client;

import com.ghostghg.villagertradeanalyzer.VillagerTradeAnalyzer;
import com.ghostghg.villagertradeanalyzer.layout.PanelLayoutPlanner;
import com.ghostghg.villagertradeanalyzer.layout.PanelContentLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;

/** Reconciles the temporary scale with the active screen and current framebuffer size. */
public final class GuiScaleOverrideController {
	private static int lastWidth = -1, lastHeight = -1;
	private static String lastDecision = "";
	private GuiScaleOverrideController() {}
	public static void tick(Minecraft client) {
		boolean resized = client.getWindow().getWidth() != lastWidth || client.getWindow().getHeight() != lastHeight;
		lastWidth = client.getWindow().getWidth(); lastHeight = client.getWindow().getHeight();
		boolean merchant = client.gui.screen() instanceof MerchantScreen;
		AnalyzerConfig config = AnalyzerConfig.get();
		if (!merchant) { if (GuiScaleOverrideState.transition(GuiScaleOverrideState.Event.CLEAR, 0)) client.resizeGui(); return; }
		int before = GuiScaleOverrideState.calculateUncapped(() -> client.getWindow().calculateScale(client.options.guiScale().get(), client.isEnforceUnicode()));
		boolean active = config.enabled && config.makeRoomForPanel == AnalyzerConfig.RoomMode.REDUCE_GUI_SCALE;
		PanelLayoutPlanner.Decision decision = PanelLayoutPlanner.plan(new PanelLayoutPlanner.Input(
				client.getWindow().getWidth(), client.getWindow().getHeight(), before, 276, 166,
				active ? PanelLayoutPlanner.Mode.REDUCE_GUI_SCALE : PanelLayoutPlanner.Mode.OFF, 184, 120,
				PanelContentLayout.SCALE_PLANNING_PANEL_HEIGHT, 12, 8));
		int after = active ? Math.min(before, decision.scale()) : before;
		String key = client.getWindow().getWidth()+"x"+client.getWindow().getHeight()+":"+before+":"+after+":"+config.makeRoomForPanel+":"+decision.placement()+":"+decision.shift();
		if (!key.equals(lastDecision)) {
			VillagerTradeAnalyzer.LOGGER.info("Panel layout window={}x{} scale={}->{} mode={} placement={} shift={}", client.getWindow().getWidth(), client.getWindow().getHeight(), before, after, config.makeRoomForPanel, decision.placement(), decision.shift());
			lastDecision = key;
		}
		boolean changed = after < before ? GuiScaleOverrideState.transition(GuiScaleOverrideState.Event.APPLY, after)
				: GuiScaleOverrideState.transition(GuiScaleOverrideState.Event.CLEAR, 0);
		if (changed || resized && GuiScaleOverrideState.scale() != null) client.resizeGui();
	}
	public static void clear(Minecraft client, GuiScaleOverrideState.Event event) {
		if (GuiScaleOverrideState.transition(event, 0)) client.resizeGui();
	}
}
