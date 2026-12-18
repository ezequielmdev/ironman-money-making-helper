package com.ck8.ironmanmoneymaking.recommendation;

import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.profit.ProfitBreakdown;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluation;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class MethodRecommendation
{
	MoneyMakingMethod method;
	RequirementEvaluation evaluation;
	ProfitBreakdown profit;
	double score;
	List<String> reasons;
	@Builder.Default
	List<String> matchedGear = Collections.emptyList();
}
