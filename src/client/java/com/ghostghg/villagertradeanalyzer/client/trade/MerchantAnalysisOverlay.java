package com.ghostghg.villagertradeanalyzer.client.trade;

import com.ghostghg.villagertradeanalyzer.client.mixin.AbstractContainerScreenAccessor;
import com.ghostghg.villagertradeanalyzer.client.mixin.MerchantScreenAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.ghostghg.villagertradeanalyzer.client.AnalyzerConfig;
import com.ghostghg.villagertradeanalyzer.client.PanelTheme;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** Vanilla-styled analysis panel rendered beside the merchant container. */
public final class MerchantAnalysisOverlay {
	private static final int PREFERRED_WIDTH = 184;
	private static final int MIN_WIDTH = 120;
	private static final int GAP = 12;
	private static final int MARGIN = 4;
	private static final Identifier TRADE_ARROW = Identifier.withDefaultNamespace("container/villager/trade_arrow");
	private static final Map<Screen, Integer> SCROLL = new WeakHashMap<>();

	private MerchantAnalysisOverlay() {
	}

	public static void register(Screen screen) {
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterForeground(screen)
				.register(MerchantAnalysisOverlay::render);
		net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseScroll(screen)
				.register((current, mouseX, mouseY, horizontalAmount, verticalAmount) ->
						!handleMouseScroll(current, mouseX, mouseY, verticalAmount));
	}

	private static void render(Screen screen, GuiGraphicsExtractor g) {
		if (!(screen instanceof MerchantScreen merchantScreen)) return;
		AnalyzerConfig config = AnalyzerConfig.get();
		PanelTheme theme = PanelTheme.active();
		if (!config.enabled || (!config.tradeSection && !config.priceSection && !config.nearbySection)) return;
		List<TradeOfferSnapshot> offers = TradeOfferReader.getCurrentOffers();
		MerchantScreenAccessor merchant = (MerchantScreenAccessor) (Object) merchantScreen;
		int selected = merchant.villagerTradeAnalyzer$getSelectedOfferIndex();
		if (selected < 0 || selected >= offers.size()) return;

		AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) (Object) merchantScreen;
		TradeOfferSnapshot offer = offers.get(selected);
		Font font = screen.getFont();
		List<VillagerTradeComparator.BetterOffer> nearby = nearbyOffers(offer);
		Layout layout = computeLayout(screen.width, screen.height,
				frame.villagerTradeAnalyzer$getLeftPos(), frame.villagerTradeAnalyzer$getTopPos(),
				frame.villagerTradeAnalyzer$getImageWidth(), frame.villagerTradeAnalyzer$getImageHeight(),
				width -> contentHeight(font, width, offer, nearby, false),
				width -> contentHeight(font, width, offer, nearby, true));
		if (layout == null) return;

