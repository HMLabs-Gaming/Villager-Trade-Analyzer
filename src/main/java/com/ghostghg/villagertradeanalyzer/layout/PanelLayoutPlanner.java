package com.ghostghg.villagertradeanalyzer.layout;

/** Minecraft independent geometry for making room beside the merchant screen. */
public final class PanelLayoutPlanner {
	private PanelLayoutPlanner() {}
	public enum Mode { OFF, REDUCE_GUI_SCALE, SHIFT_TRADING_SCREEN }
	public enum Placement { LEFT, RIGHT, ABOVE, BELOW, COMPACT_LEFT, COMPACT_RIGHT, HIDDEN }
	public record Rect(int x, int y, int width, int height) {
		public boolean inside(int w, int h) { return x >= 0 && y >= 0 && width >= 0 && height >= 0 && x + width <= w && y + height <= h; }
		public boolean intersects(Rect other) { return x < other.x + other.width && x + width > other.x && y < other.y + other.height && y + height > other.y; }
	}
	public record Input(int windowPixelWidth, int windowPixelHeight, int currentScale, int vanillaWidth, int vanillaHeight,
			Mode mode, int preferredPanelWidth, int minimumPanelWidth, int panelHeight, int gutter, int margin) {}
	public record Decision(int scale, int shift, Placement placement, Rect vanilla, Rect panel, boolean compact) {}

	public static Decision plan(Input in) {
		int scale = Math.max(1, in.currentScale());
		int w = in.windowPixelWidth() / scale, h = in.windowPixelHeight() / scale;
		int panelWidth = in.preferredPanelWidth();
		if (in.mode() == Mode.REDUCE_GUI_SCALE) {
			for (int candidate = scale; candidate >= 1; candidate--) {
				int cw = in.windowPixelWidth() / candidate, ch = in.windowPixelHeight() / candidate;
				if (cw >= in.vanillaWidth() + 2 * (in.minimumPanelWidth() + in.gutter() + in.margin()) && ch >= Math.max(in.vanillaHeight(), in.panelHeight() + 2 * in.margin())) { scale = candidate; w = cw; h = ch; break; }
			}
		}
		int vx = Math.max(0, (w - in.vanillaWidth()) / 2), vy = Math.max(0, (h - in.vanillaHeight()) / 2);
		int shift = 0;
		if (in.mode() == Mode.SHIFT_TRADING_SCREEN) {
			int required = in.minimumPanelWidth() + in.gutter() + in.margin() - vx;
			int maxShift = Math.max(0, w - in.margin() - (vx + in.vanillaWidth()));
			shift = Math.min(maxShift, Math.max(0, required));
			int available = vx + shift - in.gutter() - in.margin();
			panelWidth = Math.min(in.preferredPanelWidth(), available);
			vx += shift;
		}
		Rect vanilla = new Rect(vx, vy, in.vanillaWidth(), in.vanillaHeight());
		int sideLeft = vx - in.gutter() - in.margin();
		int sideRight = w - (vx + in.vanillaWidth()) - in.gutter() - in.margin();
		boolean left = sideLeft >= in.minimumPanelWidth() || sideRight < in.minimumPanelWidth();
		int side = left ? sideLeft : sideRight;
		if (in.mode() == Mode.OFF) panelWidth = Math.min(in.preferredPanelWidth(), side);
		else if (in.mode() != Mode.SHIFT_TRADING_SCREEN) panelWidth = Math.min(in.preferredPanelWidth(), side);
		int px = left ? vx - in.gutter() - panelWidth : vx + in.vanillaWidth() + in.gutter();
		int py = Math.max(in.margin(), Math.min(vy, h - in.margin() - in.panelHeight()));
		if (panelWidth >= in.minimumPanelWidth() && in.panelHeight() + 2 * in.margin() <= h && px >= in.margin()) {
			Rect panel = new Rect(px, py, panelWidth, in.panelHeight());
			if (panel.inside(w, h) && !panel.intersects(vanilla)) return new Decision(scale, shift, left ? Placement.LEFT : Placement.RIGHT, vanilla, panel, false);
		}
		int below = h - (vy + in.vanillaHeight()) - in.gutter() - in.margin();
		int above = vy - in.gutter() - in.margin();
		if (w >= in.minimumPanelWidth() + 2 * in.margin() && Math.max(below, above) >= in.panelHeight()) {
			int width = Math.min(in.preferredPanelWidth(), w - 2 * in.margin()); int y = below >= above ? vy + in.vanillaHeight() + in.gutter() : vy - in.gutter() - in.panelHeight();
			Rect panel = new Rect((w - width) / 2, y, width, in.panelHeight());
			if (panel.inside(w, h) && !panel.intersects(vanilla)) return new Decision(scale, shift, below >= above ? Placement.BELOW : Placement.ABOVE, vanilla, panel, false);
		}
		return new Decision(scale, shift, Placement.HIDDEN, vanilla, null, false);
	}
}
