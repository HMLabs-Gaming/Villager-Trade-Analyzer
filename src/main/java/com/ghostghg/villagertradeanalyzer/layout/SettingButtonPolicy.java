package com.ghostghg.villagertradeanalyzer.layout;

/** Mouse-button rules for the settings rows, kept pure so they can be unit tested. */
public final class SettingButtonPolicy {
	private SettingButtonPolicy() {}

	public static boolean accepts(String field, int button, int leftButton, int rightButton) {
		return button == leftButton || field.equals("panelTheme") && button == rightButton;
	}

	public static boolean reversesTheme(int button, int rightButton) {
		return button == rightButton;
	}
}
