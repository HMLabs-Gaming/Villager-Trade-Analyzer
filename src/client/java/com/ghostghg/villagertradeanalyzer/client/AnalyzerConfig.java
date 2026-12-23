package com.ghostghg.villagertradeanalyzer.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ghostghg.villagertradeanalyzer.VillagerTradeAnalyzer;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AnalyzerConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("villager-trade-analyzer.json");
	public boolean enabled = true, tradeSection = true, showBookEnchantment = true, priceSection = true, nearbySection = true, connector = true, autoBook = false;
	public RoomMode makeRoomForPanel = RoomMode.REDUCE_GUI_SCALE;
	public enum RoomMode { OFF, REDUCE_GUI_SCALE }
	public PanelTheme.Mode panelTheme = PanelTheme.Mode.AUTO;
	private static AnalyzerConfig current = new AnalyzerConfig();
	private AnalyzerConfig() {}
	public static AnalyzerConfig get() { return current; }
	public static void load() {
		try (Reader reader = Files.newBufferedReader(FILE)) {
			com.google.gson.JsonObject json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
			AnalyzerConfig defaults = new AnalyzerConfig();
			defaults.enabled = read(json, "enabled", defaults.enabled); defaults.tradeSection = read(json, "tradeSection", defaults.tradeSection);
			defaults.showBookEnchantment = read(json, "showBookEnchantment", defaults.showBookEnchantment);
			defaults.panelTheme = readTheme(json, "panelTheme", defaults.panelTheme);
			defaults.priceSection = read(json, "priceSection", defaults.priceSection); defaults.nearbySection = read(json, "nearbySection", defaults.nearbySection);
			defaults.connector = read(json, "connector", defaults.connector); defaults.makeRoomForPanel = readRoomMode(json, "makeRoomForPanel", defaults.makeRoomForPanel); defaults.autoBook = read(json, "autoBook", defaults.autoBook); current = defaults;
		}
		catch (java.nio.file.NoSuchFileException ignored) { current = new AnalyzerConfig(); }
		catch (Exception e) { current = new AnalyzerConfig(); VillagerTradeAnalyzer.LOGGER.warn("Could not read analyzer settings; using defaults.", e); }
	}
	public static void save() { try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, GSON.toJson(current)); } catch (Exception e) { VillagerTradeAnalyzer.LOGGER.warn("Could not save analyzer settings.", e); } }
	public static void reset() { current = new AnalyzerConfig(); }
	private static boolean read(com.google.gson.JsonObject json, String key, boolean fallback) { return json.has(key) && json.get(key).isJsonPrimitive() && json.get(key).getAsJsonPrimitive().isBoolean() ? json.get(key).getAsBoolean() : fallback; }
	private static PanelTheme.Mode readTheme(com.google.gson.JsonObject json, String key, PanelTheme.Mode fallback) {
		try { return json.has(key) && json.get(key).isJsonPrimitive() ? PanelTheme.Mode.valueOf(json.get(key).getAsString().toUpperCase(java.util.Locale.ROOT)) : fallback; }
		catch (RuntimeException ignored) { return fallback; }
	}
	private static RoomMode readRoomMode(com.google.gson.JsonObject json, String key, RoomMode fallback) {
		try { return json.has(key) && json.get(key).isJsonPrimitive() ? RoomMode.valueOf(json.get(key).getAsString().toUpperCase(java.util.Locale.ROOT)) : fallback; }
		catch (RuntimeException ignored) { return fallback; }
	}
}
