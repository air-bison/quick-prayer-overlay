package com.quickprayeroverlay;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class QuickPrayerOverlayPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(QuickPrayerOverlayPlugin.class);
		RuneLite.main(args);
	}
}
