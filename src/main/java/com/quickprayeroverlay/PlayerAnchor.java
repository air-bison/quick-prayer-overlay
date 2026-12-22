package com.quickprayeroverlay;

import lombok.RequiredArgsConstructor;
import net.runelite.api.Player;

@RequiredArgsConstructor
public enum PlayerAnchor
{
	HEAD(1),
	NECK(0.75f),
	MIDDLE(0.5f),
	FEET(0);

	private final float heightFraction;

	int getHeight(Player player)
	{
		return Math.round(player.getLogicalHeight() * heightFraction);
	}
}
