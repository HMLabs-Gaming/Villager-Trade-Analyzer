package com.ghostghg.villagertradeanalyzer.layout;

import java.util.List;

/** Pure geometry for the connector between the analyzer panel and a vanilla trade button. */
public final class ConnectorArrowGeometry {
	private ConnectorArrowGeometry() {}
	public record Rect(int x, int y, int width, int height) {}
	public record Point(int x, int y) {}
	public record Geometry(List<Point> polyline, List<Point> arrowhead) {}

	public static Geometry between(Rect panel, Rect selectedButton, int gutter) {
		int startX = panel.x() + panel.width();
		int startY = panel.y() + panel.height() / 2;
		int tipX = selectedButton.x();
		int tipY = selectedButton.y() + selectedButton.height() / 2;
		int elbowX = Math.min(tipX - 1, startX + Math.max(1, gutter / 2));
		return new Geometry(List.of(new Point(startX, startY), new Point(elbowX, startY), new Point(elbowX, tipY), new Point(tipX - 5, tipY)),
				List.of(new Point(tipX, tipY), new Point(tipX - 5, tipY - 4), new Point(tipX - 5, tipY + 4)));
	}

	public static Rect tradeButton(int left, int top, int offerIndex, int scrollOffset, int buttonWidth, int buttonHeight) {
		return new Rect(left + 5, top + 18 + (offerIndex - scrollOffset) * 20, buttonWidth, buttonHeight);
	}
}
