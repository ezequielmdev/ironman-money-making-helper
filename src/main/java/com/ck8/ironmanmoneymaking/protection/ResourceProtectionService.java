package com.ck8.ironmanmoneymaking.protection;

import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.ProtectedItemRule;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * Informative Resource Protection Engine.
 * Reserves user-specified or default minimum quantities of important Ironman materials
 * before computing liquidatable surplus. Never blocks player actions in-game.
 */
@Singleton
public class ResourceProtectionService
{
	private final MoneyMakingRepository repository;
	private final LocalStorageService storageService;

	@Inject
	public ResourceProtectionService(MoneyMakingRepository repository, LocalStorageService storageService)
	{
		this.repository = repository;
		this.storageService = storageService;
	}

	public ProtectedAssetEvaluation evaluate(int itemId, int ownedQuantity)
	{
		return evaluate(itemId, ownedQuantity, getCustomReserveMap());
	}

	public ProtectedAssetEvaluation evaluate(int itemId, int ownedQuantity, Map<Integer, Integer> customReserves)
	{
		int owned = Math.max(0, ownedQuantity);
		Optional<ProtectedItemRule> ruleOpt = repository.findProtectionRule(itemId);
		Integer customReserve = customReserves != null ? customReserves.get(itemId) : null;

		int reserve;
		if (customReserve != null)
		{
			reserve = Math.max(0, customReserve);
		}
		else if (ruleOpt.isPresent())
		{
			reserve = Math.max(0, ruleOpt.get().getDefaultMinimumReserve());
		}
		else
		{
			reserve = 0;
		}

		int reservedActual = Math.min(owned, reserve);
		int surplus = Math.max(0, owned - reserve);

		if (ruleOpt.isPresent())
		{
			ProtectedItemRule rule = ruleOpt.get();
			return ProtectedAssetEvaluation.builder()
				.itemId(itemId)
				.protectedItem(true)
				.severity(rule.getSeverity())
				.uniqueOrHardToReplace(rule.isUniqueOrHardToReplace())
				.ownedQuantity(owned)
				.configuredReserve(reserve)
				.reservedQuantity(reservedActual)
				.availableSurplus(rule.isUniqueOrHardToReplace() && customReserve == null ? 0 : surplus)
				.reasons(rule.getReasons() != null ? rule.getReasons() : Collections.emptyList())
				.warningMessage(rule.getWarningMessage())
				.build();
		}

		return ProtectedAssetEvaluation.builder()
			.itemId(itemId)
			.protectedItem(reserve > 0)
			.severity(reserve > 0 ? "CUSTOM" : "NONE")
			.uniqueOrHardToReplace(false)
			.ownedQuantity(owned)
			.configuredReserve(reserve)
			.reservedQuantity(reservedActual)
			.availableSurplus(surplus)
			.reasons(reserve > 0 ? Collections.singletonList("CUSTOM_RESERVE") : Collections.emptyList())
			.warningMessage(reserve > 0 ? "Custom reserve of " + reserve + " configured." : "")
			.build();
	}

	public void setCustomReserve(int itemId, int reserveQuantity)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data == null)
		{
			return;
		}
		if (reserveQuantity <= 0)
		{
			data.getCustomItemReserves().remove(itemId);
		}
		else
		{
			data.getCustomItemReserves().put(itemId, reserveQuantity);
		}
		storageService.saveActiveProfile();
	}

	private Map<Integer, Integer> getCustomReserveMap()
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		return data != null ? data.getCustomItemReserves() : Collections.emptyMap();
	}

	@Value
	@Builder
	public static class ProtectedAssetEvaluation
	{
		int itemId;
		boolean protectedItem;
		String severity;
		boolean uniqueOrHardToReplace;
		int ownedQuantity;
		int configuredReserve;
		int reservedQuantity;
		int availableSurplus;
		List<String> reasons;
		String warningMessage;
	}
}
