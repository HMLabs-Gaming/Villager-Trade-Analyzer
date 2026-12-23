package com.ghostghg.villagertradeanalyzer.layout;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class SettingsLayoutTest {
	private static final String[] DISPLAY = {"enabled", "tradeSection", "showBookEnchantment", "priceSection", "nearbySection", "connector", "makeRoomForPanel", "panelTheme"};

	@Test void eachVisibleRowHitTestUsesItsRenderedRectangleAcrossSizesAndScales() {
		for (int[] size : new int[][]{{854,480},{1280,720},{1920,1080}}) for (int scale = 2; scale <= 5; scale++) {
			int width = size[0] / scale, height = size[1] / scale;
			for (boolean warning : new boolean[]{false, true}) {
				SettingsLayout.Result layout = SettingsLayout.create(width, height, DISPLAY, false, warning, 0);
				assertEquals(warning, layout.warning() != null);
				for (SettingsLayout.Row row : layout.rows()) if (row.fullyVisible()) {
					double x = row.rect().x() + row.rect().width() / 2.0, y = row.rect().y() + row.rect().height() / 2.0;
					assertSame(row, layout.rowAt(x, y), size[0] + "x" + size[1] + " scale " + scale + " row " + row.id());
				}
			}
		}
	}

	@Test void compactWarningAndScrollOffsetAreAppliedOnceToRowsAndHitBounds() {
		SettingsLayout.Result compact = SettingsLayout.create(170, 96, DISPLAY, false, true, 0);
		assertEquals(16, compact.rowHeight());
		SettingsLayout.Row room = compact.rows().get(6), theme = compact.rows().get(7);
		assertEquals(room.rect().y() + room.rect().height(), compact.warning().y());
		assertEquals(compact.warning().y() + compact.warning().height() + 1, theme.rect().y());
		assertTrue(compact.maxScroll() > 0);
		SettingsLayout.Result scrolled = SettingsLayout.create(170, 96, DISPLAY, false, true, compact.maxScroll());
		assertEquals(compact.rows().get(0).rect().y() - compact.maxScroll(), scrolled.rows().get(0).rect().y());
		for (SettingsLayout.Row row : scrolled.rows()) if (row.fullyVisible()) {
			assertSame(row, scrolled.rowAt(row.rect().x() + 1, row.rect().y() + 1));
		}
		assertNull(scrolled.rowAt(scrolled.body().x(), scrolled.body().y() + scrolled.body().height()));
	}

	@Test void everyDisplayRowCanBeHitAtSomeScrollPositionInEveryRequestedWindowScale() {
		for (int[] size : new int[][]{{854,480},{1280,720},{1920,1080}}) for (int scale = 2; scale <= 5; scale++) for (boolean warning : new boolean[]{false, true}) {
			int width = size[0] / scale, height = size[1] / scale;
			SettingsLayout.Result initial = SettingsLayout.create(width, height, DISPLAY, false, warning, 0);
			Set<String> hit = new HashSet<>();
			for (int scroll = 0; scroll <= initial.maxScroll(); scroll++) {
				SettingsLayout.Result layout = SettingsLayout.create(width, height, DISPLAY, false, warning, scroll);
				for (SettingsLayout.Row row : layout.rows()) if (row.fullyVisible()) {
					double x = row.rect().x() + row.rect().width() / 2.0, y = row.rect().y() + row.rect().height() / 2.0;
					assertSame(row, layout.rowAt(x, y));
					hit.add(row.id());
				}
			}
			assertEquals(Set.of(DISPLAY), hit, size[0] + "x" + size[1] + " scale " + scale + " warning " + warning);
		}
	}

	@Test void sidebarAndFooterRectanglesAreInsideTheirPanels() {
		SettingsLayout.Result layout = SettingsLayout.create(640, 360, DISPLAY, false, false, 0);
		assertTrue(layout.sidebar().contains(layout.displayButton().x(), layout.displayButton().y()));
		assertTrue(layout.sidebar().contains(layout.behaviorButton().x(), layout.behaviorButton().y()));
		assertTrue(layout.sidebar().contains(layout.resetButton().x(), layout.resetButton().y()));
		assertTrue(layout.sidebar().contains(layout.doneButton().x(), layout.doneButton().y()));
	}

	@Test void warningAndClippedRowsNeverClaimClickableRowAreas() {
		for (int scroll : new int[]{0, 20, 50, 100}) {
			SettingsLayout.Result layout = SettingsLayout.create(320, 180, DISPLAY, false, true, scroll);
			SettingsLayout.Rect warning = layout.warning();
			assertNotNull(warning);
			assertNull(layout.rowAt(warning.x() + warning.width() / 2.0, warning.y() + warning.height() / 2.0));
			for (SettingsLayout.Row row : layout.rows()) if (!row.fullyVisible()) {
				double x = row.rect().x() + row.rect().width() / 2.0, y = row.rect().y() + row.rect().height() / 2.0;
				assertNull(layout.rowAt(x, y), "clipped row accepted a click: " + row.id());
			}
		}
	}
}
