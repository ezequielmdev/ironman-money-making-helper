package com.ck8.ironmanmoneymaking.wilderness;

import com.ck8.ironmanmoneymaking.data.WildernessMethodInfo;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class WildernessRiskAssessment
{
	WildernessMethodInfo wildernessMethod;
	long grossGpPerHour;
	long supplyCostPerHour;
	long expectedDeathLossPerHour;
	long netRiskAdjustedGpPerHour;
	double effectiveActiveRatioAfterRegear;
	long bestSafeAlternativeGpPerHour;
	String bestSafeAlternativeName;
	long netAdvantageOverSafeGpPerHour;
	boolean hcimCriticalWarning;
	String warningMessage;
	List<String> safeAlternativeNames;
}
