package com.ck8.ironmanmoneymaking.account;

/**
 * OSRS account types derived from RuneLite Varbits.ACCOUNT_TYPE.
 */
public enum AccountMode
{
	STANDARD("Standard", false, false, false, false),
	IRONMAN("Ironman", true, false, false, false),
	ULTIMATE_IRONMAN("Ultimate Ironman", true, false, true, false),
	HARDCORE_IRONMAN("Hardcore Ironman", true, true, false, false),
	GROUP_IRONMAN("Group Ironman", true, false, false, true),
	HARDCORE_GROUP_IRONMAN("Hardcore Group Ironman", true, true, false, true),
	UNRANKED_GROUP_IRONMAN("Unranked Group Ironman", true, false, false, true),
	UNKNOWN("Unknown", false, false, false, false);

	private final String displayName;
	private final boolean ironman;
	private final boolean hardcore;
	private final boolean ultimate;
	private final boolean group;

	AccountMode(String displayName, boolean ironman, boolean hardcore, boolean ultimate, boolean group)
	{
		this.displayName = displayName;
		this.ironman = ironman;
		this.hardcore = hardcore;
		this.ultimate = ultimate;
		this.group = group;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	public boolean isIronman()
	{
		return ironman;
	}

	public boolean isHardcore()
	{
		return hardcore;
	}

	public boolean isUltimate()
	{
		return ultimate;
	}

	public boolean isGroup()
	{
		return group;
	}

	/**
	 * Maps Varbits.ACCOUNT_TYPE integer values documented in OSRS/RuneLite:
	 * 0 = Normal, 1 = Ironman, 2 = Ultimate Ironman, 3 = Hardcore Ironman,
	 * 4 = Group Ironman, 5 = Hardcore Group Ironman, 6 = Unranked Group Ironman.
	 */
	public static AccountMode fromAccountTypeVarbit(int varbitValue)
	{
		switch (varbitValue)
		{
			case 0:
				return STANDARD;
			case 1:
				return IRONMAN;
			case 2:
				return ULTIMATE_IRONMAN;
			case 3:
				return HARDCORE_IRONMAN;
			case 4:
				return GROUP_IRONMAN;
			case 5:
				return HARDCORE_GROUP_IRONMAN;
			case 6:
				return UNRANKED_GROUP_IRONMAN;
			default:
				return UNKNOWN;
		}
	}
}
