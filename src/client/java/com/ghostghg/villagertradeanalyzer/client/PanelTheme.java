package com.ghostghg.villagertradeanalyzer.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import java.io.InputStream;
import java.util.Optional;

/** Complete color palette for the merchant analysis panel. */
public record PanelTheme(
		int outline, int panel, int bevelHigh, int bevelLow,
		int inset, int insetHigh, int insetLow, int slot,
		int separator, int separatorLow, int title, int section, int text, int secondary,
		int ratingField, int ratingBorderHigh, int ratingBorderLow,
		int ratingPerfect, int ratingNormal, int ratingBad, int ratingUnavailable,
		int good, int bad, int connectorOutline, int connectorFill,
		int scrollbarTrack, int scrollbarThumb, int plus
) {
	private static final Identifier VILLAGER_GUI = Identifier.withDefaultNamespace("textures/gui/container/villager.png");
	private static volatile boolean autoDark;

	public enum Mode { AUTO, LIGHT, DARK }

	public static final PanelTheme LIGHT = new PanelTheme(
			0xFF000000, 0xFFC6C6C6, 0xFFFFFFFF, 0xFF373737,
			0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF, 0xFF8B8B8B,
			0xFF373737, 0xFF373737, 0xFF404040, 0xFF404040, 0xFFFFFFFF, 0xFFDDDDDD,
			0xFF000000, 0xFF373737, 0xFF373737,
			0xFF55FF55, 0xFFFFFF55, 0xFFFF5555, 0xFFAAAAAA,
			0xFF00AA00, 0xFFAA0000, 0xFF373737, 0xFFFFFFFF,
			0xFF373737, 0xFFFFFFFF, 0xFF404040
	);
	public static final PanelTheme DARK = new PanelTheme(
			0xFF000000, 0xFF4F4F4F, 0xFF666666, 0xFF383838,
			0xFF383838, 0xFF161616, 0xFF666666, 0xFF2A2A2A,
			0xFF161616, 0xFF666666, 0xFFE0E0E0, 0xFFC8C8C8, 0xFFFFFFFF, 0xFFA8A8A8,
			0xFF000000, 0xFF161616, 0xFF666666,
			0xFF55FF55, 0xFFFFFF55, 0xFFFF5555, 0xFFAAAAAA,
			0xFF00AA00, 0xFFAA0000, 0xFF161616, 0xFFFFFFFF,
			0xFF161616, 0xFF666666, 0xFFFFFFFF
	);

	public static PanelTheme active() {
		return switch (AnalyzerConfig.get().panelTheme) {
			case LIGHT -> LIGHT;
			case DARK -> DARK;
			case AUTO -> autoDark ? DARK : LIGHT;
		};
	}

	/** Called only by the client resource reload listener, never from panel rendering. */
	public static void refreshAuto(ResourceManager resources) {
		boolean next = false;
		try {
			Optional<net.minecraft.server.packs.resources.Resource> found = resources.getResource(VILLAGER_GUI);
			if (found.isEmpty()) throw new IllegalStateException("Villager GUI texture is missing");
			try (InputStream input = found.orElseThrow().open(); NativeImage image = NativeImage.read(input)) {
				int[] histogram = new int[256];
				int opaque = 0;
				for (int pixel : image.getPixelsABGR()) {
					int alpha = pixel >>> 24;
					if (alpha == 0) continue;
					int red = pixel & 0xFF, green = pixel >>> 8 & 0xFF, blue = pixel >>> 16 & 0xFF;
					int luminance = Math.max(0, Math.min(255, (int)Math.round(0.2126 * red + 0.7152 * green + 0.0722 * blue)));
					histogram[luminance]++; opaque++;
				}
				if (opaque == 0) throw new IllegalStateException("Villager GUI texture has no opaque pixels");
				int middle = (opaque - 1) / 2, seen = 0, median = 255;
				for (int value = 0; value < histogram.length; value++) { seen += histogram[value]; if (seen > middle) { median = value; break; } }
				next = median / 255.0 < 0.45;
			}
		} catch (Throwable ignored) {
			next = false;
		}
		autoDark = next;
	}
}
