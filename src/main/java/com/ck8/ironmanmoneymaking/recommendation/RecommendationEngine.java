package com.ck8.ironmanmoneymaking.recommendation;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.MethodCategory;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import com.ck8.ironmanmoneymaking.profit.ProfitBreakdown;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluation;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluator;
import com.ck8.ironmanmoneymaking.requirements.RequirementStatus;
import com.ck8.ironmanmoneymaking.util.GpFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Smart Money Finder — personalized, mathematically transparent ranking engine.
 *
 * Scoring Equation (documented in PROFIT_FORMULAS.md):
 *   S = min(100, 100 * (w_gp * N_gp + w_av * N_av + w_sus * N_sus + w_int * N_int + w_xp * N_xp + w_safe * N_safe) / sum(w) + B_gear)
 *
 * Where each normalized component lies in [0.0, 1.0]:
 * - N_gp   = 0.75 * min(1.0, effectiveGp / 2_000_000) + 0.25 * min(1.0, sqrt(effectiveGp / 2_000_000))
 * - N_av   = 1.0 (AVAILABLE), 0.65 (UNKNOWN/MISSING_CAPITAL), 0.45 (ALMOST_UNLOCKED), 0.30 (MISSING_SUPPLIES/EQUIP), 0.10 (LOCKED), 0.0 (NOT_RECOMMENDED)
 * - N_sus  = 1.0 (SUSTAINABLE), 0.65 (DAILY_CAPPED/PASSIVE), 0.55 (REQUIRES_BANKED_SUPPLIES), 0.35 (LIMITED_BY_SHOP_STOCK), 0.20 (ONE_TIME)
 * - N_int  = (6 - intensity.score) / 5.0
 * - N_xp   = min(1.0, totalXpPerHour / 150_000.0)
 * - N_safe = (4 - risk.severity) / 4.0  (0.0 for HCIM on dangerous methods)
 * - B_gear = up to +6.0 bonus points when matching OSRS gear/setup is detected in equipped/inventory/bank snapshot
 */
@Singleton
public class RecommendationEngine
{
	private static final double GP_TOP_BENCHMARK = 2_000_000.0;

	/**
	 * Iconic OSRS gear checks per method (ItemID -> display name) for personalized account gear readiness.
	 */
	private static final Map<String, Map<Integer, String>> METHOD_GEAR_SIGNATURES = buildGearSignatures();

	private final RequirementEvaluator requirementEvaluator;
	private final IronmanProfitCalculator profitCalculator;

	@Inject
	public RecommendationEngine(RequirementEvaluator requirementEvaluator, IronmanProfitCalculator profitCalculator)
	{
		this.requirementEvaluator = requirementEvaluator;
		this.profitCalculator = profitCalculator;
	}

	/**
	 * Selects the Top 5 repeatable, real-GP money making methods tailored to the player's
	 * current stats, quests, diaries, cash stack, and detected gear for the Dashboard overview.
	 */
	public List<MethodRecommendation> selectDashboardTop5(
		List<MoneyMakingMethod> methods,
		AccountSnapshot account,
		RankingWeights weights,
		boolean hideWilderness)
	{
		List<MethodRecommendation> ranked = rankMethods(
			methods, account, SortMode.BEST_OVERALL, weights, hideWilderness, null, "");

		List<MethodRecommendation> primaryUnlocked = new ArrayList<>();
		List<MethodRecommendation> fallbackEligible = new ArrayList<>();

		for (MethodRecommendation rec : ranked)
		{
			MoneyMakingMethod m = rec.getMethod();
			if (m.isOneTime() || m.isPassiveOrDaily())
			{
				continue;
			}
			// Exclude pure resource-saving/zero-spendable-GP methods (e.g. Deep Sea Trawling)
			if (rec.getProfit().getNetGp() <= 0)
			{
				continue;
			}
			// Exclude pre-banked processing methods from Top 5 unless player actually has banked ore
			if ("REQUIRES_BANKED_SUPPLIES".equals(m.getSustainability()) && !hasBankedProcessingSupplies(m, account))
			{
				continue;
			}

			RequirementStatus st = rec.getEvaluation().getStatus();
			if (st == RequirementStatus.AVAILABLE)
			{
				primaryUnlocked.add(rec);
			}
			else if (st == RequirementStatus.UNKNOWN_REQUIREMENTS || st == RequirementStatus.ALMOST_UNLOCKED)
			{
				fallbackEligible.add(rec);
			}
		}

		List<MethodRecommendation> top5 = new ArrayList<>(5);
		for (MethodRecommendation rec : primaryUnlocked)
		{
			if (top5.size() >= 5)
			{
				break;
			}
			top5.add(rec);
		}
		// If logged out or early account with fewer than 5 unlocked, fill remaining slots with best eligible
		for (MethodRecommendation rec : fallbackEligible)
		{
			if (top5.size() >= 5)
			{
				break;
			}
			top5.add(rec);
		}
		return top5;
	}