		PanelContent content = createContent(font, layout.width(), offer, nearby, layout.compact());
		int contentHeight = content.height();
		int maxScroll = Math.max(0, contentHeight - layout.viewportHeight());
		int scroll = Math.max(0, Math.min(maxScroll, SCROLL.getOrDefault(screen, 0)));
		SCROLL.put(screen, scroll);
		int outerHeight = layout.viewportHeight() + 2;
		drawPanel(g, layout.x(), layout.y(), layout.width(), outerHeight, theme);
		drawHeader(g, font, layout.x(), layout.y(), layout.width(), theme);
		int bodyX = layout.x() + 5;
		int bodyY = layout.y() + font.lineHeight + 11;
		g.enableScissor(layout.x() + 2, bodyY, layout.x() + layout.width() - 2,
				layout.y() + outerHeight - 2);
		int contentY = bodyY - scroll;
		if (config.tradeSection) { contentY = drawTrade(g, font, bodyX, contentY, layout.width() - 10, offer, layout.compact(), theme); contentY += 4; }
		if (config.priceSection) { contentY = drawPriceAnalysis(g, font, bodyX, contentY, layout.width() - 10, offer, layout.compact(), content.price(), theme); contentY += 4; }
		if (config.nearbySection) drawNearbyOffers(g, font, bodyX, contentY, layout.width() - 10, offer, nearby, layout.compact(), content.nearby(), theme);
		g.disableScissor();
		if (config.connector && layout.leftOfFrame() && !layout.compact()) {
			ScrollableLayout tradeArea = merchant.villagerTradeAnalyzer$getTradeArea();
			int tradeTop = tradeArea.getY();
			int selectedTop = tradeTop + selected * 20 - (int) Math.round(tradeArea.getScrollAmount());
			if (selectedTop + 20 > tradeTop && selectedTop < tradeTop + tradeArea.getHeight()) {
				int targetY = selectedTop + 10;
				int tradeSectionY = bodyY - scroll + font.lineHeight + 3 + (config.tradeSection ? 12 : 0);
				drawConnector(g, layout.x() + layout.width(), tradeSectionY, frame.villagerTradeAnalyzer$getLeftPos() + 5, targetY, theme);
			}
		}
	}

	/** Pure geometry decision. A returned rectangle is always inside the window and disjoint from the merchant frame. */
	private static Layout computeLayout(
			int screenWidth, int screenHeight, int leftPos, int topPos, int imageWidth, int imageHeight,
				java.util.function.IntUnaryOperator normalContentHeight,
				java.util.function.IntUnaryOperator compactContentHeight) {
		int frameRight = leftPos + imageWidth;
		int frameBottom = topPos + imageHeight;
		int rightSpace = Math.max(0, screenWidth - MARGIN - (frameRight + GAP));
		int leftSpace = Math.max(0, leftPos - GAP - MARGIN);
		boolean leftSide = leftSpace >= MIN_WIDTH || rightSpace < MIN_WIDTH;
		int sideSpace = leftSide ? leftSpace : rightSpace;
		if (sideSpace >= MIN_WIDTH) {
			int width = Math.min(PREFERRED_WIDTH, sideSpace);
			int content = normalContentHeight.applyAsInt(width);
			int viewport = Math.min(content, Math.max(0, screenHeight - 2 * MARGIN - 2));
			if (viewport > 0) {
				int x = leftSide ? leftPos - GAP - width : frameRight + GAP;
				int y = clamp(topPos, MARGIN, screenHeight - viewport - 2 - MARGIN);
				return checkedLayout(screenWidth, screenHeight, leftPos, topPos, imageWidth, imageHeight,
						x, y, width, viewport, false, leftSide);
			}
		}

		int windowWidth = screenWidth - 2 * MARGIN;
		int belowSpace = screenHeight - (frameBottom + GAP) - MARGIN;
		int aboveSpace = topPos - GAP - MARGIN;
		if (windowWidth >= MIN_WIDTH && Math.max(belowSpace, aboveSpace) > 0) {
			int width = Math.min(PREFERRED_WIDTH, windowWidth);
			int content = normalContentHeight.applyAsInt(width);
			int available = Math.max(belowSpace, aboveSpace) - 2;
			int viewport = Math.min(content, available);
			if (viewport > 0) {
				int x = clamp(leftPos + (imageWidth - width) / 2, MARGIN, screenWidth - width - MARGIN);
				int y = belowSpace >= aboveSpace ? frameBottom + GAP : topPos - GAP - viewport - 2;
				return checkedLayout(screenWidth, screenHeight, leftPos, topPos, imageWidth, imageHeight,
						x, y, width, viewport, false, false);
			}
		}

		// Final compact fallback may use a narrow side or either vertical gap, while still
		// passing through the same hard window-boundary and non-intersection check.
		int compactWidth = Math.min(PREFERRED_WIDTH, windowWidth);
		boolean compactLeft = leftSpace >= 80 || rightSpace < 80;
		int compactSideSpace = compactLeft ? leftSpace : rightSpace;
		if (compactSideSpace >= 80) {
			int width = Math.min(compactWidth, compactSideSpace);
			int content = compactContentHeight.applyAsInt(width);
			int viewport = Math.min(content, screenHeight - 2 * MARGIN - 2);
			if (width >= 80 && viewport > 0) {
				int x = compactLeft ? leftPos - GAP - width : frameRight + GAP;
				int y = clamp(topPos, MARGIN, screenHeight - viewport - 2 - MARGIN);
				Layout result = checkedLayout(screenWidth, screenHeight, leftPos, topPos, imageWidth, imageHeight,
						x, y, width, viewport, true, compactLeft);
				if (result != null) return result;
			}
		}
		if (compactWidth >= 80) {
			int compactContent = compactContentHeight.applyAsInt(compactWidth);
			int available = Math.max(belowSpace, aboveSpace) - 2;
			int viewport = Math.min(compactContent, available);
			if (viewport > 0) {
				int x = clamp(leftPos + (imageWidth - compactWidth) / 2,
						MARGIN, screenWidth - compactWidth - MARGIN);
				int y = belowSpace >= aboveSpace ? frameBottom + GAP : topPos - GAP - viewport - 2;
				Layout result = checkedLayout(screenWidth, screenHeight, leftPos, topPos, imageWidth, imageHeight,
						x, y, compactWidth, viewport, true, false);
				if (result != null) return result;
			}
		}
		return null;
	}

	private static Layout checkedLayout(int sw, int sh, int left, int top, int iw, int ih,
			int x, int y, int width, int viewport, boolean compact, boolean leftOfFrame) {
		int right = x + width;
		int bottom = y + viewport + 2;
		boolean intersects = x < left + iw && right > left && y < top + ih && bottom > top;
		if (x < MARGIN || y < MARGIN || right > sw - MARGIN || bottom > sh - MARGIN || intersects) return null;
		return new Layout(x, y, width, viewport, compact, leftOfFrame);
	}

	public static boolean handleMouseScroll(Screen screen, double mouseX, double mouseY, double amount) {
		if (!(screen instanceof MerchantScreen merchantScreen)) return false;
		AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) (Object) merchantScreen;
		MerchantScreenAccessor merchant = (MerchantScreenAccessor) (Object) merchantScreen;
		List<TradeOfferSnapshot> offers = TradeOfferReader.getCurrentOffers();
		int selected = merchant.villagerTradeAnalyzer$getSelectedOfferIndex();
		if (selected < 0 || selected >= offers.size()) return false;
		Font font = screen.getFont();
		TradeOfferSnapshot offer = offers.get(selected);
		List<VillagerTradeComparator.BetterOffer> nearby = nearbyOffers(offer);
		Layout layout = computeLayout(screen.width, screen.height, frame.villagerTradeAnalyzer$getLeftPos(),
				frame.villagerTradeAnalyzer$getTopPos(), frame.villagerTradeAnalyzer$getImageWidth(),
				frame.villagerTradeAnalyzer$getImageHeight(),
				width -> contentHeight(font, width, offer, nearby, false),
				width -> contentHeight(font, width, offer, nearby, true));
		if (layout == null) return false;
		int content = contentHeight(font, layout.width(), offer, nearby, layout.compact());
		if (content <= layout.viewportHeight() || mouseX < layout.x() || mouseX >= layout.x() + layout.width()
				|| mouseY < layout.y() || mouseY >= layout.y() + layout.viewportHeight() + 2) return false;
		int maxScroll = content - layout.viewportHeight();
		int next = clamp(SCROLL.getOrDefault(screen, 0) - (int) Math.signum(amount) * 18, 0, maxScroll);
		SCROLL.put(screen, next);
		return true;
	}

	private static int contentHeight(Font font, int width, TradeOfferSnapshot offer,
			List<VillagerTradeComparator.BetterOffer> nearby, boolean compact) {
		return createContent(font, width, offer, nearby, compact).height();
	}

	private static PanelContent createContent(Font font, int width, TradeOfferSnapshot offer,
			List<VillagerTradeComparator.BetterOffer> nearby, boolean compact) {
		int priceTextWidth = Math.max(1, width - 22);
		String current = "Current " + offer.priceModifiers().currentInputCount()
				+ "   Base " + offer.priceModifiers().baseInputCount();
		String wiki = offer.originalPriceRating().map(r -> "Wiki " + r.wikiRange().description())
				.orElse("Wiki range unavailable");
		List<String> priceLines = compact ? List.of()
				: wrapLines(font, current, priceTextWidth);
		List<String> wikiLines = compact ? List.of()
				: wrapLines(font, wiki, priceTextWidth);
		int priceBoxHeight = compact ? 22
				: font.lineHeight + 13 + (priceLines.size() + wikiLines.size()) * (font.lineHeight + 1);

		int nearbyTextWidth = Math.max(1, width - (compact ? 12 : 38));
		List<List<String>> rows = nearby.stream().map(better -> wrapLines(font,
				better.currentPrice() + " now (base " + better.basePrice() + ") · " + better.cheaperBy() + " fewer",
				nearbyTextWidth)).toList();
		String emptyMessage = TradeOfferReader.getCurrentVillager().isEmpty()
				? "Open this trade to compare" : "No better offers nearby";
		List<String> emptyLines = nearby.isEmpty() ? wrapLines(font, emptyMessage, Math.max(1, width - 12)) : List.of();
		int nearbyBoxHeight;
		if (compact) {
			nearbyBoxHeight = Math.max(20, 6 + (nearby.isEmpty() ? emptyLines.size() : rows.get(0).size())
					* (font.lineHeight + 1));
		} else if (nearby.isEmpty()) {
			nearbyBoxHeight = 6 + emptyLines.size() * (font.lineHeight + 1);
		} else {
			nearbyBoxHeight = 6 + rows.stream()
					.mapToInt(lines -> Math.max(20, lines.size() * (font.lineHeight + 1) + 2)).sum();
		}

		int sectionTitle = font.lineHeight + 3;
			AnalyzerConfig c = AnalyzerConfig.get();
		int tradeHeight = 24;
		if (c.showBookEnchantment && offer.output().itemId().equals("minecraft:enchanted_book") && !offer.output().storedEnchantments().isEmpty()) {
			tradeHeight += wrapLines(font, offer.output().storedEnchantments().stream().map(StoredEnchantmentSnapshot::fullName).collect(java.util.stream.Collectors.joining(", ")), Math.max(1, width - 18)).size() * (font.lineHeight + 1) + 2;
		}
		int bodyHeight = (c.tradeSection ? sectionTitle + tradeHeight + 4 : 0)
				+ (c.priceSection ? sectionTitle + priceBoxHeight + (c.nearbySection ? 4 : 0) : 0)
				+ (c.nearbySection ? sectionTitle + nearbyBoxHeight : 0);
		return new PanelContent(font.lineHeight + 11 + bodyHeight + 2,
				new PriceContent(priceLines, wikiLines, priceBoxHeight),
				new NearbyContent(rows, emptyLines, nearbyBoxHeight));
	}

	private static List<String> wrapLines(Font font, String text, int width) {
		if (width <= 0 || text.isBlank()) return List.of("");
		String safe = java.util.Arrays.stream(text.trim().split("\\s+"))
				.map(word -> font.width(word) > width ? truncate(font, word, width) : word)
				.collect(java.util.stream.Collectors.joining(" "));
		return font.split(Component.literal(safe), width).stream()
				.map(MerchantAnalysisOverlay::plain).toList();
	}

	private static List<VillagerTradeComparator.BetterOffer> nearbyOffers(TradeOfferSnapshot offer) {
		return TradeOfferReader.getCurrentVillager()
				.map(v -> VillagerTradeComparator.compareWithNearbyVillagers(offer, v.id()).betterOffers())
				.orElse(List.of());
	}

	private static void drawPanel(GuiGraphicsExtractor g, int x, int y, int width, int height, PanelTheme theme) {
		g.fill(x, y, x + width, y + height, theme.outline());
		g.fill(x + 1, y + 1, x + width - 1, y + height - 1, theme.panel());
		g.fill(x + 1, y + 1, x + width - 1, y + 2, theme.bevelHigh());
		g.fill(x + 1, y + 1, x + 2, y + height - 1, theme.bevelHigh());
		g.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, theme.bevelLow());
		g.fill(x + width - 2, y + 1, x + width - 1, y + height - 1, theme.bevelLow());
		g.fill(x, y, x + 2, y + 1, theme.outline());
		g.fill(x + width - 2, y, x + width, y + 1, theme.outline());
	}

	private static void drawHeader(GuiGraphicsExtractor g, Font font, int x, int y, int width, PanelTheme theme) {
		g.text(font, "Trade Analyzer", x + 7, y + 5, theme.title(), false);
		g.fill(x + 5, y + font.lineHeight + 7, x + width - 5, y + font.lineHeight + 8, theme.separator());
		if (theme == PanelTheme.DARK) g.fill(x + 5, y + font.lineHeight + 8, x + width - 5, y + font.lineHeight + 9, theme.separatorLow());
	}

	private static int drawTrade(GuiGraphicsExtractor g, Font font, int x, int y, int width,
			TradeOfferSnapshot offer, boolean compact, PanelTheme theme) {
		drawSectionHeading(g, font, "Trade", x + 2, y, theme);
		int boxY = y + font.lineHeight + 3;
		AnalyzerConfig config = AnalyzerConfig.get();
		List<StoredEnchantmentSnapshot> enchantments = config.showBookEnchantment && offer.output().itemId().equals("minecraft:enchanted_book") ? offer.output().storedEnchantments() : List.of();
		List<String> enchantmentLines = enchantments.isEmpty() ? List.of() : wrapLines(font,
				enchantments.stream().map(StoredEnchantmentSnapshot::fullName).collect(java.util.stream.Collectors.joining(", ")), Math.max(1, width - 12));
		int boxHeight = 24 + enchantmentLines.size() * (font.lineHeight + 1) + (enchantmentLines.isEmpty() ? 0 : 2);
		drawInsetBox(g, x, boxY, width, boxHeight, false, theme);
		g.enableScissor(x + 1, boxY + 1, x + width - 1, boxY + boxHeight - 1);
		if (compact && width < 112) {
			drawInsetText(g, font, truncate(font, offer.description().replace(" -> ", " → "), width - 12),
				x + 5, boxY + 5, theme.text(), true);
			int compactEnchantmentY = boxY + 25;
			for (int i = 0; i < enchantments.size(); i++) {
				StoredEnchantmentSnapshot enchantment = enchantments.get(i);
				for (String line : wrapLines(font, enchantment.fullName() + (i + 1 < enchantments.size() ? "," : ""), Math.max(1, width - 12))) {
					drawInsetText(g, font, line, x + 5, compactEnchantmentY, enchantment.curse() ? theme.ratingBad() : theme.text(), true);
					compactEnchantmentY += font.lineHeight + 1;
				}
			}
			g.disableScissor();
			return boxY + boxHeight;
		}
		int slotX = x + 6;
		int slotY = boxY + 3;
		for (int i = 0; i < offer.inputs().size(); i++) {
			drawSlot(g, font, offer.inputs().get(i).stack(), slotX, slotY, theme);
			slotX += 22;
			if (i == 0 && offer.inputs().size() > 1) {
				g.text(font, "+", slotX, slotY + 4, theme.plus(), false);
				slotX += 12;
			}
		}
		g.blitSprite(GuiPipeline.TEXTURED, TRADE_ARROW, slotX + 1, slotY + 5, 10, 9);
		slotX += 14;
		drawSlot(g, font, offer.output().stack(), slotX, slotY, theme);
		int enchantY = boxY + 25;
		for (int i = 0; i < enchantments.size(); i++) {
			StoredEnchantmentSnapshot enchantment = enchantments.get(i);
			String label = enchantment.fullName() + (i + 1 < enchantments.size() ? "," : "");
			for (String line : wrapLines(font, label, Math.max(1, width - 12))) {
				drawInsetText(g, font, line, x + 5, enchantY, enchantment.curse() ? theme.ratingBad() : theme.text(), true);
				enchantY += font.lineHeight + 1;
			}
		}
		g.disableScissor();
		return boxY + boxHeight;
	}

	private static int drawPriceAnalysis(GuiGraphicsExtractor g, Font font, int x, int y, int width,
			TradeOfferSnapshot offer, boolean compact, PriceContent content, PanelTheme theme) {
		drawSectionHeading(g, font, "Price analysis", x + 2, y, theme);
		Optional<TradeOfferSnapshot.OriginalPriceRating> rating = offer.originalPriceRating();
		String label = rating.map(value -> switch (value.rating()) {
			case PERFECT -> "Perfect price";
			case GOOD -> "Good deal";
			case NORMAL -> "Fair price";
			case BAD -> "Expensive";
		}).orElse("No wiki match");
		String prices = "Current " + offer.priceModifiers().currentInputCount()
				+ "  Base " + offer.priceModifiers().baseInputCount();
		String wiki = rating.map(value -> "Wiki " + value.wikiRange().description()).orElse("Wiki range unavailable");
		int inner = width - 12;
		List<String> lines = content.priceLines();
		List<String> wikiLines = content.wikiLines();
		int boxY = y + font.lineHeight + 3;
		int boxHeight = content.height();
		drawInsetBox(g, x, boxY, width, boxHeight, false, theme);
		g.enableScissor(x + 1, boxY + 1, x + width - 1, boxY + boxHeight - 1);
		int fieldWidth = Math.min(inner, font.width(label) + 10);
		int fieldX = x + 5;
		int fieldY = boxY + 4;
		g.fill(fieldX, fieldY, fieldX + fieldWidth, fieldY + font.lineHeight + 4, theme.ratingBorderHigh());
		g.fill(fieldX + 1, fieldY + 1, fieldX + fieldWidth - 1, fieldY + font.lineHeight + 3, theme.ratingField());
		int ratingColor = rating.map(value -> switch (value.rating()) {
			case PERFECT, GOOD -> theme.ratingPerfect();
			case NORMAL -> theme.ratingNormal();
			case BAD -> theme.ratingBad();
		}).orElse(theme.ratingUnavailable());
		g.fill(fieldX, fieldY + font.lineHeight + 3, fieldX + fieldWidth, fieldY + font.lineHeight + 4, theme.ratingBorderLow());
		g.fill(fieldX + fieldWidth - 1, fieldY, fieldX + fieldWidth, fieldY + font.lineHeight + 4, theme.ratingBorderLow());
		g.text(font, truncate(font, label, fieldWidth - 8), fieldX + 4, fieldY + 2, ratingColor, true);
		if (compact) {
			String currentPrice = "Now " + offer.priceModifiers().currentInputCount() + "/" + offer.priceModifiers().baseInputCount();
			int priceX = fieldX + fieldWidth + 5;
			int color = offer.priceModifiers().currentInputCount() < offer.priceModifiers().baseInputCount()
					? theme.good() : offer.priceModifiers().currentInputCount() > offer.priceModifiers().baseInputCount() ? theme.bad() : theme.text();
			drawInsetText(g, font, truncate(font, currentPrice, x + width - 5 - priceX), priceX, fieldY + 2, color, true);
			g.disableScissor();
			return boxY + boxHeight;
		}
		int textY = fieldY + font.lineHeight + 7;
		for (String line : lines) {
			int delta = offer.priceModifiers().currentInputCount() - offer.priceModifiers().baseInputCount();
			int color = delta < 0 ? theme.good() : delta > 0 ? theme.bad() : theme.text();
			drawInsetText(g, font, line, x + 5, textY, color, true);
			textY += font.lineHeight + 1;
		}
		for (String line : wikiLines) {
			drawInsetText(g, font, line, x + 5, textY, theme.secondary(), true);
			textY += font.lineHeight + 1;
		}
		g.disableScissor();
		return boxY + boxHeight;
	}

	private static int drawNearbyOffers(GuiGraphicsExtractor g, Font font, int x, int y, int width,
			TradeOfferSnapshot offer, List<VillagerTradeComparator.BetterOffer> nearby, boolean compact,
			NearbyContent content, PanelTheme theme) {
		drawSectionHeading(g, font, "Nearby offers", x + 2, y, theme);
		int boxY = y + font.lineHeight + 3;
		int boxHeight = content.height();
		drawInsetBox(g, x, boxY, width, boxHeight, false, theme);
		g.enableScissor(x + 1, boxY + 1, x + width - 1, boxY + boxHeight - 1);
		if (nearby.isEmpty()) {
			int textY = boxY + 3;
			for (String line : content.emptyLines()) {
				drawInsetText(g, font, line, x + 5, textY, theme.text(), true);
				textY += font.lineHeight + 1;
			}
			g.disableScissor();
			return boxY + boxHeight;
		}
		ItemStack icon = offer.inputs().isEmpty() ? ItemStack.EMPTY : offer.inputs().get(0).stack();
		int rowY = boxY + 3;
		for (int i = 0; i < Math.min(nearby.size(), compact ? 1 : nearby.size()); i++) {
			VillagerTradeComparator.BetterOffer better = nearby.get(i);
			List<String> lines = content.rows().get(i);
			int rowHeight = compact ? boxHeight - 6 : Math.max(20, lines.size() * (font.lineHeight + 1) + 2);
			if (i > 0) {
				g.fill(x + 2, rowY - 2, x + width - 2, rowY - 1, theme.separator());
				if (theme == PanelTheme.DARK) g.fill(x + 2, rowY - 1, x + width - 2, rowY, theme.separatorLow());
			}
			if (!compact && !icon.isEmpty()) drawSlot(g, font, icon, x + 4, rowY, theme);
			String detail = better.currentPrice() + " now (base " + better.basePrice() + ") · " + better.cheaperBy() + " fewer";
			int textX = compact ? x + 5 : x + 27;
			int textY = rowY + Math.max(1, (rowHeight - lines.size() * (font.lineHeight + 1)) / 2);
			for (String line : lines) {
				drawInsetText(g, font, line, textX, textY, theme.text(), true);
				textY += font.lineHeight + 1;
			}
			rowY += rowHeight;
		}
		g.disableScissor();
		return boxY + boxHeight;
	}

	private static void drawInsetBox(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean alternate, PanelTheme theme) {
		int fill = theme.inset();
		g.fill(x, y, x + width, y + height, fill);
		g.fill(x, y, x + width, y + 1, theme.insetHigh());
		g.fill(x, y, x + 1, y + height, theme.insetHigh());
		g.fill(x, y + height - 1, x + width, y + height, theme.insetLow());
		g.fill(x + width - 1, y, x + width, y + height, theme.insetLow());
	}

	private static void drawConnector(GuiGraphicsExtractor g, int startX, int startY, int tipX, int tipY, PanelTheme theme) {
		int elbowX = (startX + tipX) / 2;
		drawHorizontal(g, startX, elbowX, startY, theme.connectorOutline(), 3);
		drawVertical(g, elbowX, startY, tipY, theme.connectorOutline(), 3);
		drawHorizontal(g, elbowX, tipX - 3, tipY, theme.connectorOutline(), 3);
		drawHorizontal(g, startX, elbowX, startY, theme.connectorFill(), 1);
		drawVertical(g, elbowX, startY, tipY, theme.connectorFill(), 1);
		drawHorizontal(g, elbowX, tipX - 4, tipY, theme.connectorFill(), 1);
		// Pixel arrowhead points at the selected trade button's left edge.
		g.fill(tipX - 7, tipY, tipX + 1, tipY + 1, theme.connectorOutline());
		g.fill(tipX - 5, tipY - 1, tipX, tipY, theme.connectorOutline());
		g.fill(tipX - 5, tipY + 1, tipX, tipY + 2, theme.connectorOutline());
		g.fill(tipX - 3, tipY - 2, tipX, tipY - 1, theme.connectorOutline());
		g.fill(tipX - 3, tipY + 2, tipX, tipY + 3, theme.connectorOutline());
		g.fill(tipX - 1, tipY - 3, tipX, tipY - 2, theme.connectorOutline());
		g.fill(tipX - 1, tipY + 3, tipX, tipY + 4, theme.connectorOutline());
		g.fill(tipX - 6, tipY, tipX - 1, tipY + 1, theme.connectorFill());
		g.fill(tipX - 4, tipY - 1, tipX - 1, tipY, theme.connectorFill());
		g.fill(tipX - 4, tipY + 1, tipX - 1, tipY + 2, theme.connectorFill());
		g.fill(tipX - 2, tipY - 2, tipX - 1, tipY - 1, theme.connectorFill());
		g.fill(tipX - 2, tipY + 2, tipX - 1, tipY + 3, theme.connectorFill());
	}

	private static void drawHorizontal(GuiGraphicsExtractor g, int x1, int x2, int y, int color, int thickness) {
		int left = Math.min(x1, x2);
		int right = Math.max(x1, x2) + 1;
		g.fill(left, y - thickness / 2, right, y - thickness / 2 + thickness, color);
	}

	private static void drawVertical(GuiGraphicsExtractor g, int x, int y1, int y2, int color, int thickness) {
		int top = Math.min(y1, y2);
		int bottom = Math.max(y1, y2) + 1;
		g.fill(x - thickness / 2, top, x - thickness / 2 + thickness, bottom, color);
	}

	private static void drawSectionHeading(GuiGraphicsExtractor g, Font font, String text, int x, int y, PanelTheme theme) {
		g.text(font, text, x, y, theme.section(), false);
	}

	private static void drawInsetText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, boolean shadow) {
		g.text(font, text, x, y, color, shadow);
	}

	private static void drawSlot(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y, PanelTheme theme) {
		g.fill(x, y, x + 18, y + 18, theme.slot());
		g.fill(x, y, x + 18, y + 1, theme.insetHigh());
		g.fill(x, y, x + 1, y + 18, theme.insetHigh());
		g.fill(x, y + 17, x + 18, y + 18, theme.insetLow());
		g.fill(x + 17, y, x + 18, y + 18, theme.insetLow());
		g.item(stack, x + 1, y + 1);
		g.itemDecorations(font, stack, x + 1, y + 1);
	}

	private static String plain(net.minecraft.util.FormattedCharSequence line) {
		StringBuilder text = new StringBuilder();
		line.accept((index, style, codePoint) -> {
			text.appendCodePoint(codePoint);
			return true;
		});
		return text.toString();
	}

	private static String truncate(Font font, String text, int maxWidth) {
		if (maxWidth <= 0) return "";
		if (font.width(text) <= maxWidth) return text;
		String suffix = "...";
		int end = text.length();
		while (end > 0 && font.width(text.substring(0, end) + suffix) > maxWidth) end--;
		return text.substring(0, end) + suffix;
	}

	private static int clamp(int value, int min, int max) {
		return max < min ? min : Math.max(min, Math.min(max, value));
	}

	private record Layout(int x, int y, int width, int viewportHeight, boolean compact, boolean leftOfFrame) {
	}

	private record PanelContent(int height, PriceContent price, NearbyContent nearby) {
	}

	private record PriceContent(List<String> priceLines, List<String> wikiLines, int height) {
	}

	private record NearbyContent(List<List<String>> rows, List<String> emptyLines, int height) {
	}
}
