package com.quickprayeroverlay;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Shows the quick prayers at a fixed position on the screen.
 */
class QuickPrayerPanelOverlay extends OverlayPanel
{
	private final QuickPrayerOverlayPlugin plugin;
	private final QuickPrayerOverlayConfig config;

	@Inject
	private QuickPrayerPanelOverlay(QuickPrayerOverlayPlugin plugin, QuickPrayerOverlayConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		// Without a default size, icons only wrap once the overlay has been resized
		panelComponent.setPreferredSize(new Dimension());
		panelComponent.setWrap(true);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (config.attachToPlayer())
		{
			return null;
		}

		plugin.addIcons(panelComponent);
		return super.render(graphics);
	}
}
