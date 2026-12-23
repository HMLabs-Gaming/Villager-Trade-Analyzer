package com.ghostghg.villagertradeanalyzer.client.trade;

public record StoredEnchantmentSnapshot(String id, int level, boolean doublesTradePrice, String fullName, boolean curse) {
	public String description() {
		return id + " level " + level + (doublesTradePrice ? " (double trade price)" : "");
	}
}
