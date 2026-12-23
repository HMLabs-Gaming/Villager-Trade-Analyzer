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
import java.util.ArrayList;
import java.util.List;

/** Dark, flat analyzer preferences screen. All interactive rows remain normal focusable widgets. */
public final class AnalyzerSettingsScreen extends Screen {
	private static final int ACCENT = 0xFF3EE08C, PANEL = 0xD9101010, ROW = 0xD91B1B1B;
	private final Screen parent;
	private boolean behaviorPage;
	private int scroll;
	private int left, top, sideWidth, mainX, mainWidth, bodyTop, bodyBottom;
	private int rowHeight = 20, rowGap = 1, contentHeight;
	private boolean scrolling;
	private final List<SettingRow> rows = new ArrayList<>();
	private final String version = FabricLoader.getInstance().getModContainer("villager-trade-analyzer")
			.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("unknown");

	public AnalyzerSettingsScreen(Screen parent) { super(Component.translatable("villager_trade_analyzer.settings.title")); this.parent = parent; }

	@Override protected void init() {
		clearWidgets(); rows.clear();
		int margin = 8, gap = 4;
		left = margin; top = margin;
		int availableW = Math.max(160, width - margin * 2 - gap);
		sideWidth = Math.max(100, Math.min(180, availableW / 3));
		mainX = left + sideWidth + gap; mainWidth = Math.max(60, width - margin - mainX);
		int panelBottom = height - margin;
		bodyTop = top + 28; bodyBottom = panelBottom;
		String[] fields = behaviorPage ? new String[]{"autoBook"}
				: new String[]{"enabled", "tradeSection", "showBookEnchantment", "priceSection", "nearbySection", "connector", "makeRoomForPanel", "panelTheme"};
		int bodySpace = Math.max(0, bodyBottom - bodyTop);
		rowHeight = 20; rowGap = 1;
		contentHeight = fields.length * rowHeight + Math.max(0, fields.length - 1) * rowGap + (behaviorPage ? 0 : 11);
		if (contentHeight > bodySpace) { rowHeight = 16; rowGap = 0; contentHeight = fields.length * rowHeight; }
		scrolling = contentHeight > bodySpace;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - bodySpace)));

		addRenderableWidget(new PageWidget(left, top + 78, sideWidth, 24, false));
		addRenderableWidget(new PageWidget(left, top + 103, sideWidth, 24, true));
		for (int i = 0; i < fields.length; i++) {
			int rowY = bodyTop + i * (rowHeight + rowGap) + (!behaviorPage && i > 6 ? 11 : 0) - scroll;
			SettingRow row = new SettingRow(mainX + 10, rowY, mainWidth - (scrolling ? 28 : 20), rowHeight, fields[i]);
			row.setRowVisible(rowY >= bodyTop && rowY + rowHeight <= bodyBottom);
			rows.add(row); addRenderableWidget(row);
			if (!behaviorPage && i == 6 && AnalyzerConfig.get().makeRoomForPanel != AnalyzerConfig.RoomMode.OFF) {
				Component warning = Component.translatable("villager_trade_analyzer.settings.makeRoomForPanel.warning");
				int warningY = rowY + rowHeight;
				addRenderableWidget(new WarningWidget(row.getX() + 7, warningY, row.getWidth() - 14, warning));
			}
		}
		int footerWidth = sideWidth - 20;
		addRenderableWidget(new ActionWidget(left + 10, panelBottom - 48, footerWidth,
				Component.translatable("villager_trade_analyzer.settings.reset"), () -> { AnalyzerConfig.reset(); init(); }));
		addRenderableWidget(new ActionWidget(left + 10, panelBottom - 24, footerWidth,
				Component.translatable("gui.done"), this::onClose));
	}

	@Override public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		int panelBottom = height - 8;
		g.fill(0, 0, width, height, 0x55000000);
		g.fill(left, top, left + sideWidth, panelBottom, PANEL);
		g.fill(mainX, top, mainX + mainWidth, panelBottom, PANEL);
		g.fill(mainX, top, mainX + mainWidth, top + 24, 0xE6080808);
		g.item(new ItemStack(Items.EMERALD), left + 12, top + 16);
		g.text(font, "Villager Trade", left + 34, top + 13, 0xFFFFFFFF, true);
		g.text(font, "Analyzer", left + 34, top + 27, 0xFFFFFFFF, true);
		g.text(font, version, left + 34, top + 45, 0xFFAAAAAA, true);
		Component page = Component.translatable(behaviorPage ? "villager_trade_analyzer.settings.behavior" : "villager_trade_analyzer.settings.display");
		g.fill(mainX + 14, top + 9, mainX + 20, top + 15, ACCENT);
		g.fill(mainX + 16, top + 7, mainX + 18, top + 17, ACCENT);
		g.text(font, page, mainX + 28, top + 7, ACCENT, true);
		if (scrolling) {
			int trackX = mainX + mainWidth - 13, trackHeight = Math.max(1, bodyBottom - bodyTop);
			g.fill(trackX, bodyTop, trackX + 2, bodyBottom, 0xFF383838);
			int thumbHeight = Math.max(10, trackHeight * trackHeight / Math.max(trackHeight, contentHeight));
			int maxScroll = Math.max(1, contentHeight - trackHeight);
			int thumbY = bodyTop + (trackHeight - thumbHeight) * scroll / maxScroll;
			g.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, ACCENT);
		}
	}

	@Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (scrolling && mouseX >= mainX && mouseX < mainX + mainWidth && mouseY >= bodyTop && mouseY < bodyBottom) {
			scroll = Math.max(0, Math.min(contentHeight - (bodyBottom - bodyTop),
					scroll - (int)Math.signum(verticalAmount) * (rowHeight + rowGap)));
			init(); return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override public void onClose() { AnalyzerConfig.save(); minecraft.gui.setScreen(parent); }

	private final class PageWidget extends AbstractWidget {
		private final boolean behavior;
		PageWidget(int x, int y, int w, int h, boolean behavior) { super(x, y, w, h,
				Component.translatable(behavior ? "villager_trade_analyzer.settings.behavior" : "villager_trade_analyzer.settings.display")); this.behavior = behavior; }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			boolean selected = behaviorPage == behavior;
			if (selected) { g.fill(getX(), getY(), getX()+getWidth(), getY()+getHeight(), 0x662A2A2A); g.fill(getX(), getY(), getX()+2, getY()+getHeight(), ACCENT); }
			g.text(font, getMessage(), getX()+12, getY()+7, selected ? ACCENT : 0xFFB8B8B8, true);
		}
		@Override public void onClick(MouseButtonEvent event, boolean doubleClick) { behaviorPage = behavior; scroll = 0; init(); }
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { output.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, getMessage()); }
	}

	private final class WarningWidget extends AbstractWidget {
		WarningWidget(int x, int y, int w, Component message) { super(x, y, w, 10, message); }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			if (!visible) return;
			g.text(font, "! " + getMessage().getString(), getX(), getY(), 0xFFFFAA00, true);
		}
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { }
	}

	private final class ActionWidget extends AbstractWidget {
		private final Runnable action;
		ActionWidget(int x, int y, int w, Component label, Runnable action) { super(x, y, w, 20, label); this.action = action; }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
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
		SettingRow(int x, int y, int w, int h, String field) { super(x,y,w,h, Component.translatable("villager_trade_analyzer.settings."+field)); this.field=field; }
		private boolean value() { AnalyzerConfig c=AnalyzerConfig.get(); return switch(field) { case "enabled"->c.enabled; case "tradeSection"->c.tradeSection; case "showBookEnchantment"->c.showBookEnchantment; case "priceSection"->c.priceSection; case "nearbySection"->c.nearbySection; case "connector"->c.connector; default->c.autoBook; }; }
		private boolean dependent() { return !field.equals("enabled") && !field.equals("autoBook") && !AnalyzerConfig.get().enabled; }
		void setRowVisible(boolean visible) { this.visible = visible; }
		@Override protected boolean isValidClickButton(MouseButtonInfo buttonInfo) { return buttonInfo.isLeftMouse() || field.equals("panelTheme") && buttonInfo.isRightMouse(); }
		@Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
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
			if(field.equals("makeRoomForPanel")) { if (!dependent()) { AnalyzerConfig.RoomMode[] modes=AnalyzerConfig.RoomMode.values(); int i=AnalyzerConfig.get().makeRoomForPanel.ordinal(); AnalyzerConfig.get().makeRoomForPanel=modes[(i+1)%modes.length]; } return; }
			if(field.equals("panelTheme")) {
				if(dependent()) return;
				PanelTheme.Mode[] modes=PanelTheme.Mode.values(); int index=AnalyzerConfig.get().panelTheme.ordinal();
				int delta=event.buttonInfo().isRightMouse()?-1:1;
				AnalyzerConfig.get().panelTheme=modes[(index+delta+modes.length)%modes.length]; return;
			}
			if(dependent()) return; AnalyzerConfig c=AnalyzerConfig.get(); switch(field){case "enabled"->c.enabled=!c.enabled;case "tradeSection"->c.tradeSection=!c.tradeSection;case "showBookEnchantment"->c.showBookEnchantment=!c.showBookEnchantment;case "priceSection"->c.priceSection=!c.priceSection;case "nearbySection"->c.nearbySection=!c.nearbySection;case "connector"->c.connector=!c.connector;default->c.autoBook=!c.autoBook;}
		}
		@Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { output.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, getMessage()); }
	}
}
