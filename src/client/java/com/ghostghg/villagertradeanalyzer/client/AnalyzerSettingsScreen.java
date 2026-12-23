package com.ghostghg.villagertradeanalyzer.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.platform.InputConstants;
import com.ghostghg.villagertradeanalyzer.VillagerTradeAnalyzer;
import com.ghostghg.villagertradeanalyzer.layout.SettingsLayout;
import com.ghostghg.villagertradeanalyzer.layout.SettingButtonPolicy;
import java.util.ArrayList;
import java.util.List;

/** Dark, flat analyzer preferences screen. All interactive rows remain normal focusable widgets. */
public final class AnalyzerSettingsScreen extends Screen {
	private static final int ACCENT = 0xFF3EE08C, PANEL = 0xD9101010, ROW = 0xD91B1B1B;
	private final Screen parent;
	private boolean behaviorPage;
	private int scroll;
	private SettingsLayout.Result layout;
	private final List<SettingRow> rows = new ArrayList<>();
	private final String version = FabricLoader.getInstance().getModContainer("villager-trade-analyzer")
			.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("unknown");

	public AnalyzerSettingsScreen(Screen parent) { super(Component.translatable("villager_trade_analyzer.settings.title")); this.parent = parent; }

	@Override protected void init() {
		clearWidgets(); rows.clear();
		String[] fields = behaviorPage ? new String[]{"autoBook"}
				: new String[]{"enabled", "tradeSection", "showBookEnchantment", "priceSection", "nearbySection", "connector", "makeRoomForPanel", "panelTheme"};
		boolean warningVisible = !behaviorPage && AnalyzerConfig.get().makeRoomForPanel != AnalyzerConfig.RoomMode.OFF;
		layout = SettingsLayout.create(width, height, fields, behaviorPage, warningVisible, scroll);
		scroll = Math.min(scroll, layout.maxScroll());
		addRenderableWidget(new PageWidget(layout.displayButton(), false));
		addRenderableWidget(new PageWidget(layout.behaviorButton(), true));
		for (SettingsLayout.Row geometry : layout.rows()) {
			SettingRow row = new SettingRow(geometry.rect(), geometry.id());
			row.setRowVisible(geometry.fullyVisible());
			rows.add(row); addRenderableWidget(row);
			if (geometry.id().equals("makeRoomForPanel") && layout.warning() != null
					&& layout.warning().y() >= layout.body().y()
					&& layout.warning().y() + layout.warning().height() <= layout.body().y() + layout.body().height()) {
				Component warning = Component.translatable("villager_trade_analyzer.settings.makeRoomForPanel.warning");
				SettingsLayout.Rect rect = layout.warning();
				addRenderableWidget(new WarningWidget(rect, warning));
			}
		}
		addRenderableWidget(new ActionWidget(layout.resetButton(),
				Component.translatable("villager_trade_analyzer.settings.reset"), () -> { AnalyzerConfig.reset(); scroll = 0; init(); }));
		addRenderableWidget(new ActionWidget(layout.doneButton(),
				Component.translatable("gui.done"), this::onClose));
		VillagerTradeAnalyzer.LOGGER.info("Settings screen init window={}x{} guiScale={} screen={}x{} main={}x{}+{}+{} rows={}",
				minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), minecraft.getWindow().getGuiScale(), width, height,
				layout.main().width(), layout.main().height(), layout.main().x(), layout.main().y(), layout.rows().size());
	}

	@Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractBackground(g, mouseX, mouseY, delta);
		SettingsLayout.Rect sidebar = layout.sidebar(), main = layout.main(), header = layout.header();
		g.fill(0, 0, width, height, 0x55000000);
		g.fill(sidebar.x(), sidebar.y(), sidebar.x() + sidebar.width(), sidebar.y() + sidebar.height(), PANEL);
		g.fill(main.x(), main.y(), main.x() + main.width(), main.y() + main.height(), PANEL);
		g.fill(header.x(), header.y(), header.x() + header.width(), header.y() + header.height(), 0xE6080808);
		g.item(new ItemStack(Items.EMERALD), sidebar.x() + 12, sidebar.y() + 16);
		g.text(font, "Villager Trade", sidebar.x() + 34, sidebar.y() + 13, 0xFFFFFFFF, true);
		g.text(font, "Analyzer", sidebar.x() + 34, sidebar.y() + 27, 0xFFFFFFFF, true);
		g.text(font, version, sidebar.x() + 34, sidebar.y() + 45, 0xFFAAAAAA, true);
		Component page = Component.translatable(behaviorPage ? "villager_trade_analyzer.settings.behavior" : "villager_trade_analyzer.settings.display");
		g.fill(main.x() + 14, main.y() + 9, main.x() + 20, main.y() + 15, ACCENT);
		g.fill(main.x() + 16, main.y() + 7, main.x() + 18, main.y() + 17, ACCENT);
		g.text(font, page, main.x() + 28, main.y() + 7, ACCENT, true);
		if (layout.maxScroll() > 0) {
			g.fill(main.x() + main.width() - 13, layout.body().y(), main.x() + main.width() - 11, layout.body().y() + layout.body().height(), 0xFF383838);
			SettingsLayout.Rect thumb = layout.scrollbar();
			g.fill(thumb.x(), thumb.y(), thumb.x() + thumb.width(), thumb.y() + thumb.height(), ACCENT);
		}
	}

	@Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (layout.maxScroll() > 0 && layout.body().contains(mouseX, mouseY)) {
			scroll = Math.max(0, Math.min(layout.maxScroll(), scroll - (int)Math.signum(verticalAmount) * (layout.rowHeight() + layout.rowGap())));
			init(); return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override public void onClose() { AnalyzerConfig.save(); minecraft.gui.setScreen(parent); }

	private static int x(SettingsLayout.Rect rect) { return rect.x(); }
	private static int y(SettingsLayout.Rect rect) { return rect.y(); }
	private static int w(SettingsLayout.Rect rect) { return rect.width(); }
	private static int h(SettingsLayout.Rect rect) { return rect.height(); }

	private final class PageWidget extends AbstractWidget {
		private final boolean behavior;
		PageWidget(SettingsLayout.Rect rect, boolean behavior) { super(x(rect), y(rect), w(rect), h(rect),
				Component.translatable(behavior ? "villager_trade_analyzer.settings.behavior" : "villager_trade_analyzer.settings.display")); this.behavior = behavior; }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
			boolean selected = behaviorPage == behavior;
			if (selected) { g.fill(getX(), getY(), getX()+getWidth(), getY()+getHeight(), 0x662A2A2A); g.fill(getX(), getY(), getX()+2, getY()+getHeight(), ACCENT); }
			g.text(font, getMessage(), getX()+12, getY()+7, selected ? ACCENT : 0xFFB8B8B8, true);
		}
		@Override public void onClick(MouseButtonEvent event, boolean doubleClick) { behaviorPage = behavior; scroll = 0; init(); }
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { output.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, getMessage()); }
	}

	private final class WarningWidget extends AbstractWidget {
		WarningWidget(SettingsLayout.Rect rect, Component message) { super(x(rect), y(rect), w(rect), h(rect), message); }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
			if (!visible) return;
			g.text(font, "! " + getMessage().getString(), getX(), getY(), 0xFFFFAA00, true);
		}
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { }
	}

	private final class ActionWidget extends AbstractWidget {
		private final Runnable action;
		ActionWidget(SettingsLayout.Rect rect, Component label, Runnable action) { super(x(rect), y(rect), w(rect), h(rect), label); this.action = action; }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
			g.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),isHovered()?0xFF303030:0xFF222222);
			String label=getMessage().getString(); while(!label.isEmpty()&&font.width(label)>getWidth()-12) label=label.substring(0,label.length()-1);
			if(!label.equals(getMessage().getString())) label += "...";
			g.text(font,label,getX()+(getWidth()-font.width(label))/2,getY()+5,0xFFFFFFFF,true);
		}
		@Override public void onClick(MouseButtonEvent event, boolean doubleClick) { action.run(); }
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { output.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, getMessage()); }
	}

	private final class SettingRow extends AbstractWidget {
		private final String field;
		SettingRow(SettingsLayout.Rect rect, String field) { super(x(rect), y(rect), w(rect), h(rect), Component.translatable("villager_trade_analyzer.settings."+field)); this.field=field; }
		private boolean value() { AnalyzerConfig c=AnalyzerConfig.get(); return switch(field) { case "enabled"->c.enabled; case "tradeSection"->c.tradeSection; case "showBookEnchantment"->c.showBookEnchantment; case "priceSection"->c.priceSection; case "nearbySection"->c.nearbySection; case "connector"->c.connector; case "autoBook"->c.autoBook; default->false; }; }
		private boolean dependent() { return !field.equals("enabled") && !field.equals("autoBook") && !AnalyzerConfig.get().enabled; }
		void setRowVisible(boolean visible) { this.visible = visible; }
		@Override protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
			return SettingButtonPolicy.accepts(field, buttonInfo.button(), InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOUSE_BUTTON_RIGHT);
		}
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
			boolean disabled=dependent(); g.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),isHovered()?0xFF292929:ROW);
			if (field.equals("makeRoomForPanel")) {
				int color = disabled ? 0xFF777777 : 0xFFFFFFFF;
				g.text(font, getMessage(), getX()+7, getY()+(getHeight()-font.lineHeight)/2, color, true);
				String value = Component.translatable("villager_trade_analyzer.settings.makeRoomForPanel." + AnalyzerConfig.get().makeRoomForPanel.name().toLowerCase(java.util.Locale.ROOT)).getString();
				g.text(font, value, getX()+getWidth()-font.width(value)-10, getY()+(getHeight()-font.lineHeight)/2, color, true);
				return;
			}
			if (field.equals("panelTheme")) {
				String label=getMessage().getString(); int max=Math.max(0,getWidth()-72);
				while(!label.isEmpty()&&font.width(label)>max) label=label.substring(0,label.length()-1);
				if(!label.equals(getMessage().getString())) label += "...";
				g.text(font,label,getX()+7,getY()+(getHeight()-font.lineHeight)/2,disabled?0xFF777777:0xFFFFFFFF,true);
				String value=Component.translatable("villager_trade_analyzer.settings.theme."+AnalyzerConfig.get().panelTheme.name().toLowerCase(java.util.Locale.ROOT)).getString();
				g.text(font,value,getX()+getWidth()-font.width(value)-10,getY()+(getHeight()-font.lineHeight)/2,disabled?0xFF777777:0xFFFFFFFF,true);
				if(disabled) g.fill(getX()+7,getY()+getHeight()/2,getX()+7+Math.min(max,font.width(label)),getY()+getHeight()/2+1,0xFF777777);
				return;
			}
			int textColor=disabled?0xFF777777:0xFFFFFFFF; String text=getMessage().getString(); int max=Math.max(0,getWidth()-30);
			while (!text.isEmpty() && font.width(text)>max) text=text.substring(0,text.length()-1);
			if (!text.equals(getMessage().getString())) { while(!text.isEmpty()&&font.width(text+"...")>max) text=text.substring(0,text.length()-1); text += "..."; }
			g.text(font,text,getX()+7,getY()+(getHeight()-font.lineHeight)/2,textColor,true);
			if(disabled) g.fill(getX()+7,getY()+getHeight()/2,getX()+7+Math.min(max,font.width(text)),getY()+getHeight()/2+1,0xFF777777);
			int bx=getX()+getWidth()-18, by=getY()+(getHeight()-10)/2; g.fill(bx,by,bx+10,by+10,0xFFD0D0D0); g.fill(bx+1,by+1,bx+9,by+9,0xFF111111);
			if(value()) g.fill(bx+2,by+2,bx+8,by+8,disabled?0xFF555555:ACCENT);
		}
		@Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
			if(field.equals("makeRoomForPanel")) { if (!dependent()) { AnalyzerConfig.RoomMode[] modes=AnalyzerConfig.RoomMode.values(); int i=AnalyzerConfig.get().makeRoomForPanel.ordinal(); AnalyzerConfig.get().makeRoomForPanel=modes[(i+1)%modes.length]; init(); } return; }
			if(field.equals("panelTheme")) {
				if(dependent()) return;
				PanelTheme.Mode[] modes=PanelTheme.Mode.values(); int index=AnalyzerConfig.get().panelTheme.ordinal();
				int direction=SettingButtonPolicy.reversesTheme(event.buttonInfo().button(), InputConstants.MOUSE_BUTTON_RIGHT)?-1:1;
				AnalyzerConfig.get().panelTheme=modes[(index+direction+modes.length)%modes.length]; return;
			}
			if(dependent()) return; AnalyzerConfig c=AnalyzerConfig.get(); switch(field){case "enabled"->c.enabled=!c.enabled;case "tradeSection"->c.tradeSection=!c.tradeSection;case "showBookEnchantment"->c.showBookEnchantment=!c.showBookEnchantment;case "priceSection"->c.priceSection=!c.priceSection;case "nearbySection"->c.nearbySection=!c.nearbySection;case "connector"->c.connector=!c.connector;case "autoBook"->c.autoBook=!c.autoBook;default->{} }
		}
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { output.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, getMessage()); }
	}
}