	public List<MethodRecommendation> rankMethods(
		List<MoneyMakingMethod> methods,
		AccountSnapshot account,
		SortMode sortMode,
		RankingWeights weights,
		boolean hideWilderness,
		MethodCategory categoryFilter,
		String searchQuery)
	{
		RankingWeights w = weights != null ? weights : RankingWeights.defaults();
		SortMode mode = sortMode != null ? sortMode : SortMode.BEST_OVERALL;
		String query = searchQuery != null ? searchQuery.trim().toLowerCase() : "";

		List<MethodRecommendation> results = new ArrayList<>();
		if (methods == null)
		{
			return results;
		}

		for (MoneyMakingMethod method : methods)
		{
			if (method == null)
			{
				continue;
			}
			if (hideWilderness && method.isWilderness())
			{
				continue;
			}
			if (categoryFilter != null && !method.hasCategory(categoryFilter))
			{
				continue;
			}
			if (!matchesSortFilter(method, mode))
			{
				continue;
			}
			if (!query.isEmpty() && !matchesQuery(method, query))
			{
				continue;
			}

			RequirementEvaluation eval = requirementEvaluator.evaluate(method, account);
			ProfitBreakdown profit = profitCalculator.calculateMethodProfit(method);
			List<String> matchedGear = detectMatchedGear(method, account);
			double score = computeWeightedScore(method, eval, profit, account, w, matchedGear);
			List<String> reasons = buildExplanation(method, eval, profit, account, matchedGear);

			results.add(MethodRecommendation.builder()
				.method(method)
				.evaluation(eval)
				.profit(profit)
				.score(score)
				.reasons(reasons)
				.matchedGear(matchedGear)
				.build());
		}

		results.sort(comparatorFor(mode));
		return results;
	}

	public double computeWeightedScore(
		MoneyMakingMethod method,
		RequirementEvaluation eval,
		ProfitBreakdown profit,
		AccountSnapshot account,
		RankingWeights w)
	{
		return computeWeightedScore(method, eval, profit, account, w, detectMatchedGear(method, account));
	}

