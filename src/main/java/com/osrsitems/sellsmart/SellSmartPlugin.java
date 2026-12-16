package com.osrsitems.sellsmart;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.inject.Provides;
import java.io.IOException;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.LinkBrowser;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Slf4j
@PluginDescriptor(
	name = "Sell Smart",
	description = "Shows when your potions, item sets and ornamented items sell for more decanted, packed, unpacked or taken apart, after GE tax",
	tags = {"ge", "grand exchange", "sell", "decant", "potion", "set", "tax", "price", "ornament"}
)
public class SellSmartPlugin extends Plugin
{
	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
	static final String ITEM_PAGE = "https://osrsitems.com/item?id=";

	private static final int REFRESH_TICKS = 100;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ItemManager itemManager;

	@Inject
	private TooltipManager tooltipManager;

	@Inject
	private RuneLiteConfig runeLiteConfig;

	@Inject
	private SellSmartConfig config;

	@Inject
	private OkHttpClient okHttpClient;

	@Inject
	private Gson gson;

	private final DiscordNotifier discord = new DiscordNotifier();

	private boolean postAfterScan;

	private SellSmartPanel panel;
	private NavigationButton navButton;

	private Map<Integer, Long> bank = Collections.emptyMap();
	private Map<Integer, Long> inventory = Collections.emptyMap();
	private boolean bankSeen;
	private boolean dirty;
	private int ticks;

	private List<PotionFamily> potions;
	private List<SetRecipe> sets;
	private boolean potionsFailed;
	private boolean setsFailed;

	private Map<Integer, Advice> byItem = Collections.emptyMap();

	@Override
	protected void startUp()
	{
		panel = new SellSmartPanel(
			(id, label) -> itemManager.getImage(id).addTo(label),
			id -> LinkBrowser.browse(ITEM_PAGE + id));
		navButton = NavigationButton.builder()
			.tooltip("Sell Smart")
			.icon(buildIcon())
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		dirty = true;
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		panel = null;
		navButton = null;
		bank = Collections.emptyMap();
		inventory = Collections.emptyMap();
		bankSeen = false;
		byItem = Collections.emptyMap();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			if (event.getGameState() == GameState.LOGIN_SCREEN)
			{
				bank = Collections.emptyMap();
				inventory = Collections.emptyMap();
				bankSeen = false;
				byItem = Collections.emptyMap();
				discord.reset();
				postAfterScan = false;
				SellSmartPanel p = panel;
				if (p != null)
				{
					SwingUtilities.invokeLater(p::showLoggedOut);
				}
			}
			dirty = true;
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.BANK)
		{
			bank = count(event.getItemContainer());
			bankSeen = true;
			dirty = true;
			postAfterScan = true;
		}
		else if (event.getContainerId() == InventoryID.INV)
		{
			inventory = count(event.getItemContainer());
			dirty = true;
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (SellSmartConfig.GROUP.equals(event.getGroup()))
		{
			dirty = true;
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (dirty || ++ticks >= REFRESH_TICKS)
		{
			dirty = false;
			ticks = 0;
			recompute();
		}
	}

	private Map<Integer, Long> count(ItemContainer container)
	{
		Map<Integer, Long> counts = new HashMap<>();
		if (container == null)
		{
			return counts;
		}
		for (Item item : container.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				counts.merge(itemManager.canonicalize(item.getId()), (long) item.getQuantity(), Long::sum);
			}
		}
		return counts;
	}

