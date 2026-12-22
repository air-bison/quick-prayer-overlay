package com.quickprayeroverlay;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.PanelComponent;

/**
 * Shows the quick prayers attached to the local player.
 */
class QuickPrayerPlayerOverlay extends Overlay
{
	private final Client client;
	private final QuickPrayerOverlayPlugin plugin;
	private final QuickPrayerOverlayConfig config;
	private final PanelComponent panelComponent = new PanelComponent();

	@Inject
	private QuickPrayerPlayerOverlay(Client client, QuickPrayerOverlayPlugin plugin, QuickPrayerOverlayConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Player player = client.getLocalPlayer();
		if (!config.attachToPlayer() || player == null)
		{
			return null;
		}

		Point anchor = Perspective.localToCanvas(client, player.getLocalLocation(),
			player.getWorldView().getPlane(), config.playerAnchor().getHeight(player));
		if (anchor == null)
		{
			return null;
		}

		panelComponent.getChildren().clear();
		plugin.addIcons(panelComponent);

		Rectangle bounds = panelComponent.getBounds();
		panelComponent.setPreferredLocation(new java.awt.Point(
			anchor.getX() - bounds.width / 2 + config.horizontalOffset(),
			anchor.getY() - bounds.height / 2 - config.verticalOffset()));
		panelComponent.render(graphics);

		// Reporting a size would make the overlay draggable
		return null;
	}
}
