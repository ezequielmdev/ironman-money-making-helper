package com.ck8.ironmanmoneymaking.shops;

import com.ck8.ironmanmoneymaking.data.CatalogItem;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.NpcShop;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * Simulates OSRS NPC shop buy prices for Ironman accounts, including fixed-price shops
 * (Ali Morrisane, Moonrise Wines) and overstock delta decay (Martin Thwait, Void Knight, Karamja).
 * Never assumes remote real-time stock; allows manual initial overstock input.
 */
@Singleton
public class ShopPriceCalculator
{
	private final MoneyMakingRepository repository;

	@Inject
	public ShopPriceCalculator(MoneyMakingRepository repository)
	{
		this.repository = repository;
	}

	public boolean shopAcceptsItem(NpcShop shop, CatalogItem item)
	{
		if (shop == null || item == null || !item.isTradeable())
		{
			return false;
		}
		if (shop.getFixedBuyPrices() != null && shop.getFixedBuyPrices().containsKey(item.getItemId()))
		{
			return true;
		}
		if (shop.getAcceptedItemIds() != null && shop.getAcceptedItemIds().contains(item.getItemId()))
		{
			return true;
		}
		return shop.isGeneralStore();
	}

	/**
	 * Calculates exact per-item buy price for the (overstockIndex)-th item above base stock.
	 */
	public int calculateUnitBuyPrice(NpcShop shop, CatalogItem item, int overstockIndex)
	{
		if (shop == null || item == null)
		{
			return 0;
		}
		if (shop.getFixedBuyPrices() != null && shop.getFixedBuyPrices().containsKey(item.getItemId()))
		{
			return Math.max(0, shop.getFixedBuyPrices().get(item.getItemId()));
		}
		int value = Math.max(0, item.getStoreValue());
		int idx = Math.max(0, overstockIndex);
		int effectivePermille = Math.max(
			shop.getMinBuyMultiplierPermille(),
			shop.getBuyMultiplierPermille() - (idx * shop.getDeltaPermille())
		);
		return (int) Math.floor((value * effectivePermille) / 1000.0);
	}

	/**
	 * Simulates selling `quantity` items in a single world starting at `initialOverstock` items above base stock.
	 */
	public ShopSaleSimulation simulateSale(NpcShop shop, CatalogItem item, int quantity, int initialOverstock, int highAlchRuneCost)
	{
		int qty = Math.max(0, quantity);
		int startOverstock = Math.max(0, initialOverstock);
		int firstPrice = calculateUnitBuyPrice(shop, item, startOverstock);
		int lastPrice = qty > 0 ? calculateUnitBuyPrice(shop, item, startOverstock + qty - 1) : firstPrice;

		long totalShopGp = 0L;
		for (int i = 0; i < qty; i++)
		{
			totalShopGp += calculateUnitBuyPrice(shop, item, startOverstock + i);
		}
		double avgPrice = qty > 0 ? (double) totalShopGp / qty : firstPrice;

		long totalHighAlchNet = item.isAlchable()
			? (long) qty * Math.max(0, item.getHighAlch() - Math.max(0, highAlchRuneCost))
			: 0L;

		String recommendation;
		if (!item.isAlchable() || totalShopGp > totalHighAlchNet)
		{
			recommendation = "SELL_TO_SHOP";
		}
		else if (totalShopGp == totalHighAlchNet)
		{
			recommendation = "EQUAL";
		}
		else
		{
			recommendation = "HIGH_ALCHEMY";
		}

		return ShopSaleSimulation.builder()
			.shop(shop)
			.item(item)
			.quantity(qty)
			.initialOverstock(startOverstock)
			.firstItemPriceGp(firstPrice)
			.lastItemPriceGp(lastPrice)
			.averagePriceGp(avgPrice)
			.totalShopRevenueGp(totalShopGp)
			.highAlchNetComparisonGp(totalHighAlchNet)
			.deltaVsHighAlchGp(totalShopGp - totalHighAlchNet)
			.recommendation(recommendation)
			.build();
	}

	public List<ShopSaleSimulation> compareShopsForItem(CatalogItem item, int quantity, int initialOverstock, int highAlchRuneCost)
	{
		List<ShopSaleSimulation> results = new ArrayList<>();
		if (item == null)
		{
			return results;
		}
		for (NpcShop shop : repository.getShops())
		{
			if (shopAcceptsItem(shop, item))
			{
				results.add(simulateSale(shop, item, quantity, initialOverstock, highAlchRuneCost));
			}
		}
		results.sort(Comparator.comparingLong(ShopSaleSimulation::getTotalShopRevenueGp).reversed());
		return results;
	}

	@Value
	@Builder
	public static class ShopSaleSimulation
	{
		NpcShop shop;
		CatalogItem item;
		int quantity;
		int initialOverstock;
		int firstItemPriceGp;
		int lastItemPriceGp;
		double averagePriceGp;
		long totalShopRevenueGp;
		long highAlchNetComparisonGp;
		long deltaVsHighAlchGp;
		String recommendation;
	}
}
