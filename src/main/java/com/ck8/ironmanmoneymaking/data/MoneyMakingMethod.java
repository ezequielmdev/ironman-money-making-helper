package com.ck8.ironmanmoneymaking.data;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Purely declarative specification of an Ironman money making method.
 * Contains zero executable code or scripts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoneyMakingMethod
{
	private String id;
	private String name;
	private MethodCategory primaryCategory;
	@Builder.Default
	private List<MethodCategory> categories = new ArrayList<>();
	private String description;

	// Provenance & sync metadata
	private String primarySourceUrl;
	@Builder.Default
	private List<String> secondarySources = new ArrayList<>();
	private String wikiPageTitle;
	private long wikiRevisionId;
	private String lastUpdated;
	@Builder.Default
	private ConfidenceLevel confidence = ConfidenceLevel.HIGH;

	// Visual & location
	@Builder.Default
	private int iconItemId = 995;
	private String location;
	@Builder.Default
	private List<String> teleports = new ArrayList<>();

	// Requirements
	@Builder.Default
	private Map<String, Integer> requiredSkills = new HashMap<>();
	@Builder.Default
	private Map<String, Integer> recommendedSkills = new HashMap<>();
	@Builder.Default
	private List<String> requiredQuests = new ArrayList<>();
	@Builder.Default
	private List<String> requiredDiaries = new ArrayList<>();
	@Builder.Default
	private List<Integer> requiredItemIds = new ArrayList<>();
	@Builder.Default
	private List<Integer> recommendedEquipmentIds = new ArrayList<>();
	@Builder.Default
	private List<String> requiredUnlocks = new ArrayList<>();
	@Builder.Default
	private List<String> recommendedNotes = new ArrayList<>();
	private long initialCapitalGp;

	// Operational profile
	@Builder.Default
	private IntensityLevel intensity = IntensityLevel.MEDIUM;
	@Builder.Default
	private RiskLevel risk = RiskLevel.SAFE;
	@Builder.Default
	private boolean wilderness = false;
	@Builder.Default
	private boolean oneTime = false;
	@Builder.Default
	private boolean passiveOrDaily = false;
	private String frequencyLabel;
	private int activeMinutesPerExecution;
	private long gpPerExecution;
	private long gpPerDay;

	// Account mode compatibility
	@Builder.Default
	private List<AccountMode> compatibleModes = new ArrayList<>();
	@Builder.Default
	private boolean uimViable = true;
	@Builder.Default
	private boolean hcimSafe = true;

	// Real Ironman profit components (per hour unless oneTime/passive)
	private long rawCoinsPerHour;
	private long highAlchGpPerHour;
	private long npcShopGpPerHour;
	private long artefactConversionGpPerHour;
	private long supplyCostsPerHour;
	private long replacementCostsPerHour;
	private long geReferencePerHour;
	private long resourceSavingsPerHour;

	// Bounds & sustainability
	private long minGpPerHour;
	private long typicalGpPerHour;
	private long maxGpPerHour;
	private long immediateGpPerHour;
	private long sustainableGpPerHour;
	@Builder.Default
	private String sustainability = "SUSTAINABLE";

	// Outputs & XP
	@Builder.Default
	private List<String> alchableItems = new ArrayList<>();
	@Builder.Default
	private List<String> shopSellableItems = new ArrayList<>();
	@Builder.Default
	private List<String> nonMonetaryResources = new ArrayList<>();
	@Builder.Default
	private Map<String, Integer> xpPerHour = new HashMap<>();

	// Limitations & interactive guide
	@Builder.Default
	private List<String> limitations = new ArrayList<>();
	@Builder.Default
	private List<String> preparationSteps = new ArrayList<>();
	@Builder.Default
	private List<String> executionSteps = new ArrayList<>();
	@Builder.Default
	private List<String> tips = new ArrayList<>();
	@Builder.Default
	private List<String> alternatives = new ArrayList<>();

	public boolean hasCategory(MethodCategory category)
	{
		if (category == null)
		{
			return false;
		}
		if (primaryCategory == category)
		{
			return true;
		}
		return categories != null && categories.contains(category);
	}

	public int getTotalXpPerHour()
	{
		if (xpPerHour == null || xpPerHour.isEmpty())
		{
			return 0;
		}
		int sum = 0;
		for (Integer xp : xpPerHour.values())
		{
			if (xp != null && xp > 0)
			{
				sum += xp;
			}
		}
		return sum;
	}
}
