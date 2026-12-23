package com.ghostghg.villagertradeanalyzer.layout;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConnectorArrowGeometryTest {
	@Test void firstMiddleLastAndScrolledButtonsUseFinalShiftedScreenCoordinatesAcrossScales() {
		for (int scale = 2; scale <= 5; scale++) for (int scroll : new int[]{0, 3, 10}) for (int offer : new int[]{scroll, scroll + 3, scroll + 6}) {
			int left = 20 + scale * 7, top = 14 + scale * 3;
			ConnectorArrowGeometry.Rect panel = new ConnectorArrowGeometry.Rect(10, top + 8, 150, 140);
			ConnectorArrowGeometry.Rect button = ConnectorArrowGeometry.tradeButton(left, top, offer, scroll, 115, 20);
			ConnectorArrowGeometry.Geometry geometry = ConnectorArrowGeometry.between(panel, button, 12);
			assertEquals(button.x(), geometry.arrowhead().get(0).x());
			assertEquals(button.y() + 10, geometry.arrowhead().get(0).y());
			assertEquals(4, geometry.polyline().size());
			assertEquals(3, geometry.arrowhead().size());
			assertEquals(button.y(), top + 18 + (offer - scroll) * 20);
		}
	}
}