	public double computeWeightedScore(
		MoneyMakingMethod method,
		RequirementEvaluation eval,
		ProfitBreakdown profit,
		AccountSnapshot account,
		RankingWeights w,
		List<String> matchedGear)
	{
		long effectiveGp;
		if (method.isPassiveOrDaily())
		{
			effectiveGp = Math.max(0L, profit.getGpPerDay() * 3L);
		}
		else if (method.isOneTime())
		{
			effectiveGp = Math.max(0L, profit.getGpPerExecution());
		}
		else if ("REQUIRES_BANKED_SUPPLIES".equals(method.getSustainability()))
		{
			effectiveGp = Math.max(0L, profit.getSustainableGpPerHour());
		}
		else
		{
			effectiveGp = Math.max(0L, profit.getNetGp());
		}

		double ratio = Math.min(1.0, effectiveGp / GP_TOP_BENCHMARK);
		double nGp = effectiveGp > 0 ? (0.75 * ratio + 0.25 * Math.sqrt(ratio)) : 0.0;
		double nAv = availabilityFactor(eval.getStatus());
		double nSus = sustainabilityFactor(method.getSustainability());
		double nInt = (6.0 - method.getIntensity().getScore()) / 5.0;
		double nXp = Math.min(1.0, method.getTotalXpPerHour() / 150_000.0);
		double nSafe = (4.0 - method.getRisk().getSeverity()) / 4.0;
		if (account != null && account.getAccountMode().isHardcore() && method.getRisk().isDangerousForHcim())
		{
			nSafe = 0.0;
		}

		double weightSum = w.getNetGpWeight() + w.getAvailabilityWeight() + w.getSustainabilityWeight()
			+ w.getLowIntensityWeight() + w.getXpSynergyWeight() + w.getSafetyWeight();
		if (weightSum <= 0.0)
		{
			weightSum = 1.0;
		}

		double rawScore = (w.getNetGpWeight() * nGp
			+ w.getAvailabilityWeight() * nAv
			+ w.getSustainabilityWeight() * nSus
			+ w.getLowIntensityWeight() * nInt
			+ w.getXpSynergyWeight() * nXp
			+ w.getSafetyWeight() * nSafe) / weightSum;

		// Penalize modes explicitly marked incompatible or locked
		if (eval.getStatus() == RequirementStatus.NOT_RECOMMENDED_FOR_ACCOUNT_MODE)
		{
			rawScore *= 0.25;
		}
		else if (eval.getStatus() == RequirementStatus.LOCKED)
		{
			rawScore *= 0.45;
		}

		double score100 = rawScore * 100.0;
		// Gear readiness bonus (up to +6.0 pts for unlocked methods when matching gear is detected)
		if (eval.getStatus() == RequirementStatus.AVAILABLE && matchedGear != null && !matchedGear.isEmpty())
		{
			double gearBonus = Math.min(6.0, matchedGear.size() * 2.5);
			score100 = Math.min(100.0, score100 + gearBonus);
		}
		else if (eval.getStatus() == RequirementStatus.AVAILABLE && "corrupted_gauntlet".equals(method.getId()))
		{
			score100 = Math.min(100.0, score100 + 2.5);
		}

		return Math.round(score100 * 10.0) / 10.0;
	}

	private double availabilityFactor(RequirementStatus status)
	{
		switch (status)
		{
			case AVAILABLE:
				return 1.0;
			case UNKNOWN_REQUIREMENTS:
			case MISSING_CAPITAL:
				return 0.65;
			case ALMOST_UNLOCKED:
				return 0.45;
			case MISSING_SUPPLIES:
			case MISSING_EQUIPMENT:
				return 0.30;
			case LOCKED:
				return 0.10;
			case NOT_RECOMMENDED_FOR_ACCOUNT_MODE:
			default:
				return 0.0;
		}
	}

	private double sustainabilityFactor(String sustainability)
	{
		if (sustainability == null)
		{
			return 0.7;
		}
		switch (sustainability)
		{
			case "SUSTAINABLE":
				return 1.0;
			case "DAILY_CAPPED":
			case "PASSIVE_TIME_GATED":
				return 0.65;
			case "REQUIRES_BANKED_SUPPLIES":
				return 0.55;
			case "LIMITED_BY_SHOP_STOCK":
				return 0.35;
			case "ONE_TIME":
				return 0.20;
			default:
				return 0.60;
		}
	}

