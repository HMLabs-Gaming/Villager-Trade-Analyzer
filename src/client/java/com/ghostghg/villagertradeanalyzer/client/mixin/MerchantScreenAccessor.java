package com.ghostghg.villagertradeanalyzer.client.mixin;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MerchantScreen.class)
public interface MerchantScreenAccessor {
	@Accessor("shopItem")
	int villagerTradeAnalyzer$getSelectedOfferIndex();

	@Accessor("shopItem")
	void villagerTradeAnalyzer$setSelectedOfferIndex(int index);

	@Accessor("scrollOff")
	int villagerTradeAnalyzer$getScrollOffset();

	@Accessor("scrollOff")
	void villagerTradeAnalyzer$setScrollOffset(int offset);

	@Invoker("postButtonClick")
	void villagerTradeAnalyzer$postButtonClick();
}