	private void recompute()
	{
		if (panel == null || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		loadCatalogues();
		Map<Integer, Long> held = new HashMap<>(bank);
		inventory.forEach((id, n) -> held.merge(id, n, Long::sum));

		Advisor advisor = new Advisor(new ClientPriceBook(), config.minimumGain());
		boolean charged = config.showCharged();
		List<Advice> advice = advisor.advise(held,
			config.showPotions() ? potions : null,
			config.showSets() ? sets : null,
			config.showTakeApart() ? TakeApart::parts : null,
			id ->
			{
				TakeApart.Kind kind = TakeApart.kindOf(id);
				return kind == TakeApart.Kind.UNCHARGE && !charged ? null : kind;
			});

		Map<Integer, Advice> index = new HashMap<>();
		for (Advice a : advice)
		{
			for (int id : a.heldIds)
			{
				index.putIfAbsent(id, a);
			}
		}
		byItem = index;
		if (postAfterScan)
		{
			postAfterScan = false;
			postNewIdeas(advice);
		}
		boolean seen = bankSeen;
		SellSmartPanel p = panel;
		SwingUtilities.invokeLater(() -> p.show(advice, seen));
	}

	private void loadCatalogues()
	{
		if (potions == null && !potionsFailed)
		{
			try
			{
				potions = PotionFamily.load(this::readEnum, id -> itemManager.getItemComposition(id).getMembersName());
			}
			catch (IllegalStateException ex)
			{
				potionsFailed = true;
				log.debug("Potion list could not be read", ex);
			}
		}
		if (sets == null && !setsFailed)
		{
			try
			{
				sets = CatalogueLoader.load(this::readEnum, id ->
				{
					ItemComposition item = client.getItemDefinition(id);
					if (item == null)
					{
						throw new IllegalStateException("Missing set item " + id);
					}
					return new CatalogueLoader.ItemDetails(id, item.getLinkedNoteId(), item.getMembersName(),
						item.isStackable(), item.isMembers());
				});
			}
			catch (IllegalStateException ex)
			{
				setsFailed = true;
				log.debug("Item set list could not be read", ex);
			}
		}
	}

	private Map<Integer, Integer> readEnum(int id)
	{
		EnumComposition definition = client.getEnum(id);
		if (definition == null || definition.getKeys() == null || definition.getIntVals() == null
			|| definition.getKeys().length != definition.getIntVals().length)
		{
			return null;
		}
		Map<Integer, Integer> result = new HashMap<>();
		int[] keys = definition.getKeys();
		int[] values = definition.getIntVals();
		for (int i = 0; i < keys.length; i++)
		{
			result.put(keys[i], values[i]);
		}
		return result;
	}

	private void postNewIdeas(List<Advice> advice)
	{
		String url = config.webhookUrl();
		if (url == null || url.trim().isEmpty() || !DiscordNotifier.isValidUrl(url))
		{
			return;
		}
		List<String> lines = discord.newLines(advice, config.minimumGain());
		if (lines.isEmpty())
		{
			return;
		}
		JsonObject body = new JsonObject();
		body.addProperty("content", String.join("\n", lines));
		JsonObject mentions = new JsonObject();
		mentions.add("parse", new JsonArray());
		body.add("allowed_mentions", mentions);
		Request request = new Request.Builder()
			.url(url.trim())
			.post(RequestBody.create(JSON, gson.toJson(body)))
			.build();
		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("Discord webhook post failed", e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				response.close();
			}
		});
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		if (!config.showTooltips() || byItem.isEmpty() || client.isMenuOpen())
		{
			return;
		}
		MenuEntry[] entries = client.getMenu().getMenuEntries();
		if (entries.length == 0)
		{
			return;
		}
		MenuEntry entry = entries[entries.length - 1];
		MenuAction type = entry.getType();
		if (type != MenuAction.CC_OP && type != MenuAction.CC_OP_LOW_PRIORITY && type != MenuAction.WIDGET_TARGET)
		{
			return;
		}
		int component = entry.getParam1();
		if (component != InterfaceID.Inventory.ITEMS && component != InterfaceID.Bankmain.ITEMS
			&& component != InterfaceID.Bankside.ITEMS)
		{
			return;
		}
		Widget w = entry.getWidget();
		if (w == null || w.getItemId() <= 0)
		{
			return;
		}
		Advice a = byItem.get(itemManager.canonicalize(w.getItemId()));
		if (a == null)
		{
			return;
		}
		String text = a.isGain()
			? "Sell Smart: " + a.action + " " + ColorUtil.wrapWithColorTag(a.headline(), SellSmartPanel.GAIN)
			: "Sell Smart: " + a.headline();
		tooltipManager.add(new Tooltip(ColorUtil.prependColorTag(text, new Color(238, 238, 238))));
	}

	private class ClientPriceBook implements PriceBook
	{
		private final boolean wikiFirst = runeLiteConfig.useWikiItemPrices();

		@Override
		public long price(int itemId)
		{
			return itemManager.getItemPrice(itemId);
		}

		@Override
		public long checkPrice(int itemId)
		{
			return itemManager.getItemPriceWithSource(itemId, !wikiFirst);
		}

		@Override
		public int buyLimit(int itemId)
		{
			ItemStats stats = itemManager.getItemStats(itemId);
			return stats == null ? 0 : stats.getGeLimit();
		}

		@Override
		public String name(int itemId)
		{
			return itemManager.getItemComposition(itemId).getMembersName();
		}

		@Override
		public boolean tradeable(int itemId)
		{
			return itemManager.getItemComposition(itemId).isTradeable();
		}
	}

	private static BufferedImage buildIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setColor(new Color(0xB3, 0x81, 0x0F));
		g.fillOval(0, 0, 16, 16);
		g.setColor(Color.WHITE);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
		g.drawString("+", 4, 12);
		g.dispose();
		return img;
	}

	@Provides
	SellSmartConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SellSmartConfig.class);
	}
}
