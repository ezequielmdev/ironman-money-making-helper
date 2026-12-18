package com.ck8.ironmanmoneymaking.requirements;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class RequirementEvaluation
{
	RequirementStatus status;
	@Builder.Default
	Map<String, Integer> missingSkillLevels = Collections.emptyMap();
	@Builder.Default
	List<String> missingQuests = Collections.emptyList();
	@Builder.Default
	List<String> missingDiaries = Collections.emptyList();
	@Builder.Default
	List<String> unknownChecks = Collections.emptyList();
	@Builder.Default
	List<Integer> missingRequiredItems = Collections.emptyList();
	@Builder.Default
	List<String> warnings = Collections.emptyList();
	long missingCapitalGp;
	int totalSkillLevelGap;

	public boolean isUnlockedOrReady()
	{
		return status == RequirementStatus.AVAILABLE;
	}
}