	private List<String> buildExplanation(
		MoneyMakingMethod method,
		RequirementEvaluation eval,
		ProfitBreakdown profit,
		AccountSnapshot account,
		List<String> matchedGear)
	{
		List<String> reasons = new ArrayList<>();
		if (eval.getStatus() == RequirementStatus.AVAILABLE)
		{
			reasons.add("All verified account requirements met");
		}
		else if (eval.getStatus() == RequirementStatus.ALMOST_UNLOCKED)
		{
			reasons.add("Almost unlocked (" + eval.getTotalSkillLevelGap() + " total levels away)");
		}
		else
		{
			reasons.add("Status: " + eval.getStatus().getDefaultLabel());
		}

		if (method.isOneTime())
		{
			reasons.add("One-time reward: " + GpFormatter.formatWithUnit(profit.getGpPerExecution()));
		}
		else if (method.isPassiveOrDaily())
		{
			reasons.add("Recurring (" + method.getFrequencyLabel() + "): " + GpFormatter.formatWithUnit(profit.getGpPerDay()) + "/day");
		}
		else
		{
			reasons.add("Real Ironman net: " + GpFormatter.formatPerHour(profit.getNetGp()));
		}

		if (matchedGear != null && !matchedGear.isEmpty())
		{
			reasons.add("Matched gear detected: " + String.join(", ", matchedGear));
		}
		else if ("corrupted_gauntlet".equals(method.getId()))
		{
			reasons.add("Zero gear or supply cost required");
		}
		if (method.getInitialCapitalGp() == 0)
		{
			reasons.add("Zero starting capital needed");
		}
		if (method.getTotalXpPerHour() >= 40_000)
		{
			reasons.add("Strong XP synergy (" + GpFormatter.formatCompact(method.getTotalXpPerHour()) + " XP/hr)");
		}
		if (account != null && account.getAccountMode().isHardcore() && !method.isHcimSafe())
		{
			reasons.add("HCIM Warning: dangerous death risk");
		}
		return reasons;
	}

	private boolean hasBankedProcessingSupplies(MoneyMakingMethod method, AccountSnapshot account)
	{
		if (account == null || !account.isLoggedIn())
		{
			return false;
		}
		if ("processing_runite_ore".equals(method.getId()))
		{
			return account.getObservedItemCount(451) >= 100 || account.getObservedItemCount(2363) >= 100;
		}
		if ("processing_adamantite_ore".equals(method.getId()))
		{
			return account.getObservedItemCount(449) >= 200 || account.getObservedItemCount(2361) >= 200;
		}
		return true;
	}

	private List<String> detectMatchedGear(MoneyMakingMethod method, AccountSnapshot account)
	{
		if (method == null || account == null || !account.isLoggedIn())
		{
			return Collections.emptyList();
		}
		Map<Integer, String> signatures = METHOD_GEAR_SIGNATURES.get(method.getId());
		if (signatures == null || signatures.isEmpty())
		{
			return Collections.emptyList();
		}
		List<String> found = new ArrayList<>();
		for (Map.Entry<Integer, String> entry : signatures.entrySet())
		{
			if (account.hasItemAnywhere(entry.getKey()) && !found.contains(entry.getValue()))
			{
				found.add(entry.getValue());
				if (found.size() >= 3)
				{
					break;
				}
			}
		}
		return found;
	}

