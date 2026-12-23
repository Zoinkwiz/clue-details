/*
 * Copyright (c) 2024, Zoinkwiz <https://github.com/Zoinkwiz>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.cluedetails;

import com.cluedetails.bank.banktab.ClueBankTab;
import com.cluedetails.panels.ClueDetailsParentPanel;
import com.cluedetails.panels.ItemDetails;
import com.cluedetails.tools.ClueDetailsWorldMapPoint;
import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.TreeMap;
import javax.inject.Inject;
import javax.inject.Named;
import javax.swing.*;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemID;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.ScriptID;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.FocusChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.PostClientTick;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.ComponentID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.Notifier;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.events.ClientShutdown;
import net.runelite.client.events.InfoBoxMenuClicked;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.cluescrolls.clues.hotcold.HotColdLocation;
import net.runelite.client.plugins.fairyring.FairyRing;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
		name = "Clue Details",
		description = "Provides details and highlighting for clues on the floor",
		tags = {"clue", "overlay"}
)
@PluginDependency(BankTagsPlugin.class)
public class ClueDetailsPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClueDetailsConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ClueDetailsOverlay infoOverlay;

	@Inject
	private ClueGroundOverlay groundOverlay;

	@Inject
	private ClueDetailsTagsOverlay tagsOverlay;

	@Inject
	private ClueDetailsInventoryOverlay inventoryOverlay;

	@Getter
	@Inject
	private ClueDetailsItemsOverlay itemsOverlay;

	@Getter
	@Inject
	private ClueDetailsWidgetsOverlay widgetsOverlay;

	@Inject
	private ClueSaverWidgetOverlay clueThreeStepSaverWidgetOverlay;

	@Inject
	private EventBus eventBus;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ClueDetailsSharingManager clueDetailsSharingManager;

	@Inject
	private ConfigManager configManager;

	@Getter
	@Inject
	private ItemManager itemManager;

	@Getter
	@Inject
	@Named("developerMode")
	private boolean developerMode;

	@Getter
	@Inject
	Gson gson;

	@Getter
	@Inject
	private ClueInventoryManager clueInventoryManager;

	@Getter
	@Inject
	private ClueWidgetManager clueWidgetManager;

	@Getter
	@Inject
	private ClueGroundManager clueGroundManager;

	@Getter
	@Inject
	private ClueBankManager clueBankManager;

	@Getter
	@Inject
	private ClueBankTab clueBankTab;

	@Getter
	@Inject
	private CluePreferenceManager cluePreferenceManager;

	@Inject
	private ClueSaver clueSaver;

	@Getter
	@Inject
	private ChatMessageManager chatMessageManager;

	@Getter
	@Inject
	private ColorPickerManager colorPickerManager;

	@Inject
	@Getter
	private Notifier notifier;

	@Inject
	private WorldMapPointManager worldMapPointManager;

	@Inject
	private InfoBoxManager infoBoxManager;

	@Getter
	private final List<ClueGroundTimer> clueGroundTimers = new ArrayList<>();

	@Getter
	private ClueDetailsParentPanel panel;

	private NavigationButton navButton;

	private boolean profileChanged;

	@Getter
	public static int currentTick;

	@Getter
	public static int currentPlane;

	public static final String CLUE_GROUND_TIMER_TARGET = "Tracked Clues";
	private static final String CLUE_GROUND_TIMER_CLEAR = "Clear";
	private static final String CLUE_GROUND_TIMER_LOCATE = "Locate";
	private static final String CLUE_GROUND_TIMER_UNLOCATE = "Unlocate";
	// Suffix used on combined timers to clarify
	// these options only act on the oldest tile, not every combined pile
	private static final String OLDEST_SUFFIX = " Oldest";
	private static final String CLUE_GROUND_TIMER_CLEAR_OLDEST = CLUE_GROUND_TIMER_CLEAR + OLDEST_SUFFIX;
	private static final String CLUE_GROUND_TIMER_LOCATE_OLDEST = CLUE_GROUND_TIMER_LOCATE + OLDEST_SUFFIX;
	private static final String CLUE_GROUND_TIMER_UNLOCATE_OLDEST = CLUE_GROUND_TIMER_UNLOCATE + OLDEST_SUFFIX;

	@Getter @Setter
	private boolean fairyRingOpen = false;

	// Matches first occurrence of a validly formed fairy ring code or the word hideout.
	private final String fairyRingRegex = "(?:^|.*?\\b)(?<code>[A-D][I-L][P-S]|[A-D] [I-L] [P-S]|HIDEOUT)(?:$|\\b.*)";
	private final Pattern fairyRingPattern = Pattern.compile(fairyRingRegex);
	private final Pattern fairyRingPatternInsensitive = Pattern.compile(fairyRingRegex, Pattern.CASE_INSENSITIVE);

	private final HashSet<String> validFairyRings = new HashSet<>();

	// Built on the client thread and read from the Swing thread, so it is only ever replaced whole
	@Getter
	private volatile List<ItemDetails> allItems = List.of();

	@Override
	protected void startUp() throws Exception
	{
		startUpOverlays();

		clueSaver.startUp();
		clueGroundManager.startUp();

		clueBankTab.startUp();
		clueBankTab.register(eventBus);

		Clues.rebuildFilteredCluesCache();

		populateValidFairyRings();

		populateAllItems();

		final BufferedImage icon = ImageUtil.loadImageResource(getClass(), "/icon.png");

		panel = new ClueDetailsParentPanel(configManager, gson, cluePreferenceManager, config, clueDetailsSharingManager, this);
		navButton = NavigationButton.builder()
				.tooltip("Clue Details")
				.icon(icon)
				.priority(7)
				.panel(panel)
				.build();

		if (config.showSidebar())
		{
			clientToolbar.addNavigation(navButton);
		}
	}

	@Override
	protected void shutDown() throws Exception
	{
		shutDownOverlays();

		clueGroundManager.shutDown();

		clueBankTab.unregister(eventBus);
		clueBankTab.shutDown();

		clientToolbar.removeNavigation(navButton);

		clueGroundManager.saveStateToConfig();
		clueBankManager.saveStateToConfig();

		for (ClueGroundTimer timer : clueGroundTimers)
		{
			infoBoxManager.removeInfoBox(timer);
		}

		worldMapPointManager.removeIf(ClueDetailsWorldMapPoint.class::isInstance);

		resetIdleTimeout();
	}

	private void startUpOverlays()
	{
		overlayManager.add(infoOverlay);
		eventBus.register(infoOverlay);

		overlayManager.add(groundOverlay);
		eventBus.register(groundOverlay);

		overlayManager.add(clueThreeStepSaverWidgetOverlay);
		overlayManager.add(tagsOverlay);
		overlayManager.add(widgetsOverlay);

		overlayManager.add(inventoryOverlay);
		eventBus.register(inventoryOverlay);

		overlayManager.add(itemsOverlay);
		eventBus.register(itemsOverlay);
	}

	private void shutDownOverlays()
	{
		overlayManager.remove(infoOverlay);
		eventBus.unregister(infoOverlay);

		overlayManager.remove(groundOverlay);
		eventBus.unregister(groundOverlay);

		overlayManager.remove(tagsOverlay);

		overlayManager.remove(inventoryOverlay);
		eventBus.unregister(inventoryOverlay);

		overlayManager.remove(itemsOverlay);
		eventBus.unregister(itemsOverlay);

		overlayManager.remove(widgetsOverlay);

		overlayManager.remove(clueThreeStepSaverWidgetOverlay);

		clientToolbar.removeNavigation(navButton);

		clueGroundManager.saveStateToConfig();
		clueBankManager.saveStateToConfig();

		resetClueGroundTimers();
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.INVENTORY.getId())
		{
			itemsOverlay.invalidateCache();
			clueInventoryManager.updateInventory(event.getItemContainer());
			clueSaver.scanInventory();
			clueBankTab.refreshBankTab();
		}
		else if (event.getContainerId() == InventoryID.BANK.getId())
		{
			clueBankManager.handleBankChange(event.getItemContainer());
		}

	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() >= InterfaceID.TRAIL_MAP01 // Beginner map clue Champion's Guild
			&& event.getGroupId() <= InterfaceID.TRAIL_MAP11) // Beginner map clue Wizard's Tower
		{
			clueInventoryManager.updateClueText(event.getGroupId(), ItemID.CLUE_SCROLL_BEGINNER);
		}
		else if (event.getGroupId() == ComponentID.CLUESCROLL_TEXT >> 16)
		{
			clientThread.invokeLater(() ->
			{
				Widget clueScrollText = client.getWidget(ComponentID.CLUESCROLL_TEXT);
				if (clueScrollText != null)
				{
					String text = clueScrollText.getText();
					clueInventoryManager.updateClueText(text);
					clueSaver.scanInventory();
				}
			});
		}
		else if (event.getGroupId() == InterfaceID.FAIRYRINGS && config.fairyRingAutoScroll())
		{
			setFairyRingOpen(true);
			clientThread.invokeLater(this.handleFairyRingPanel);
		}
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		if(event.getGroupId() == InterfaceID.FAIRYRINGS)
		{
			setFairyRingOpen(false);
		}
	}

	@Subscribe
	public void onPostClientTick(PostClientTick event)
	{
		if(isFairyRingOpen() && config.fairyRingAutoScroll())
		{
			adjustFairyRingWidget();
		}
	}

	@Subscribe
	public void onFocusChanged(FocusChanged e)
	{
		if (e.isFocused())
		{
			resetIdleTimeout();
		}
	}

	@Subscribe
	public void onPluginMessage(PluginMessage event)
	{
		// Subscribe to Hot Cold Helper for HotColdLocation
		if ("hot-cold-helper".equals(event.getNamespace()))
		{
			if ("location-solved".equals(event.getName()))
			{
				Map<String, Object> data = event.getData();
				if (data == null) return;

				HotColdLocation solvedLocation = HotColdLocation.valueOf(data.get("location").toString());
				if (solvedLocation != null)
				{
					clueInventoryManager.updateClueText(solvedLocation.ordinal(),
						solvedLocation.isBeginnerClue() ? ItemID.CLUE_SCROLL_BEGINNER : ItemID.CLUE_SCROLL_MASTER);
				}
			}
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		// TileItem despawn times are invalid once logged out
		if (event.getGameState() != GameState.LOGGED_IN && event.getGameState() != GameState.LOADING)
		{
			clueGroundManager.detachTileItems();
		}

		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			clueGroundManager.saveStateToConfig();
			clueBankManager.saveStateToConfig();
			profileChanged = true;
		}

		if (event.getGameState() == GameState.LOGGED_IN)
		{
			if (profileChanged)
			{
				profileChanged = false;
				clueGroundManager.loadStateFromConfig();
				clueBankManager.loadStateFromConfig();
			}
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		profileChanged = true;
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		currentTick = client.getTickCount();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		clueGroundManager.onGameTick();
		clueInventoryManager.onGameTick();

		currentPlane = client.getTopLevelWorldView().getPlane();

		renderGroundClueTimers(); // TODO: Call more efficiently
		infoBoxManager.cull(); // Explict call to clean up timers faster
		// Ground clue timers notifications
		if (!clueGroundTimers.isEmpty())
		{
			if (showNotifications())
			{
				for (ClueGroundTimer timer : clueGroundTimers)
				{
					if (!timer.isNotified() && timer.shouldNotify() && !timer.isRenotifying())
					{
						notifier.notify("Your clue scroll is about to disappear!");
						if (config.decreaseIdleTimeout())
						{
							client.setIdleTimeout(1); // client forces this to be minimum 5 minutes
						}
						if (config.groundClueTimersRenotificationTime() != 0)
						{
							timer.startRenotification();
						}
						else
						{
							timer.setNotified(true);
						}
					}
					else if (timer.isNotified() && !timer.shouldNotify())
					{
						timer.setNotified(false);
					}
				}
			}
		}
	}

	/* This gets called when:
	   Player logs in
	   Player enters from outside 3 zones distance to 3 or closer (teleport in, run in)
	   Player turns on plugin (and seems onItemSpawned is called for all existing items in scene, including
	     ones outside the 3 zone limit which're rendered
	 */
	@Subscribe
	public void onItemSpawned(ItemSpawned event)
	{
		clueGroundManager.onItemSpawned(event);
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event)
	{
		clueGroundManager.onItemDespawned(event);
	}

	@Subscribe(priority = -1) // run after ground items
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		clueInventoryManager.onMenuEntryAdded(event, cluePreferenceManager, panel);
		clueSaver.onMenuEntryAdded(event);
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event)
	{
		MenuEntry[] entries = event.getMenuEntries();
		clueSaver.onMenuOpened(event);
		clueWidgetManager.addHighlightWidgetSubmenus(entries);
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		clueSaver.onMenuOptionClicked(event);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (event.getGroup().equals("clue-details-highlights"))
		{
			infoOverlay.refreshHighlights();
		}

		if (event.getKey().equals("beginnerDetails")
			|| event.getKey().equals("easyDetails")
			|| event.getKey().equals("mediumDetails")
			|| event.getKey().equals("hardDetails")
			|| event.getKey().equals("eliteDetails")
			|| event.getKey().equals("masterDetails"))
		{
			Clues.rebuildFilteredCluesCache();
			clueInventoryManager.updateLastInventoryRefreshTime();
			clueBankTab.refreshBankTab();
		}

		if (event.getGroup().equals("clue-details-color")
			|| event.getGroup().equals("clue-details-items")
			|| event.getKey().equals("highlightInventoryClueScrolls")
			|| event.getKey().equals("highlightInventoryClueItems")
			|| event.getKey().equals("colorInventoryClueItems"))
		{
			itemsOverlay.invalidateCache();
		}

		if (event.getGroup().equals("clue-details-items")
			|| event.getGroup().equals("clue-details-text"))
		{
			clueBankTab.refreshBankTab();
		}

		if (event.getGroup().equals(config.CLUE_WIDGETS_CONFIG)
			|| event.getKey().equals("highlightInventoryClueWidgets")
			|| event.getKey().equals("widgetHighlightColor")
			|| event.getKey().equals("colorInventoryClueWidgets")
			|| event.getGroup().equals("clue-details-color"))
		{
			clueInventoryManager.updateLastInventoryRefreshTime();
		}

		if (!event.getGroup().equals(ClueDetailsConfig.class.getAnnotation(ConfigGroup.class).value()))
		{
			return;
		}

		if ("groundClueTimersDecreaseIdleTimeout".equals(event.getKey()))
		{
			String minutes_config = configManager.getConfiguration("logouttimer", "idleTimeout");

			if (minutes_config != null)
			{
				client.setIdleTimeout(50 * 60 * Integer.parseInt(minutes_config));
			}
		}

		if ("showSidebar".equals(event.getKey()))
		{
			if ("true".equals(event.getNewValue()))
			{
				clientToolbar.addNavigation(navButton);
			}
			else
			{
				clientToolbar.removeNavigation(navButton);
			}
		}

		if ("showClueBankTab".equals(event.getKey()))
		{
			if ("true".equals(event.getNewValue()))
			{
				clueBankTab.startUp();
			}
			else
			{
				clueBankTab.shutDown();
			}
		}

		if ("includeBankCluesInBankTab".equals(event.getKey()))
		{
			clueBankTab.refreshBankTab();
		}

		// Reset clueGroundTimers when showGroundClueTimers toggled off
		if ("showGroundClueTimers".equals(event.getKey()) && "false".equals(event.getNewValue()))
		{
			resetClueGroundTimers();
		}

		panel.refresh();
	}

	@Subscribe(priority = 100)
	private void onClientShutdown(ClientShutdown event)
	{
		clueGroundManager.saveStateToConfig();
		clueBankManager.saveStateToConfig();
	}

	@Provides
	ClueDetailsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ClueDetailsConfig.class);
	}

	private boolean showNotifications()
	{
		return config.groundClueTimersNotificationTime() > 0;
	}

	public void renderGroundClueTimers()
	{
		if (!config.showGroundClueTimers()) return;

		Set<WorldPoint> worldPoints = clueGroundManager.getTrackedWorldPoints();

		// Remove timers if worldPoint not managed by clueGroundManager
		clueGroundTimers.removeIf(timer-> !worldPoints.contains(timer.getWorldPoint()));
		// Remove world map point if worldPoint not managed by clueGroundManager
		worldMapPointManager.removeIf(worldMapPoint->
			worldMapPoint instanceof ClueDetailsWorldMapPoint && !worldPoints.contains(worldMapPoint.getWorldPoint()));

		// Populate timers
		for (WorldPoint worldPoint : worldPoints)
		{
			TreeMap<ClueInstance, Integer> clueInstancesWithQuantityAtWp = clueGroundManager.getClueInstancesWithQuantityAtWp(config, worldPoint);

			if (clueInstancesWithQuantityAtWp != null && clueInstancesWithQuantityAtWp.firstEntry() != null)
			{
				// Find oldest enabled clue instance at the world point
				ClueInstance oldestEnabledClueInstance = clueInstancesWithQuantityAtWp.firstEntry().getKey();
				for (ClueInstance clueInstance : clueInstancesWithQuantityAtWp.keySet())
				{
					if (clueInstance.isEnabled(config))
					{
						oldestEnabledClueInstance =  clueInstance;
						break;
					}
				}

				int despawnTick = oldestEnabledClueInstance.getDespawnTick();

				boolean createNewTimer = true;

				// Update existing timers
				for (ClueGroundTimer timer : clueGroundTimers)
				{
					if (worldPoint.equals(timer.getWorldPoint()))
					{
						timer.setClueInstancesWithQuantity(clueInstancesWithQuantityAtWp);
						timer.setDespawnTick(despawnTick);
						createNewTimer = false;
						break;
					}
				}

				if (createNewTimer)
				{
					ClueGroundTimer timer = new ClueGroundTimer(
						client,
						this,
						config,
						configManager,
						despawnTick,
						worldPoint,
						clueInstancesWithQuantityAtWp,
						getClueScrollImage()
					);
					clueGroundTimers.add(timer);
					infoBoxManager.addInfoBox(timer);
					// Set menu entries
					timer.getMenuEntries().add(new OverlayMenuEntry(MenuAction.RUNELITE_INFOBOX, CLUE_GROUND_TIMER_CLEAR, CLUE_GROUND_TIMER_TARGET));
					timer.getMenuEntries().add(new OverlayMenuEntry(MenuAction.RUNELITE_INFOBOX, CLUE_GROUND_TIMER_LOCATE, CLUE_GROUND_TIMER_TARGET));
				}
			}
		}

		updateCombinedGroundClueTimers();
	}

	// When combining is enabled, only the oldest timer is shown, with its tooltip listing
	// clues from every tracked tile.
	private void updateCombinedGroundClueTimers()
	{
		if (!config.combineGroundClueTimers())
		{
			for (ClueGroundTimer timer : clueGroundTimers)
			{
				timer.setHiddenByCombine(false);
				timer.setCombinedClueInstancesWithQuantity(null);
				timer.setCombinedNeedsAttention(false);
				updateOldestMenuLabels(timer, false);
			}
			return;
		}

		// Clear stale hidden state first so render() reflects only each timer's own eligibility below
		for (ClueGroundTimer timer : clueGroundTimers)
		{
			timer.setHiddenByCombine(false);
		}

		ClueGroundTimer soonestTimer = null;
		int activeTileCount = 0;
		for (ClueGroundTimer timer : clueGroundTimers)
		{
			if (!timer.render()) continue;
			activeTileCount++;
			if (soonestTimer == null || timer.getDespawnTick() < soonestTimer.getDespawnTick())
			{
				soonestTimer = timer;
			}
		}

		// Use a plain map keyed by ClueInstance#equals to accumulate raw entries.
		Map<ClueInstance, Integer> rawCombinedClues = new LinkedHashMap<>();
		boolean anyNeedsAttention = false;
		for (ClueGroundTimer timer : clueGroundTimers)
		{
			if (!timer.render()) continue;
			rawCombinedClues.putAll(timer.getClueInstancesWithQuantity());
			anyNeedsAttention |= timer.shouldNotify();
			timer.setHiddenByCombine(timer != soonestTimer);
			updateOldestMenuLabels(timer, timer == soonestTimer && activeTileCount > 1);
		}

		// Sum quantities across tiles for clues the current collapse setting treats as duplicates
		Map<ClueInstance, Integer> mergedClues = ClueGroundManager.mergeQuantitiesAcrossTiles(rawCombinedClues, config);

		// Sort soonest-to-despawn first, matching the single-tile infoboxes' own countdown
		List<Map.Entry<ClueInstance, Integer>> sortedEntries = new ArrayList<>(mergedClues.entrySet());
		sortedEntries.sort(Comparator.<Map.Entry<ClueInstance, Integer>>comparingInt(e -> e.getKey().getDespawnTick())
			.thenComparingLong(e -> e.getKey().getSequenceNumber()));

		Map<ClueInstance, Integer> combinedClues = new LinkedHashMap<>();
		for (Map.Entry<ClueInstance, Integer> entry : sortedEntries)
		{
			combinedClues.put(entry.getKey(), entry.getValue());
		}

		if (soonestTimer != null)
		{
			soonestTimer.setCombinedClueInstancesWithQuantity(combinedClues);
			soonestTimer.setCombinedNeedsAttention(anyNeedsAttention);
		}
	}

	// Relabels Clear/Locate/Unlocate with an "Oldest" suffix when this timer is combined
	private static void updateOldestMenuLabels(ClueGroundTimer timer, boolean showOldest)
	{
		String desiredClear = showOldest ? CLUE_GROUND_TIMER_CLEAR_OLDEST : CLUE_GROUND_TIMER_CLEAR;
		boolean hasDesiredClear = timer.getMenuEntries().stream().anyMatch(e -> desiredClear.equals(e.getOption()));
		if (!hasDesiredClear)
		{
			switchTimerLocateEntry(timer,
				showOldest ? CLUE_GROUND_TIMER_CLEAR : CLUE_GROUND_TIMER_CLEAR_OLDEST,
				desiredClear);
		}

		boolean currentlyUnlocated = timer.getMenuEntries().stream()
			.anyMatch(e -> CLUE_GROUND_TIMER_UNLOCATE.equals(e.getOption()) || CLUE_GROUND_TIMER_UNLOCATE_OLDEST.equals(e.getOption()));
		String desiredLocate = currentlyUnlocated
			? (showOldest ? CLUE_GROUND_TIMER_UNLOCATE_OLDEST : CLUE_GROUND_TIMER_UNLOCATE)
			: (showOldest ? CLUE_GROUND_TIMER_LOCATE_OLDEST : CLUE_GROUND_TIMER_LOCATE);
		boolean hasDesiredLocate = timer.getMenuEntries().stream().anyMatch(e -> desiredLocate.equals(e.getOption()));
		if (!hasDesiredLocate)
		{
			String oppositeLocate = currentlyUnlocated
				? (showOldest ? CLUE_GROUND_TIMER_UNLOCATE : CLUE_GROUND_TIMER_UNLOCATE_OLDEST)
				: (showOldest ? CLUE_GROUND_TIMER_LOCATE : CLUE_GROUND_TIMER_LOCATE_OLDEST);
			switchTimerLocateEntry(timer, oppositeLocate, desiredLocate);
		}
	}

	@Subscribe
	public void onInfoBoxMenuClicked(InfoBoxMenuClicked infoBoxMenuClicked)
	{
		String option = infoBoxMenuClicked.getEntry().getOption();
		if (option.isEmpty()) return;

		// InfoBoxMenuClicked is posted for every infobox's menu clicks, not just clue-details
		if (!(infoBoxMenuClicked.getInfoBox() instanceof ClueGroundTimer)) return;

		ClueGroundTimer clickedTimer = (ClueGroundTimer) infoBoxMenuClicked.getInfoBox();
		if (clickedTimer == null) return;
		if (!clueGroundTimers.contains(clickedTimer)) return;

		boolean oldest = option.endsWith(OLDEST_SUFFIX);

		switch (option)
		{
			// Clear infobox and tracked clues for world point
			case CLUE_GROUND_TIMER_CLEAR:
			case CLUE_GROUND_TIMER_CLEAR_OLDEST:
				infoBoxManager.removeInfoBox(clickedTimer);
				clueGroundTimers.remove(clickedTimer);
				clueGroundManager.clearBeginnerAndMasterCluesAtWorldPoint(clickedTimer.getWorldPoint());
				clueGroundManager.clearEasyToEliteCluesAtWorldPoint(clickedTimer.getWorldPoint());
				worldMapPointManager.remove(clickedTimer.getClueDetailsWorldMapPoint());
				updateCombinedGroundClueTimers();
				break;
			// Add world map point for timer
			case CLUE_GROUND_TIMER_LOCATE:
			case CLUE_GROUND_TIMER_LOCATE_OLDEST:
				worldMapPointManager.add(clickedTimer.getClueDetailsWorldMapPoint());
				switchTimerLocateEntry(clickedTimer, option, oldest ? CLUE_GROUND_TIMER_UNLOCATE_OLDEST : CLUE_GROUND_TIMER_UNLOCATE);
				break;
			// Remove world map point for timer
			case CLUE_GROUND_TIMER_UNLOCATE:
			case CLUE_GROUND_TIMER_UNLOCATE_OLDEST:
				worldMapPointManager.remove(clickedTimer.getClueDetailsWorldMapPoint());
				switchTimerLocateEntry(clickedTimer, option, oldest ? CLUE_GROUND_TIMER_LOCATE_OLDEST : CLUE_GROUND_TIMER_LOCATE);
				break;
		}
	}

	private static void switchTimerLocateEntry(ClueGroundTimer timer, String oldEntry, String newEntry)
	{
		timer.getMenuEntries().removeIf(e -> Objects.equals(e.getOption(), oldEntry));
		timer.getMenuEntries().add(new OverlayMenuEntry(MenuAction.RUNELITE_INFOBOX, newEntry, CLUE_GROUND_TIMER_TARGET));
	}

	public BufferedImage getClueScrollImage()
	{
		return itemManager.getImage(net.runelite.api.gameval.ItemID.SOTE_CLUE2);
	}

	private void resetClueGroundTimers()
	{
		for (ClueGroundTimer timer : clueGroundTimers)
		{
			infoBoxManager.removeInfoBox(timer);
		}
		clueGroundTimers.clear();
	}

	private void resetIdleTimeout()
	{
		// Only modify idle timeout if related config is enabled
		if (!config.decreaseIdleTimeout()) return;

		String minutes_config = configManager.getConfiguration("logouttimer", "idleTimeout");
		int minutes_parsed = 30; // Reset to max idle timeout if idleTimeout cannot be parsed
		if (minutes_config != null)
		{
			minutes_parsed = Integer.parseInt(minutes_config);
		}
		client.setIdleTimeout(50 * 60 * minutes_parsed);
	}

	/*
	 * Taken from Hunter Rumours Plugin
	 * Called when the fairy ring dialog is opened.
	 * Responsible for scrolling to the relevant code and highlighting it, if found in any inventory clue detail.
	 * Returns false if it needs to be called again, to work around the widget list not instantly populating after
	 * search was used.
	 */
	private final BooleanSupplier handleFairyRingPanel = () ->
	{
		String fairyRingCode = getFirstFairyRingCodeInInventoryClues();
		if (fairyRingCode == null) return true;

		Widget foundCodeWidget = findCodeWidget();
		// If widget is not found (due to search etc) then rerun only if the panel is open
		if (foundCodeWidget == null) return !isFairyRingOpen();

		// Scroll to the code entry and highlight it
		int panelScrollY = (foundCodeWidget.getRelativeY());
		int scrollable = InterfaceID.FairyringsLog.CONTENTS;
		int scrollbar = InterfaceID.FairyringsLog.SCROLLBAR;

		client.runScript(
			ScriptID.UPDATE_SCROLLBAR,
			scrollbar,
			scrollable,
			panelScrollY);
		return true;
	};

	/**
	 * Finds the first fairy ring code in inventory clue detail text.
	 *
	 * @return A String containing the fairy ring code, or null if none is found.
	 */
	private String getFirstFairyRingCodeInInventoryClues()
	{
		// Ensure we have clues in inventory
		List<String> cluesInInventoryText = clueInventoryManager.getCluesInInventory().stream()
			.filter(Objects::nonNull)
			.map(clueInventoryManager::getClueByClueItemId)
			.filter(Objects::nonNull)
			.flatMap(instance -> instance.getClueIds().stream())
			.map(Clues::forClueIdFiltered)
			.filter(clue -> clue != null && clue.isEnabled(config))
			.map(clue -> clue.getDetail(configManager))
			.collect(Collectors.toList());

		if (cluesInInventoryText.isEmpty()) return null;

		// Find the first (from top left) inventory clue with a valid fairy-ring code
		return cluesInInventoryText.stream()
			.map(clueText -> {
				Matcher m = config.autoScrollCaseSensitivity() ? fairyRingPattern.matcher(clueText) : fairyRingPatternInsensitive.matcher(clueText);
				if (m.matches())
				{
					String matchedRing = m.group("code").replace(" ", "");
					return validFairyRings.contains(matchedRing) ? matchedRing : null;
				}
				return null;
			})
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
	}

	private boolean codeWidgetMatches(Widget codeWidget, String code)
	{
		String codeWidgetCode = codeWidget.getText().replace(" ","");
		// Config check is unneeded here
		return codeWidgetCode.equalsIgnoreCase(code) || codeWidgetCode.equalsIgnoreCase("(Clue)" + code);
	}

	/**
	 * @return  Widget based on the given fairyRingCode
	 */
	private Widget findCodeWidget()
	{
		String fairyRingCode = getFirstFairyRingCodeInInventoryClues();

		if (fairyRingCode == null) return null;

		// Don't need to search for hideout
		if (fairyRingCode.equalsIgnoreCase("HIDEOUT")) return client.getWidget(InterfaceID.FairyringsLog.HIDEOUT);

		// Search through favourited fairy rings by ID
		for (int faveId = InterfaceID.FairyringsLog.FAVE_CODE_1; faveId <= InterfaceID.FairyringsLog.FAVE_CODE_10; faveId++)
		{
			Widget codeWidget = client.getWidget(faveId);
			if (codeWidget != null && codeWidgetMatches(codeWidget, fairyRingCode)) return codeWidget;
		}

		Widget codeWidgets = client.getWidget(InterfaceID.FairyringsLog.CONTENTS);
		if(codeWidgets == null) return null;

		Widget[] codeWidgetDynamicChildren = codeWidgets.getDynamicChildren();
		if(codeWidgetDynamicChildren == null) return null;

		for (Widget codeWidget : codeWidgetDynamicChildren)
		{
			if (codeWidgetMatches(codeWidget, fairyRingCode)) return codeWidget;
		}
		return null;
	}

	/*
	 * Adjusts the color of the fairy ring to green and adds (Clue) to it
	 */
	private void adjustFairyRingWidget()
	{
		Widget foundCodeWidget = findCodeWidget();
		if(foundCodeWidget == null) return;

		foundCodeWidget.setTextColor(0x00FF00);

		if(!foundCodeWidget.getText().contains("(Clue)"))
		{
			foundCodeWidget.setText("(Clue) " + foundCodeWidget.getText());
		}
	}

	private void populateValidFairyRings()
	{
		for (FairyRing fairyRing : FairyRing.values())
		{
			validFairyRings.add(fairyRing.name());
		}
		validFairyRings.add("HIDEOUT");
	}

	private void populateAllItems()
	{
		allItems = List.of();

		clientThread.invoke(() ->
		{
			// Item definitions aren't available until the game cache has loaded
			if (client.getGameState().ordinal() < GameState.LOGIN_SCREEN.ordinal())
			{
				return false;
			}

			List<ItemDetails> items = new ArrayList<>();
			int maxId = client.getItemCount();
			for (int id = 0; id < maxId; id++)
			{
				ItemComposition comp = itemManager.getItemComposition(id);
				String name = comp.getName();
				// Unnamed items report the literal name "null"
				if (name != null && !name.equalsIgnoreCase("null") && comp.getNote() == -1 && comp.getPlaceholderTemplateId() == -1)
				{
					items.add(new ItemDetails(id, name, itemManager::getImage));
				}
			}

			items.sort(Comparator.comparing(ItemDetails::getName));
			allItems = Collections.unmodifiableList(items);
			return true;
		});
	}
}
