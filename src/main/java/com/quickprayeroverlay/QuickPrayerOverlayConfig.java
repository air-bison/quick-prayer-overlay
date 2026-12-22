package com.quickprayeroverlay;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;
import net.runelite.client.ui.overlay.components.ComponentOrientation;

@ConfigGroup(QuickPrayerOverlayConfig.GROUP)
public interface QuickPrayerOverlayConfig extends Config
{
	String GROUP = "quick-prayer-overlay";

	@Range(min = 10, max = QuickPrayerOverlayPlugin.SPRITE_SIZE)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "iconSize",
		name = "Icon Size",
		description = "Size of the prayer icons, up to their original size of 30 pixels",
		position = 1
	)
	default int iconSize()
	{
		return 20;
	}

	@Range(min = 10, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "opacity",
		name = "Opacity",
		description = "Opacity of the prayer icons",
		position = 2
	)
	default int opacity()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "showBackground",
		name = "Show Background",
		description = "Display a background box behind the prayer icons",
		position = 3
	)
	default boolean showBackground()
	{
		return false;
	}

	@ConfigItem(
		keyName = "orientation",
		name = "Orientation",
		description = "Whether to display the prayer icons horizontally or vertically",
		position = 4
	)
	default ComponentOrientation orientation()
	{
		return ComponentOrientation.HORIZONTAL;
	}

	@ConfigItem(
		keyName = "attachToPlayer",
		name = "Attach to Player",
		description = "Display the prayer icons at your character instead of at a fixed position on the screen",
		position = 5
	)
	default boolean attachToPlayer()
	{
		return false;
	}

	@ConfigItem(
		keyName = "playerAnchor",
		name = "Icon Anchor Point",
		description = "Where on your character the prayer icons are anchored when attached to your character",
		position = 6
	)
	default PlayerAnchor playerAnchor()
	{
		return PlayerAnchor.FEET;
	}

	@Range(min = -500, max = 500)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "horizontalOffset",
		name = "Horizontal Offset",
		description = "Moves the icons right (positive) or left (negative) from the anchor point",
		position = 7
	)
	default int horizontalOffset()
	{
		return 0;
	}

	@Range(min = -500, max = 500)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "verticalOffset",
		name = "Vertical Offset",
		description = "Moves the icons up (positive) or down (negative) from the anchor point",
		position = 8
	)
	default int verticalOffset()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "hiddenPrayers",
		name = "Hidden Prayers",
		description = "Comma-separated list of prayer names to hide from the overlay (e.g. Protect from Melee, Piety)",
		position = 9
	)
	default String hiddenPrayers()
	{
		return "";
	}
}
