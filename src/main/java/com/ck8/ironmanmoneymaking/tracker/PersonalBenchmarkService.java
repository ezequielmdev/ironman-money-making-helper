package com.ck8.ironmanmoneymaking.tracker;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * Compares a player's observed session GP/hr against the documented OSRS Wiki rate,
 * presenting evidence-based possible causes without claiming unproven root causes.
 */
@Singleton
public class PersonalBenchmarkService
{
	public PersonalBenchmark compare(MoneyMakingMethod method, List<SessionRecord> history, AccountSnapshot account)
	{
		long wikiRate = method != null ? method.getTypicalGpPerHour() : 0L;
		long totalDurationMs = 0L;
		long totalNetGp = 0L;
		int count = 0;

		if (history != null && method != null)
		{
			for (SessionRecord s : history)
			{
				if (method.getId().equals(s.getMethodId()) && s.getActiveDurationMs() > 0)
				{
					totalDurationMs += s.getActiveDurationMs();
					totalNetGp += s.getNetRealizedAndUnrealizedGp();
					count++;
				}
			}
		}

		long personalRate = totalDurationMs > 0
			? Math.round(totalNetGp / (totalDurationMs / 3_600_000.0))
			: 0L;
		long delta = count > 0 ? personalRate - wikiRate : 0L;
		double ratio = (count > 0 && wikiRate > 0) ? ((double) personalRate / wikiRate) : 0.0;

		List<String> possibleFactors = new ArrayList<>();
		if (count == 0)
		{
			possibleFactors.add("No completed sessions recorded yet for this method.");
		}
		else
		{
			if (totalDurationMs < 30L * 60L * 1000L)
			{
				possibleFactors.add("Small sample size (<30 min): RNG / drop variance can skew observed rate.");
			}
			if (account != null && account.isLoggedIn() && method != null && method.getRecommendedSkills() != null)
			{
				for (Map.Entry<String, Integer> rec : method.getRecommendedSkills().entrySet())
				{
					int actual = account.getSkillLevel(rec.getKey());
					if (actual >= 0 && actual < rec.getValue())
					{
						possibleFactors.add("Below recommended " + rec.getKey() + " level (" + actual + " vs " + rec.getValue() + " recommended).");
					}
				}
			}
			if (delta < 0)
			{
				possibleFactors.add("Possible factors: banking/prep downtime, supply consumption, alch conversion time, or gear differences.");
			}
			else if (delta > 0)
			{
				possibleFactors.add("Outperforming Wiki baseline (favorable RNG, high efficiency, or upgraded gear/stats).");
			}
		}

		return PersonalBenchmark.builder()
			.methodId(method != null ? method.getId() : "")
			.wikiEstimatedGpPerHour(wikiRate)
			.personalObservedGpPerHour(personalRate)
			.deltaGpPerHour(delta)
			.ratioToWiki(ratio)
			.sessionsCount(count)
			.totalTrackedMinutes(totalDurationMs / 60_000.0)
			.possibleFactors(possibleFactors)
			.build();
	}

	@Value
	@Builder
	public static class PersonalBenchmark
	{
		String methodId;
		long wikiEstimatedGpPerHour;
		long personalObservedGpPerHour;
		long deltaGpPerHour;
		double ratioToWiki;
		int sessionsCount;
		double totalTrackedMinutes;
		List<String> possibleFactors;
	}
}
