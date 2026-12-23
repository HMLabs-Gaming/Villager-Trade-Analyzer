package com.ghostghg.villagertradeanalyzer.client.mixin;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.components.ScrollableLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MerchantScreen.class)
public interface MerchantScreenAccessor {
	@Accessor("selectedOfferIndex")
	int villagerTradeAnalyzer$getSelectedOfferIndex();

	@Accessor("tradeArea")
	ScrollableLayout villagerTradeAnalyzer$getTradeArea();

	@Invoker("selectTrade")
	void villagerTradeAnalyzer$selectTrade(int index);

	@Accessor("hasSelectedTrade")
	boolean villagerTradeAnalyzer$hasSelectedTrade();
}
