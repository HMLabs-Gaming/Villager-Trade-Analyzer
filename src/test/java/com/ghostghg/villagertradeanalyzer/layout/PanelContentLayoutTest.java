package com.ghostghg.villagertradeanalyzer.layout;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PanelContentLayoutTest {
	private static PanelContentLayout.Input input(int width, int height, int preferredWidth,
			java.util.function.IntUnaryOperator normal, java.util.function.IntUnaryOperator compact) {
		return new PanelContentLayout.Input(width, height, 1, 276, 166, PanelLayoutPlanner.Mode.OFF,
				preferredWidth, 120, 12, 8, normal, compact);
	}

	@Test void allSectionsFitWithoutScrollAtCommonWindowSizes() {
		for (int[] size : new int[][]{{854,480},{1280,720},{1920,1080}}) {
			int content = 156;
			PanelContentLayout.Result result = PanelContentLayout.plan(input(size[0], size[1], 184, width -> content, width -> 110));
			assertNotNull(result);
			assertFalse(result.compact());
			assertEquals(content, result.contentHeight());
			assertEquals(content + 2, result.decision().panel().height());
		}
	}

	@Test void moreNearbyRowsIncreaseThePanelHeight() {
		PanelContentLayout.Result few = PanelContentLayout.plan(input(1280,720,184, width -> 112 + 2 * 15, width -> 90));
		PanelContentLayout.Result many = PanelContentLayout.plan(input(1280,720,184, width -> 112 + 5 * 15, width -> 90));
		assertNotNull(few);
		assertNotNull(many);
		assertTrue(many.decision().panel().height() > few.decision().panel().height());
	}

	@Test void narrowerPlannedWidthIsMeasuredAgainAndReplanned() {
		PanelContentLayout.Result result = PanelContentLayout.plan(input(676,720,184,
				width -> width == 184 ? 140 : 160, width -> 100));
		assertNotNull(result);
		assertEquals(180, result.decision().panel().width());
		assertEquals(162, result.decision().panel().height());
		assertEquals(160, result.contentHeight());
	}

	@Test void compactContentIsTriedOnlyWhenNormalDoesNotFit() {
		PanelContentLayout.Result result = PanelContentLayout.plan(input(560,280,184, width -> 300, width -> 30));
		assertNotNull(result);
		assertTrue(result.compact());
		assertEquals(32, result.decision().panel().height());
		assertEquals(30, result.contentHeight());
	}

	@Test void returnsNullWhenNeitherNormalNorCompactContentFits() {
		assertNull(PanelContentLayout.plan(input(320,180,184, width -> 300, width -> 80)));
	}
}