	private static Map<String, Map<Integer, String>> buildGearSignatures()
	{
		Map<String, Map<Integer, String>> map = new LinkedHashMap<>();

		Map<Integer, String> doubleNats = new LinkedHashMap<>();
		doubleNats.put(19476, "Achievement diary cape");
		doubleNats.put(13069, "Achievement diary cape");
		doubleNats.put(26850, "Raiments of the Eye");
		doubleNats.put(26852, "Raiments of the Eye");
		doubleNats.put(26784, "Colossal pouch");
		map.put("double_nature_runes_diary_cape", doubleNats);

		Map<Integer, String> hydra = new LinkedHashMap<>();
		hydra.put(22978, "Dragon hunter lance");
		hydra.put(20997, "Twisted bow");
		hydra.put(25865, "Bow of faerdhinen");
		hydra.put(25867, "Bow of faerdhinen (c)");
		hydra.put(12926, "Toxic blowpipe");
		hydra.put(22951, "Brimstone boots");
		map.put("alchemical_hydra", hydra);

		Map<Integer, String> vorkath = new LinkedHashMap<>();
		vorkath.put(22978, "Dragon hunter lance");
		vorkath.put(21012, "Dragon hunter crossbow");
		vorkath.put(12018, "Salve amulet (ei)");
		vorkath.put(26782, "Salve amulet (ei)");
		vorkath.put(13072, "Elite void");
		vorkath.put(11283, "Dragonfire shield");
		vorkath.put(21633, "Dragonfire ward");
		map.put("vorkath_pvm", vorkath);

		Map<Integer, String> revHigh = new LinkedHashMap<>();
		revHigh.put(27655, "Webweaver bow");
		revHigh.put(22550, "Craw's bow");
		revHigh.put(27660, "Ursine chainmace");
		revHigh.put(22545, "Viggora's chainmace");
		revHigh.put(27665, "Accursed sceptre");
		revHigh.put(21816, "Bracelet of ethereum");
		revHigh.put(21817, "Bracelet of ethereum");
		revHigh.put(12018, "Salve amulet (ei)");
		revHigh.put(22557, "Amulet of avarice");
		map.put("revenants_knights_dragons_high", revHigh);
		map.put("revenants_orks_mid", revHigh);

		Map<Integer, String> muspah = new LinkedHashMap<>();
		muspah.put(25865, "Bow of faerdhinen");
		muspah.put(25867, "Bow of faerdhinen (c)");
		muspah.put(20997, "Twisted bow");
		muspah.put(27275, "Tumeken's shadow");
		muspah.put(12899, "Trident of the swamp");
		muspah.put(26374, "Zaryte crossbow");
		map.put("phantom_muspah", muspah);

		Map<Integer, String> runeDragons = new LinkedHashMap<>();
		runeDragons.put(22978, "Dragon hunter lance");
		runeDragons.put(26219, "Osmumten's fang");
		runeDragons.put(22326, "Justiciar");
		runeDragons.put(11283, "Dragonfire shield");
		map.put("rune_dragons", runeDragons);

		Map<Integer, String> sepulchre = new LinkedHashMap<>();
		sepulchre.put(24736, "Hallowed ring");
		sepulchre.put(24737, "Strange old lockpick");
		map.put("hallowed_sepulchre_f5", sepulchre);
		map.put("hallowed_sepulchre_f3_4", sepulchre);

		Map<Integer, String> charredRunite = new LinkedHashMap<>();
		charredRunite.put(23680, "Crystal pickaxe");
		charredRunite.put(11920, "Dragon pickaxe");
		charredRunite.put(25539, "Celestial ring");
		charredRunite.put(25541, "Celestial ring");
		charredRunite.put(13107, "Varrock armour 4");
		map.put("sailing_charred_island_runite", charredRunite);

		Map<Integer, String> zulrah = new LinkedHashMap<>();
		zulrah.put(25865, "Bow of faerdhinen");
		zulrah.put(25867, "Bow of faerdhinen (c)");
		zulrah.put(12926, "Toxic blowpipe");
		zulrah.put(12899, "Trident of the swamp");
		zulrah.put(19550, "Ring of suffering");
		zulrah.put(20657, "Ring of suffering (ri)");
		map.put("zulrah_pvm", zulrah);

		Map<Integer, String> raids = new LinkedHashMap<>();
		raids.put(26219, "Osmumten's fang");
		raids.put(25865, "Bow of faerdhinen");
		raids.put(25867, "Bow of faerdhinen (c)");
		raids.put(13576, "Dragon warhammer");
		raids.put(27275, "Tumeken's shadow");
		map.put("raids_cox_toa", raids);

		Map<Integer, String> bloodRc = new LinkedHashMap<>();
		bloodRc.put(26850, "Raiments of the Eye");
		bloodRc.put(26852, "Raiments of the Eye");
		bloodRc.put(26390, "Blood essence");
		map.put("zeah_blood_runecrafting", bloodRc);
		map.put("zmi_ourania_runecrafting", doubleNats);

		Map<Integer, String> thieving = new LinkedHashMap<>();
		thieving.put(5553, "Rogue equipment");
		thieving.put(5554, "Rogue equipment");
		thieving.put(13124, "Ardougne cloak 4");
		thieving.put(13123, "Ardougne cloak 3");
		map.put("ardougne_knights", thieving);
		map.put("wealthy_citizens_varlamore", thieving);

		return map;
	}

