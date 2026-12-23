package com.ghostghg.villagertradeanalyzer.layout;

import java.util.ArrayList;
import java.util.List;

/** Shared, Minecraft independent geometry for the analyzer settings screen. */
public final class SettingsLayout {
	private SettingsLayout() {}
	public record Rect(int x, int y, int width, int height) {
		public boolean contains(double px, double py) { return px >= x && py >= y && px < x + width && py < y + height; }
	}
	public record Row(String id, Rect rect, boolean fullyVisible) {}
	public record Result(Rect sidebar, Rect main, Rect header, Rect body, Rect displayButton, Rect behaviorButton,
			Rect resetButton, Rect doneButton, Rect scrollbar, Rect warning, List<Row> rows,
			int rowHeight, int rowGap, int contentHeight, int maxScroll) {
		public Row rowAt(double x, double y) {
			if (!body.contains(x, y)) return null;
			for (Row row : rows) if (row.fullyVisible() && row.rect().contains(x, y)) return row;
			return null;
		}
	}

	public static Result create(int width, int height, String[] fields, boolean behaviorPage, boolean showWarning, int requestedScroll) {
		int margin = 8, gap = 4, left = margin, top = margin;
		int availableW = Math.max(160, width - margin * 2 - gap);
		int sideWidth = Math.max(100, Math.min(180, availableW / 3));
		int mainX = left + sideWidth + gap, mainWidth = Math.max(60, width - margin - mainX);
		int panelBottom = height - margin, bodyTop = top + 28, bodyBottom = panelBottom;
		int bodyHeight = Math.max(0, bodyBottom - bodyTop);
		int rowHeight = 20, rowGap = 1;
		int warningHeight = !behaviorPage && showWarning ? 11 : 0;
		int contentHeight = fields.length * rowHeight + Math.max(0, fields.length - 1) * rowGap + warningHeight;
		if (contentHeight > bodyHeight) {
			rowHeight = 16; rowGap = 0;
			contentHeight = fields.length * rowHeight + warningHeight;
		}
		int maxScroll = Math.max(0, contentHeight - bodyHeight);
		int scroll = Math.max(0, Math.min(requestedScroll, maxScroll));
		List<Row> rows = new ArrayList<>();
		Rect warning = null;
		for (int i = 0; i < fields.length; i++) {
			int y = bodyTop + i * (rowHeight + rowGap) + (!behaviorPage && showWarning && i > 6 ? warningHeight : 0) - scroll;
			Rect rect = new Rect(mainX + 10, y, mainWidth - (maxScroll > 0 ? 28 : 20), rowHeight);
			boolean visible = y >= bodyTop && y + rowHeight <= bodyBottom;
			rows.add(new Row(fields[i], rect, visible));
			if (!behaviorPage && showWarning && i == 6) warning = new Rect(rect.x() + 7, y + rowHeight, rect.width() - 14, 10);
		}
		Rect scrollbar = null;
		if (maxScroll > 0) {
			int trackX = mainX + mainWidth - 13, trackHeight = Math.max(1, bodyHeight);
			int thumbHeight = Math.max(10, trackHeight * trackHeight / Math.max(trackHeight, contentHeight));
			int thumbY = bodyTop + (trackHeight - thumbHeight) * scroll / Math.max(1, maxScroll);
			scrollbar = new Rect(trackX, thumbY, 2, thumbHeight);
		}
		return new Result(new Rect(left, top, sideWidth, panelBottom - top), new Rect(mainX, top, mainWidth, panelBottom - top),
				new Rect(mainX, top, mainWidth, 24), new Rect(mainX, bodyTop, mainWidth, bodyHeight),
				new Rect(left, top + 78, sideWidth, 24), new Rect(left, top + 103, sideWidth, 24),
				new Rect(left + 10, panelBottom - 48, sideWidth - 20, 20), new Rect(left + 10, panelBottom - 24, sideWidth - 20, 20),
				scrollbar, warning, List.copyOf(rows), rowHeight, rowGap, contentHeight, maxScroll);
	}
}
