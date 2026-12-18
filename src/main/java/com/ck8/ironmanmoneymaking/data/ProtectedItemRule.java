package com.ck8.ironmanmoneymaking.data;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Declarative rule flagging valuable Ironman items that should be protected or reserved
 * before calculating liquidatable bank surplus.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProtectedItemRule
{
	private int itemId;
	private String itemName;
	private String severity; // CRITICAL, HIGH, MEDIUM, INFO
	private int defaultMinimumReserve;
	@Builder.Default
	private List<String> reasons = new ArrayList<>();
	private String warningMessage;
	private boolean uniqueOrHardToReplace;
}