	private boolean matchesSortFilter(MoneyMakingMethod method, SortMode mode)
	{
		switch (mode)
		{
			case BEST_PASSIVE:
				return method.isPassiveOrDaily() || method.hasCategory(MethodCategory.PASSIVE);
			case BEST_PVM:
				return method.hasCategory(MethodCategory.PVM) || method.hasCategory(MethodCategory.SLAYER) || method.hasCategory(MethodCategory.REVENANTS);
			case BEST_SKILLING:
				return method.hasCategory(MethodCategory.SKILLING) || method.hasCategory(MethodCategory.THIEVING) || method.hasCategory(MethodCategory.SAILING);
			case BEST_WILDERNESS:
				return method.isWilderness();
			case BEST_NON_WILDERNESS:
				return !method.isWilderness();
			default:
				return true;
		}
	}

	private boolean matchesQuery(MoneyMakingMethod method, String query)
	{
		if (method.getName() != null && method.getName().toLowerCase().contains(query))
		{
			return true;
		}
		if (method.getDescription() != null && method.getDescription().toLowerCase().contains(query))
		{
			return true;
		}
		if (method.getLocation() != null && method.getLocation().toLowerCase().contains(query))
		{
			return true;
		}
		if (method.getPrimaryCategory() != null && method.getPrimaryCategory().getDefaultLabel().toLowerCase().contains(query))
		{
			return true;
		}
		return false;
	}

	private Comparator<MethodRecommendation> comparatorFor(SortMode mode)
	{
		switch (mode)
		{
			case HIGHEST_RAW_GP:
				return Comparator.comparingLong((MethodRecommendation r) -> r.getProfit().getRawGp()).reversed()
					.thenComparing(Comparator.comparingDouble(MethodRecommendation::getScore).reversed());
			case HIGHEST_NET_GP:
				return Comparator.comparingLong((MethodRecommendation r) -> r.getProfit().getNetGp()).reversed();
			case HIGHEST_SUSTAINABLE_GP:
				return Comparator.comparingLong((MethodRecommendation r) -> r.getProfit().getSustainableGpPerHour()).reversed();
			case HIGHEST_IMMEDIATE_GP:
				return Comparator.comparingLong((MethodRecommendation r) -> r.getProfit().getImmediateGpPerHour()).reversed();
			case LOWEST_REQUIREMENTS:
				return Comparator.comparingInt((MethodRecommendation r) -> r.getMethod().getRequiredSkills().size()
						+ r.getMethod().getRequiredQuests().size() + r.getMethod().getRequiredDiaries().size())
					.thenComparing(Comparator.comparingDouble(MethodRecommendation::getScore).reversed());
			case LOWEST_CAPITAL:
				return Comparator.comparingLong((MethodRecommendation r) -> r.getMethod().getInitialCapitalGp())
					.thenComparing(Comparator.comparingDouble(MethodRecommendation::getScore).reversed());
			case LOWEST_INTENSITY:
				return Comparator.comparingInt((MethodRecommendation r) -> r.getMethod().getIntensity().getScore())
					.thenComparing(Comparator.comparingDouble(MethodRecommendation::getScore).reversed());
			case BEST_XP_AND_GP:
				return Comparator.comparingDouble((MethodRecommendation r) ->
					r.getProfit().getNetGp() * 0.6 + r.getMethod().getTotalXpPerHour() * 4.0).reversed();
			default:
				return Comparator.comparingDouble(MethodRecommendation::getScore).reversed();
		}
	}
}
