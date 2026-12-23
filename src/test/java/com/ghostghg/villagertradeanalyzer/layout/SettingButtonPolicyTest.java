package com.ghostghg.villagertradeanalyzer.layout;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SettingButtonPolicyTest {
	private static final int LEFT = 1, MIDDLE = 2, RIGHT = 3;

	@Test void leftClickIsAcceptedOnEverySettingRow() {
		for (String field : new String[]{"enabled", "nearbySection", "autoBook", "panelTheme"}) {
			assertTrue(SettingButtonPolicy.accepts(field, LEFT, LEFT, RIGHT), field);
		}
	}

	@Test void rightClickIsOnlyAcceptedForThemeAndReversesIt() {
		assertTrue(SettingButtonPolicy.accepts("panelTheme", RIGHT, LEFT, RIGHT));
		assertTrue(SettingButtonPolicy.reversesTheme(RIGHT, RIGHT));
		for (String field : new String[]{"enabled", "nearbySection", "autoBook"}) {
			assertFalse(SettingButtonPolicy.accepts(field, RIGHT, LEFT, RIGHT), field);
		}
		assertFalse(SettingButtonPolicy.reversesTheme(LEFT, RIGHT));
	}

	@Test void middleAndUnknownButtonsAreRejected() {
		assertFalse(SettingButtonPolicy.accepts("enabled", MIDDLE, LEFT, RIGHT));
		assertFalse(SettingButtonPolicy.accepts("panelTheme", MIDDLE, LEFT, RIGHT));
		assertFalse(SettingButtonPolicy.accepts("enabled", 0, LEFT, RIGHT));
	}
}
