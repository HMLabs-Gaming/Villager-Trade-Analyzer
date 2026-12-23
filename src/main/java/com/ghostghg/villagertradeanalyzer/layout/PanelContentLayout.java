package com.ghostghg.villagertradeanalyzer.layout;

import java.util.function.IntUnaryOperator;

/** Plans panel bounds from its real content height, retrying after width changes affect wrapping. */
public final class PanelContentLayout {
	/** Height budget used by the scale controller before an offer is available for measurement. */
	public static final int SCALE_PLANNING_PANEL_HEIGHT = 162;
	private static final int MAX_WIDTH_PASSES = 4;
	private PanelContentLayout() {}

	public record Input(int windowPixelWidth, int windowPixelHeight, int currentScale, int vanillaWidth, int vanillaHeight,
			PanelLayoutPlanner.Mode mode, int preferredPanelWidth, int minimumPanelWidth, int gutter, int margin,
			IntUnaryOperator normalContentHeight, IntUnaryOperator compactContentHeight) {}
	public record Result(PanelLayoutPlanner.Decision decision, int contentHeight, boolean compact) {}

	public static Result plan(Input input) {
		Result normal = attempt(input, false);
		return normal != null ? normal : attempt(input, true);
	}

	private static Result attempt(Input input, boolean compact) {
		IntUnaryOperator measure = compact ? input.compactContentHeight() : input.normalContentHeight();
		int height = Math.max(0, measure.applyAsInt(input.preferredPanelWidth())) + 2;
		for (int pass = 0; pass < MAX_WIDTH_PASSES; pass++) {
			PanelLayoutPlanner.Decision decision = PanelLayoutPlanner.plan(new PanelLayoutPlanner.Input(
					input.windowPixelWidth(), input.windowPixelHeight(), input.currentScale(), input.vanillaWidth(), input.vanillaHeight(),
					input.mode(), input.preferredPanelWidth(), input.minimumPanelWidth(), height, input.gutter(), input.margin()));
			PanelLayoutPlanner.Rect panel = decision.panel();
			if (panel == null || !panel.inside(input.windowPixelWidth() / decision.scale(), input.windowPixelHeight() / decision.scale())
					|| panel.intersects(decision.vanilla())) return null;
			int contentHeight = Math.max(0, measure.applyAsInt(panel.width()));
			int measuredPanelHeight = contentHeight + 2;
			if (panel.width() == input.preferredPanelWidth() || measuredPanelHeight == panel.height()) {
				return new Result(decision, contentHeight, compact);
			}
			height = measuredPanelHeight;
		}
		return null;
	}
}
