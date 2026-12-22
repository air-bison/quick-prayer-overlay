package com.quickprayeroverlay;

import com.google.inject.Provides;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.ParamID;
import net.runelite.api.ScriptID;
import net.runelite.api.SpritePixels;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import net.runelite.client.ui.overlay.components.ImageComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Quick Prayer Overlay",
	description = "Shows your selected quick prayers on screen or attached to your character",
	tags = {"prayer", "quick-prayer", "icons"}
)
public class QuickPrayerOverlayPlugin extends Plugin
{
	static final int SPRITE_SIZE = 30;

	private static final String RESOURCE_PACKS_CONFIG_GROUP = "resourcepacks";

	// Prayer params missing from ParamID
	private static final int OC_PRAYER_NAME = 1752;
	private static final int OC_PRAYER_SPRITE_OFF = 1756;
	private static final int OC_PRAYER_SPRITE_ON = 1757;
	private static final int OC_PRAYER_UPGRADE = 1760;

	private static final ConvolveOp SHARPEN = new ConvolveOp(new Kernel(3, 3, new float[]{
		0, -0.15f, 0,
		-0.15f, 1.6f, -0.15f,
		0, -0.15f, 0
	}), ConvolveOp.EDGE_NO_OP, null);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private SpriteManager spriteManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private QuickPrayerPanelOverlay panelOverlay;

	@Inject
	private QuickPrayerPlayerOverlay playerOverlay;

	@Inject
	private QuickPrayerOverlayConfig config;

	private final Map<Integer, QuickPrayer> prayers = new HashMap<>();
	private final Map<Integer, BufferedImage> icons = new ConcurrentHashMap<>();
	private final QuickPrayerSelection selection = new QuickPrayerSelection();
	private int prayerbook = -1;
	private volatile List<QuickPrayer> selectedPrayers = List.of();

	@Provides
	QuickPrayerOverlayConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(QuickPrayerOverlayConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(panelOverlay);
		overlayManager.add(playerOverlay);
		clientThread.invokeLater(this::updateSelectedPrayers);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(panelOverlay);
		overlayManager.remove(playerOverlay);
		selectedPrayers = List.of();
		icons.clear();
		prayerbook = -1;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			updateSelectedPrayers();
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			selectedPrayers = List.of();
			prayerbook = -1;
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() == ScriptID.PRAYER_REDRAW)
		{
			updateSelectedPrayers();
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		int varbitId = event.getVarbitId();
		if (varbitId == VarbitID.QUICKPRAYER_SELECTED
			|| varbitId == VarbitID.QUICKPRAYER_SELECTED_RUINOUS
			|| varbitId == VarbitID.PRAYERBOOK)
		{
			updateSelectedPrayers();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (event.getGroup().equals(QuickPrayerOverlayConfig.GROUP)
			|| event.getGroup().equals(RESOURCE_PACKS_CONFIG_GROUP))
		{
			clientThread.invokeLater(() ->
			{
				icons.clear();
				updateSelectedPrayers();
			});
		}
	}

	void addIcons(PanelComponent panel)
	{
		panel.setOrientation(config.orientation());
		panel.setBackgroundColor(config.showBackground() ? ComponentConstants.STANDARD_BACKGROUND_COLOR : null);
		panel.setGap(new Point(2, 2));

		for (QuickPrayer prayer : selectedPrayers)
		{
			BufferedImage icon = icons.get(prayer.getSpriteId());
			if (icon != null)
			{
				panel.getChildren().add(new ImageComponent(icon));
			}
		}
	}

	private void updateSelectedPrayers()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		int currentPrayerbook = client.getVarbitValue(VarbitID.PRAYERBOOK);
		if (currentPrayerbook != prayerbook)
		{
			prayerbook = currentPrayerbook;
			prayers.clear();
			selection.reset();
		}

		boolean ruinous = prayerbook == 1;
		updatePrayers(client.getEnum(ruinous ? EnumID.PRAYERS_RUINOUS : EnumID.PRAYERS_NORMAL));

		int selected = selection.update(client.getVarbitValue(
			ruinous ? VarbitID.QUICKPRAYER_SELECTED_RUINOUS : VarbitID.QUICKPRAYER_SELECTED), prayers.values());
		List<String> hidden = Text.fromCSV(config.hiddenPrayers().toLowerCase());

		selectedPrayers = prayers.values().stream()
			.filter(prayer -> (selected & 1 << prayer.getId()) != 0)
			.filter(prayer -> !hidden.contains(prayer.getName().toLowerCase()))
			.sorted(Comparator.comparingInt(QuickPrayer::getLevel).thenComparingInt(QuickPrayer::getId))
			.collect(Collectors.toUnmodifiableList());
		selectedPrayers.forEach(prayer -> loadIcon(prayer.getSpriteId()));
	}

	/**
	 * Reads the prayers from the prayerbook interface. Prayers are kept when their button isn't available, as is the case
	 * while the quick prayer setup is open.
	 */
	private void updatePrayers(EnumComposition prayerbookEnum)
	{
		for (int id : prayerbookEnum.getKeys())
		{
			ItemComposition basePrayer = client.getItemDefinition(prayerbookEnum.getIntValue(id));
			Widget button = client.getWidget(basePrayer.getIntValue(ParamID.OC_PRAYER_COMPONENT));
			Widget icon = button == null ? null : button.getChild(1);
			ItemComposition prayer = icon == null ? null : findDisplayedPrayer(basePrayer, icon.getSpriteId());
			if (prayer != null)
			{
				prayers.put(id, new QuickPrayer(
					id,
					prayer.getStringValue(OC_PRAYER_NAME),
					basePrayer.getIntValue(ParamID.OC_PRAYER_LEVEL),
					prayer.getIntValue(OC_PRAYER_SPRITE_ON)
				));
			}
		}
	}

	/**
	 * Unlockable prayers take the place of a lower tier one, e.g. Deadeye replaces Eagle Eye, so the button's sprite
	 * determines which of the tiers it is.
	 */
	private ItemComposition findDisplayedPrayer(ItemComposition prayer, int spriteId)
	{
		while (prayer.getIntValue(OC_PRAYER_SPRITE_OFF) != spriteId && prayer.getIntValue(OC_PRAYER_SPRITE_ON) != spriteId)
		{
			int upgrade = prayer.getIntValue(OC_PRAYER_UPGRADE);
			if (upgrade == -1)
			{
				return null;
			}
			prayer = client.getItemDefinition(upgrade);
		}
		return prayer;
	}

	private void loadIcon(int spriteId)
	{
		if (icons.containsKey(spriteId))
		{
			return;
		}

		SpritePixels override = client.getSpriteOverrides().get(spriteId);
		if (override != null)
		{
			icons.put(spriteId, createIcon(override.toBufferedImage()));
		}
		else
		{
			spriteManager.getSpriteAsync(spriteId, 0, sprite -> icons.put(spriteId, createIcon(sprite)));
		}
	}

	private BufferedImage createIcon(BufferedImage sprite)
	{
		// Prayer sprites are trimmed to varying dimensions
		BufferedImage icon = ImageUtil.resizeCanvas(sprite, SPRITE_SIZE, SPRITE_SIZE);
		int size = config.iconSize();
		if (size != SPRITE_SIZE)
		{
			icon = SHARPEN.filter(ImageUtil.resizeImage(icon, size, size), null);
		}
		return ImageUtil.alphaOffset(icon, config.opacity() / 100f);
	}
}
