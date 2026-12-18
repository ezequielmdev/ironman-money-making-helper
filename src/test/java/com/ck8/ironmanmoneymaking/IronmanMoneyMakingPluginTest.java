package com.ck8.ironmanmoneymaking;

import com.ck8.ironmanmoneymaking.plugin.IronmanMoneyMakingPlugin;
import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Official RuneLite developer-mode launcher for testing Ironman Money Making Helper locally.
 */
public class IronmanMoneyMakingPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(IronmanMoneyMakingPlugin.class);
		RuneLite.main(args);
	}
}
