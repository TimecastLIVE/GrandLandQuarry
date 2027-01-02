package com.grandland.quarry;

import com.gamingmesh.jobs.api.JobsPaymentEvent;
import com.gamingmesh.jobs.container.CurrencyType;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.loot.Lootable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GrandLandQuarryPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private static final DecimalFormat MONEY_FMT = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final long EXIT_INVULNERABLE_MS = 3_000L;
    private final Map<UUID, Long> exitProtectionUntil = new ConcurrentHashMap<>();

    private static final Set<String> BLOCKED_COMMANDS = Set.of(
        "flea", "fleamarket", "fm", "fmarket", "ah", "auction",
        "orders", "order", "buyorders", "buyorder",
        "trade", "ptrade", "safetrade", "deal", "accepttrade",
        "company", "corp", "co", "companies",
        "extract", "extraction", "ex", "raid", "raids", "miningworld",
        "party", "p", "tpyes", "tpaccept",
        "xpbottle", "bottlexp", "xpb",
        "bank", "gbank", "vaultbank",
        "pshop", "playershop", "shop", "vendor", "sell", "sellall", "sellhand", "sellgui",
        "ec", "enderchest", "ender", "pv", "backpack", "mail", "kit", "kits",
        "give", "trash", "disposal", "craft", "workbench", "wb", "anvil",
        "grindstone", "smithingtable", "stonecutter", "loom", "cartographytable"
    );
    private static final Set<String> BLOCKED_CMI_SUBCOMMANDS = Set.of(
        "ec", "ender", "enderchest", "kit", "kits", "mail", "trash",
        "workbench", "wb", "craft", "anvil", "trade", "tpyes", "tpaccept"
    );
    private static final Set<InventoryType> BLOCKED_CONTAINERS = EnumSet.of(
        InventoryType.CHEST,
        InventoryType.BARREL,
        InventoryType.ENDER_CHEST,
        InventoryType.SHULKER_BOX,
        InventoryType.HOPPER,
        InventoryType.DISPENSER,
        InventoryType.DROPPER,
        InventoryType.FURNACE,
        InventoryType.BLAST_FURNACE,
        InventoryType.SMOKER
    );

    private NamespacedKey kitKey;
    private NamespacedKey droppedKey;

    private String quarryWorldName = "resource_world";
    private String netherWorldName = "resource_world_nether";
    private String activeSite = "OVERWORLD";
    private String exitWorldName = "world";
    private boolean dailyShiftEnabled = true;
    private boolean endShiftOnDeath = true;
    private String toolTier = "IRON";
    private int toolEfficiencyLevel = 0;
    private int pickaxeCount = 5;
    private int shovelCount = 2;
    private int axeCount = 2;
    private int hoeCount = 1;
    private int swordCount = 1;
    private int shearsCount = 1;
    private int beefAmount = 16;
    private int torchAmount = 256;
    private int scaffoldingAmount = 64;
    private double workerPayMultiplier = 1.0;
    private double stateFleaBuyRatio = 0.60;
    private double stateFleaFallbackSellMult = 2.40;
    private boolean disableJobsCashKeepXp = true;
    private boolean blockContainers = true;
    private Material priorityMaterial = null;
    private double priorityBonusMultiplier = 1.20;
    private int oversupplyWarningThreshold = 1500;
    private long cachedBriefingAtMs = 0L;
    private List<String> cachedBriefingLines = Collections.emptyList();

    private File dataFile;
    private File eventsFile;
    private YamlConfiguration dataCfg;
    private File snapshotsDir;

    // Reflection hooks for GrandLandFleaMarket
    private Plugin fleaPlugin;
    private Method fleaDeliverOrder;
    private Method fleaAddStateListing;
    private Method fleaGetBuyUnit;
    private Method fleaGetSellUnit;

    // Reflection hooks for EconomyShopGUI fallback
    private Method esguiGetSellPrice;
    private Method sellPriceGetPrices;

    // Per-player batched actionbar counters (cleared every 2.5s)
    private static final class BatchNotice {
        double earned;
        int shippedFlea;
        int shippedOrders;
        long lastActivityMs;
    }
    private final Map<UUID, BatchNotice> batches = new ConcurrentHashMap<>();
    private final Map<UUID, BossBar> shiftBars = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastToolWarnMs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastContainerWarnMs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastFundWarnMs = new ConcurrentHashMap<>();
    private final Set<UUID> activeWorkers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> diedInQuarry = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.kitKey = new NamespacedKey(this, "gl_quarry_kit");
        this.droppedKey = new NamespacedKey(this, "gl_quarry_dropped");
        this.snapshotsDir = new File(getDataFolder(), "snapshots");
        if (!snapshotsDir.exists()) snapshotsDir.mkdirs();
        this.dataFile = new File(getDataFolder(), "data.yml");
        this.eventsFile = new File(getDataFolder(), "events.jsonl");

        loadSettings();
        loadData();
        hookFleaAndShop();

        if (getCommand("quarry") != null) {
            getCommand("quarry").setExecutor(this);
            getCommand("quarry").setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);

        // Actionbar payout batcher (every 2 seconds)
        Bukkit.getScheduler().runTaskTimer(this, this::flushBatches, 40L, 40L);

        // Re-handle any players already inside resource_world on live reload
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isQuarryWorld(p.getWorld())) {
                activeWorkers.add(p.getUniqueId());
            } else if (hasSnapshot(p.getUniqueId())) {
                restoreSnapshot(p);
            }
        }
        getLogger().info("GrandLandQuarry v" + getDescription().getVersion() + " enabled (world=" + quarryWorldName + ").");
    }

    @Override
    public void onDisable() {
        // Safely restore any online worker's real inventory on shutdown
        for (BossBar bar : shiftBars.values()) {
            bar.removeAll();
        }
        shiftBars.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (hasSnapshot(p.getUniqueId())) {
                saveRemainingShiftTools(p);
                restoreSnapshot(p);
            }
        }
        saveData();
    }

    private void loadSettings() {
        reloadConfig();
        quarryWorldName = getConfig().getString("world", "resource_world");
        netherWorldName = getConfig().getString("nether-world", "resource_world_nether");
        activeSite = getConfig().getString("active-site", "OVERWORLD").trim().toUpperCase(Locale.ROOT);
        exitWorldName = getConfig().getString("exit-world", "world");
        dailyShiftEnabled = getConfig().getBoolean("daily-shift-enabled", true);
        endShiftOnDeath = getConfig().getBoolean("end-shift-on-death", true);
        toolTier = getConfig().getString("tool-tier", "IRON").trim().toUpperCase(Locale.ROOT);
        if (!toolTier.equals("DIAMOND") && !toolTier.equals("IRON")) {
            toolTier = "IRON";
        }
        toolEfficiencyLevel = Math.max(0, Math.min(5, getConfig().getInt("tool-efficiency-level", 0)));
        pickaxeCount = Math.max(0, Math.min(12, getConfig().getInt("pickaxe-count", 5)));
        shovelCount = Math.max(0, Math.min(6, getConfig().getInt("shovel-count", 2)));
        axeCount = Math.max(0, Math.min(6, getConfig().getInt("axe-count", 2)));
        hoeCount = Math.max(0, Math.min(4, getConfig().getInt("hoe-count", 1)));
        swordCount = Math.max(0, Math.min(4, getConfig().getInt("sword-count", 1)));
        shearsCount = Math.max(0, Math.min(4, getConfig().getInt("shears-count", 1)));
        beefAmount = Math.max(0, Math.min(64, getConfig().getInt("beef-amount", 16)));
        torchAmount = Math.max(0, Math.min(512, getConfig().getInt("torch-amount", 256)));
        scaffoldingAmount = Math.max(0, Math.min(64, getConfig().getInt("scaffolding-amount", 64)));
        workerPayMultiplier = Math.max(0.0, getConfig().getDouble("worker-pay-multiplier", 1.0));
        stateFleaBuyRatio = Math.max(0.1, Math.min(1.0, getConfig().getDouble("state-flea-buy-ratio", 0.60)));
        stateFleaFallbackSellMult = Math.max(1.0, getConfig().getDouble("state-flea-fallback-sell-mult", 2.40));
        disableJobsCashKeepXp = getConfig().getBoolean("disable-jobs-cash-keep-xp", true);
        blockContainers = getConfig().getBoolean("block-containers", true);
        String pMatRaw = getConfig().getString("priority-material", "NONE").trim().toUpperCase(Locale.ROOT);
        priorityMaterial = (pMatRaw.isEmpty() || pMatRaw.equals("NONE") || pMatRaw.equals("OFF")) ? null : Material.matchMaterial(pMatRaw);
        priorityBonusMultiplier = Math.max(1.0, Math.min(1.5, getConfig().getDouble("priority-bonus-multiplier", 1.20)));
        oversupplyWarningThreshold = Math.max(100, getConfig().getInt("oversupply-warning-threshold", 1500));
        cachedBriefingAtMs = 0L;
    }

    private void loadData() {
        dataCfg = dataFile.exists() ? YamlConfiguration.loadConfiguration(dataFile) : new YamlConfiguration();
    }

    private void saveData() {
        if (dataCfg == null) return;
        try {
            dataCfg.save(dataFile);
        } catch (IOException e) {
            getLogger().warning("Failed saving data.yml: " + e.getMessage());
        }
    }

    private void hookFleaAndShop() {
        Plugin fm = Bukkit.getPluginManager().getPlugin("GrandLandFleaMarket");
        if (fm != null && fm.isEnabled()) {
            try {
                this.fleaPlugin = fm;
                this.fleaDeliverOrder = fm.getClass().getMethod("deliverQuarryItemToBestOrder", Player.class, ItemStack.class);
                this.fleaAddStateListing = fm.getClass().getMethod("addStateListing", ItemStack.class, double.class);
                this.fleaGetBuyUnit = fm.getClass().getMethod("getShopBuyUnitPublic", OfflinePlayer.class, ItemStack.class);
                this.fleaGetSellUnit = fm.getClass().getMethod("getShopSellUnitPublic", OfflinePlayer.class, ItemStack.class);
                getLogger().info("Hooked GrandLandFleaMarket API (orders + State listings + vendor pricing).");
            } catch (Throwable t) {
                getLogger().warning("GrandLandFleaMarket quarry hooks unavailable (update FleaMarket to v1.9.19+): " + t.getMessage());
                this.fleaPlugin = null;
            }
        }
        try {
            Class<?> hookClass = Class.forName("me.gypopo.economyshopgui.api.EconomyShopGUIHook");
            Class<?> sellPriceClass = Class.forName("me.gypopo.economyshopgui.api.objects.SellPrice");
            this.esguiGetSellPrice = hookClass.getMethod("getSellPrice", OfflinePlayer.class, ItemStack.class);
            this.sellPriceGetPrices = sellPriceClass.getMethod("getPrices");
        } catch (Throwable ignored) {
        }
    }

    private Economy getEconomy() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        return rsp != null ? rsp.getProvider() : null;
    }

    private boolean isQuarryWorld(World w) {
        return w != null && (w.getName().equalsIgnoreCase(quarryWorldName)
            || w.getName().equalsIgnoreCase(netherWorldName));
    }

    private String todayStr() {
        return LocalDate.now().toString();
    }

    private String shiftPath(UUID uuid) {
        return "shifts." + uuid.toString();
    }

    private File snapshotFile(UUID uuid) {
        return new File(snapshotsDir, uuid.toString() + ".yml");
    }

    private boolean hasSnapshot(UUID uuid) {
        return snapshotFile(uuid).exists();
    }

    private boolean saveSnapshot(Player p) {
        File f = snapshotFile(p.getUniqueId());
        if (f.exists()) return true; // Never overwrite an existing saved snapshot!
        YamlConfiguration yml = new YamlConfiguration();
        PlayerInventory inv = p.getInventory();
        yml.set("storage", Arrays.asList(inv.getStorageContents()));
        yml.set("armor", Arrays.asList(inv.getArmorContents()));
        yml.set("offhand", inv.getItemInOffHand());
        yml.set("name", p.getName());
        yml.set("saved-at", System.currentTimeMillis());
        try {
            yml.save(f);
            return true;
        } catch (IOException e) {
            getLogger().severe("Failed saving snapshot for " + p.getName() + ": " + e.getMessage());
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private void restoreSnapshot(Player p) {
        File f = snapshotFile(p.getUniqueId());
        if (!f.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(f);
        PlayerInventory inv = p.getInventory();
        inv.clear();
        List<?> storageRaw = yml.getList("storage");
        if (storageRaw != null) {
            ItemStack[] storage = new ItemStack[inv.getStorageContents().length];
            for (int i = 0; i < Math.min(storage.length, storageRaw.size()); i++) {
                Object o = storageRaw.get(i);
                if (o instanceof ItemStack is) storage[i] = is;
            }
            inv.setStorageContents(storage);
        }
        List<?> armorRaw = yml.getList("armor");
        if (armorRaw != null) {
            ItemStack[] armor = new ItemStack[4];
            for (int i = 0; i < Math.min(4, armorRaw.size()); i++) {
                Object o = armorRaw.get(i);
                if (o instanceof ItemStack is) armor[i] = is;
            }
            inv.setArmorContents(armor);
        }
        Object off = yml.get("offhand");
        inv.setItemInOffHand(off instanceof ItemStack is ? is : null);
        p.updateInventory();
        f.delete();
        activeWorkers.remove(p.getUniqueId());
    }

    private ItemStack makeKitItem(Material mat, String displayName, boolean enchantEff) {
        ItemStack is = new ItemStack(mat, 1);
        ItemMeta meta = is.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(displayName));
            meta.setLore(Collections.singletonList(color("&8State-Issued Quarry Kit · Removed on exit")));
            if (enchantEff && toolEfficiencyLevel > 0) {
                Enchantment eff = Enchantment.getByName("EFFICIENCY");
                if (eff == null) eff = Enchantment.getByName("DIG_SPEED");
                if (eff != null) {
                    meta.addEnchant(eff, toolEfficiencyLevel, true);
                }
            }
            meta.getPersistentDataContainer().set(kitKey, PersistentDataType.BYTE, (byte) 1);
            is.setItemMeta(meta);
        }
        return is;
    }

    private ItemStack makeKitSupply(Material mat, int amount, String displayName) {
        ItemStack is = new ItemStack(mat, amount);
        ItemMeta meta = is.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(displayName));
            meta.getPersistentDataContainer().set(kitKey, PersistentDataType.BYTE, (byte) 1);
            is.setItemMeta(meta);
        }
        return is;
    }

    private boolean isKitItem(ItemStack is) {
        if (is == null || is.getType() == Material.AIR || !is.hasItemMeta()) return false;
        ItemMeta meta = is.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(kitKey, PersistentDataType.BYTE);
    }

    private boolean isDroppedItem(ItemStack is) {
        if (is == null || is.getType() == Material.AIR || !is.hasItemMeta()) return false;
        ItemMeta meta = is.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(droppedKey, PersistentDataType.BYTE);
    }

    private void addKitSupplyStacks(List<ItemStack> list, Material mat, int totalAmount, String displayName) {
        int remaining = Math.max(0, totalAmount);
        int maxStack = Math.max(1, mat.getMaxStackSize());
        while (remaining > 0) {
            int chunk = Math.min(maxStack, remaining);
            list.add(makeKitSupply(mat, chunk, displayName));
            remaining -= chunk;
        }
    }

    private Material tieredTool(String kind) {
        boolean diamond = "DIAMOND".equalsIgnoreCase(toolTier);
        return switch (kind) {
            case "PICKAXE" -> diamond ? Material.DIAMOND_PICKAXE : Material.IRON_PICKAXE;
            case "SHOVEL" -> diamond ? Material.DIAMOND_SHOVEL : Material.IRON_SHOVEL;
            case "AXE" -> diamond ? Material.DIAMOND_AXE : Material.IRON_AXE;
            case "HOE" -> diamond ? Material.DIAMOND_HOE : Material.IRON_HOE;
            case "SWORD" -> diamond ? Material.DIAMOND_SWORD : Material.IRON_SWORD;
            default -> Material.SHEARS;
        };
    }

    private List<ItemStack> buildFreshKit() {
        List<ItemStack> list = new ArrayList<>();
        Material pickMat = tieredTool("PICKAXE");
        Material shovelMat = tieredTool("SHOVEL");
        Material axeMat = tieredTool("AXE");
        Material hoeMat = tieredTool("HOE");
        Material swordMat = tieredTool("SWORD");

        // Hotbar (first 9 slots): 1 of each tool + rations + 1 stack torches + scaffolding
        if (pickaxeCount > 0) list.add(makeKitItem(pickMat, "&bState-Issued Quarry Pickaxe", true));
        if (shovelCount > 0) list.add(makeKitItem(shovelMat, "&bState-Issued Quarry Shovel", true));
        if (axeCount > 0) list.add(makeKitItem(axeMat, "&bState-Issued Quarry Axe", true));
        if (hoeCount > 0) list.add(makeKitItem(hoeMat, "&bState-Issued Quarry Hoe", true));
        if (swordCount > 0) list.add(makeKitItem(swordMat, "&bState-Issued Quarry Sword", false));
        if (shearsCount > 0) list.add(makeKitItem(Material.SHEARS, "&bState-Issued Quarry Shears", false));
        if (beefAmount > 0) addKitSupplyStacks(list, Material.COOKED_BEEF, beefAmount, "&6Quarry Rations");
        int hotbarTorches = Math.min(64, torchAmount);
        if (hotbarTorches > 0) list.add(makeKitSupply(Material.TORCH, hotbarTorches, "&eQuarry Torches"));
        if (scaffoldingAmount > 0) addKitSupplyStacks(list, Material.SCAFFOLDING, scaffoldingAmount, "&eState-Issued Scaffolding");

        // Main inventory spares (slots 9-35): auto-swapped into hotbar by GrandLandRefill
        for (int i = 1; i < pickaxeCount; i++) list.add(makeKitItem(pickMat, "&bState-Issued Quarry Pickaxe", true));
        for (int i = 1; i < shovelCount; i++) list.add(makeKitItem(shovelMat, "&bState-Issued Quarry Shovel", true));
        for (int i = 1; i < axeCount; i++) list.add(makeKitItem(axeMat, "&bState-Issued Quarry Axe", true));
        for (int i = 1; i < hoeCount; i++) list.add(makeKitItem(hoeMat, "&bState-Issued Quarry Hoe", true));
        for (int i = 1; i < swordCount; i++) list.add(makeKitItem(swordMat, "&bState-Issued Quarry Sword", false));
        for (int i = 1; i < shearsCount; i++) list.add(makeKitItem(Material.SHEARS, "&bState-Issued Quarry Shears", false));
        int extraTorches = Math.max(0, torchAmount - hotbarTorches);
        if (extraTorches > 0) addKitSupplyStacks(list, Material.TORCH, extraTorches, "&eQuarry Torches");
        return list;
    }

    private int countRemainingTools(Inventory inv) {
        int count = 0;
        for (ItemStack is : inv.getStorageContents()) {
            if (isKitItem(is) && isToolMaterial(is.getType())) count++;
        }
        return count;
    }

    private boolean isToolMaterial(Material m) {
        return m == Material.IRON_PICKAXE
            || m == Material.IRON_SHOVEL
            || m == Material.IRON_AXE
            || m == Material.IRON_HOE
            || m == Material.IRON_SWORD
            || m == Material.DIAMOND_PICKAXE
            || m == Material.DIAMOND_SHOVEL
            || m == Material.DIAMOND_AXE
            || m == Material.DIAMOND_HOE
            || m == Material.DIAMOND_SWORD
            || m == Material.SHEARS;
    }

    private boolean isSupplyMaterial(Material m) {
        return m == Material.COOKED_BEEF
            || m == Material.TORCH
            || m == Material.SCAFFOLDING;
    }

    private void saveRemainingShiftTools(Player p) {
        String base = shiftPath(p.getUniqueId());
        List<ItemStack> tools = new ArrayList<>();
        List<ItemStack> supplies = new ArrayList<>();
        for (ItemStack is : p.getInventory().getStorageContents()) {
            if (!isKitItem(is)) continue;
            if (isToolMaterial(is.getType())) {
                tools.add(is.clone());
            } else if (isSupplyMaterial(is.getType())) {
                supplies.add(is.clone());
            }
        }
        dataCfg.set(base + ".date", todayStr());
        dataCfg.set(base + ".tools", tools);
        dataCfg.set(base + ".supplies", supplies);
        dataCfg.set(base + ".supplies-issued", true);
        dataCfg.set(base + ".completed", tools.isEmpty());
        saveData();
    }

    private void enterQuarryShift(Player p) {
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        UUID uid = p.getUniqueId();
        String base = shiftPath(uid);
        String today = todayStr();
        String savedDate = dataCfg.getString(base + ".date", "");
        boolean completedToday = dailyShiftEnabled && today.equals(savedDate) && dataCfg.getBoolean(base + ".completed", false);

        boolean isCreativeAdmin = p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE;
        if (completedToday && !isCreativeAdmin) {
            p.sendMessage(color("&8[&aQuarry&8] &eYou've already finished today's Quarry shift! &7Come back tomorrow for a fresh set of State-Issued tools."));
            sendToExit(p);
            return;
        }

        if (!saveSnapshot(p)) {
            p.sendMessage(color("&8[&aQuarry&8] &cCould not safely save your inventory — teleport cancelled."));
            sendToExit(p);
            return;
        }

        // Issue fresh kit on a new day, or resume remaining tools & remaining supplies if player left early today
        List<ItemStack> kit;
        if (today.equals(savedDate) && dataCfg.isList(base + ".tools")) {
            kit = new ArrayList<>();
            for (Object o : dataCfg.getList(base + ".tools", Collections.emptyList())) {
                if (o instanceof ItemStack is && is.getType() != Material.AIR) kit.add(is.clone());
            }
            if (kit.isEmpty() && !dataCfg.getBoolean(base + ".completed", false) && !dataCfg.getBoolean(base + ".supplies-issued", false)) {
                kit = buildFreshKit();
                dataCfg.set(base + ".supplies-issued", true);
                saveData();
            } else if (dataCfg.getBoolean(base + ".supplies-issued", false)) {
                for (Object o : dataCfg.getList(base + ".supplies", Collections.emptyList())) {
                    if (o instanceof ItemStack is && is.getType() != Material.AIR) kit.add(is.clone());
                }
            } else {
                if (beefAmount > 0) addKitSupplyStacks(kit, Material.COOKED_BEEF, beefAmount, "&6Quarry Rations");
                if (torchAmount > 0) addKitSupplyStacks(kit, Material.TORCH, torchAmount, "&eQuarry Torches");
                if (scaffoldingAmount > 0) addKitSupplyStacks(kit, Material.SCAFFOLDING, scaffoldingAmount, "&eState-Issued Scaffolding");
                dataCfg.set(base + ".supplies-issued", true);
                saveData();
            }
            p.sendMessage(color("&8[&aQuarry&8] &aResumed today's Quarry shift! &7Your real gear is safely stored & restored on exit."));
        } else {
            kit = buildFreshKit();
            dataCfg.set(base + ".date", today);
            dataCfg.set(base + ".completed", false);
            dataCfg.set(base + ".supplies-issued", true);
            dataCfg.set(base + ".earned-today", 0.0);
            dataCfg.set(base + ".shipped-today", 0);
            saveData();
            p.sendMessage(color("&8[&aQuarry&8] &a&lClocked In! &7Your real gear is safely stored & restored when you leave."));
            p.sendMessage(color("&8[&aQuarry&8] &7Use your &bState-Issued Tools &7— every pickup auto-ships to &e/orders &7or &e/flea (State) &7and pays you &aimmediately&7!"));
        }

        PlayerInventory inv = p.getInventory();
        inv.clear();
        inv.setArmorContents(new ItemStack[4]);
        inv.setItemInOffHand(null);
        for (int i = 0; i < kit.size() && i < 36; i++) {
            inv.setItem(i, kit.get(i));
        }
        p.updateInventory();
        activeWorkers.add(uid);
        if (p.getWorld().getName().equalsIgnoreCase(netherWorldName)) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false, true));
            p.sendMessage(color("&8[&cNether Quarry&8] &6Fire Resistance &7active while working the State Nether Expedition."));
        }
        p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 0.8f, 1.1f);
        sendQuarryBriefing(p);
    }

    private void exitQuarryShift(Player p) {
        UUID uid = p.getUniqueId();
        boolean endedByDeath = diedInQuarry.remove(uid) && endShiftOnDeath;
        if (!hasSnapshot(uid)) {
            activeWorkers.remove(uid);
            return;
        }
        if (!endedByDeath) {
            saveRemainingShiftTools(p);
        }
        restoreSnapshot(p);
        grantExitProtection(p);
        p.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        if (endedByDeath) {
            p.sendMessage(color("&8[&cState Quarry&8] &cYou died on the job — today's State Quarry shift has ended! &7Your personal gear has been safely restored."));
            p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.45f, 0.9f);
        } else {
            p.sendMessage(color("&8[&aQuarry&8] &aClocked out! &7Your original inventory and gear have been restored."));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.0f);
        }
    }

    private void grantExitProtection(Player p) {
        p.setFireTicks(0);
        p.setFallDistance(0f);
        p.setNoDamageTicks(Math.max(p.getNoDamageTicks(), 60));
        exitProtectionUntil.put(p.getUniqueId(), System.currentTimeMillis() + EXIT_INVULNERABLE_MS);
    }

    private Location ensureSafeNetherSpawn(World nw) {
        Location spawn = nw.getSpawnLocation();
        int sx = spawn.getBlockX();
        int sy = Math.max(10, Math.min(120, spawn.getBlockY()));
        int sz = spawn.getBlockZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                org.bukkit.block.Block floor = nw.getBlockAt(sx + dx, sy - 1, sz + dz);
                if (!floor.getType().isSolid()) floor.setType(Material.COBBLESTONE, false);
                for (int dy = 0; dy <= 2; dy++) {
                    org.bukkit.block.Block air = nw.getBlockAt(sx + dx, sy + dy, sz + dz);
                    if (!air.getType().isAir()) air.setType(Material.AIR, false);
                }
            }
        }
        return new Location(nw, sx + 0.5, sy, sz + 0.5, spawn.getYaw(), spawn.getPitch());
    }

    private void sendToExit(Player p) {
        World exit = Bukkit.getWorld(exitWorldName);
        if (exit == null && !Bukkit.getWorlds().isEmpty()) exit = Bukkit.getWorlds().get(0);
        if (exit != null) {
            Location spawn = exit.getSpawnLocation();
            grantExitProtection(p);
            Bukkit.getScheduler().runTask(this, () -> {
                p.teleport(spawn);
                grantExitProtection(p);
            });
        }
    }

    // -------------------- Events --------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player p = event.getPlayer();
        boolean nowIn = isQuarryWorld(p.getWorld());
        boolean wasIn = isQuarryWorld(event.getFrom());
        if (nowIn && !wasIn) {
            enterQuarryShift(p);
        } else if (!nowIn && wasIn) {
            removeShiftBar(p.getUniqueId());
            exitQuarryShift(p);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        UUID uid = p.getUniqueId();
        diedInQuarry.remove(uid);
        if (isQuarryWorld(p.getWorld())) {
            String base = shiftPath(uid);
            boolean completedToday = dailyShiftEnabled
                && todayStr().equals(dataCfg.getString(base + ".date", ""))
                && dataCfg.getBoolean(base + ".completed", false)
                && !(p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE);
            if (completedToday) {
                if (hasSnapshot(uid)) restoreSnapshot(p);
                sendToExit(p);
                return;
            }
            activeWorkers.add(uid);
            if (!hasSnapshot(uid)) {
                enterQuarryShift(p);
            }
        } else if (hasSnapshot(uid)) {
            restoreSnapshot(p);
            p.sendMessage(color("&8[&aQuarry&8] &aYour stored inventory was safely restored."));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExitGraceDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        Long until = exitProtectionUntil.get(p.getUniqueId());
        if (until == null) return;
        if (System.currentTimeMillis() < until) {
            event.setCancelled(true);
            p.setFireTicks(0);
            p.setFallDistance(0f);
        } else {
            exitProtectionUntil.remove(p.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        UUID uid = p.getUniqueId();
        batches.remove(uid);
        exitProtectionUntil.remove(uid);
        removeShiftBar(uid);
        boolean endedByDeath = diedInQuarry.remove(uid) && endShiftOnDeath;
        if (hasSnapshot(uid)) {
            if (!endedByDeath) {
                saveRemainingShiftTools(p);
            }
            restoreSnapshot(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player p = event.getEntity();
        if (!isQuarryWorld(p.getWorld())) return;
        event.getDrops().clear();
        event.setKeepInventory(true);
        event.setDroppedExp(0);
        event.setKeepLevel(true);
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;

        UUID uid = p.getUniqueId();
        diedInQuarry.add(uid);
        removeShiftBar(uid);
        if (endShiftOnDeath) {
            PlayerInventory inv = p.getInventory();
            inv.clear();
            inv.setArmorContents(new ItemStack[4]);
            inv.setItemInOffHand(null);
            String base = shiftPath(uid);
            dataCfg.set(base + ".date", todayStr());
            dataCfg.set(base + ".tools", Collections.emptyList());
            dataCfg.set(base + ".supplies", Collections.emptyList());
            dataCfg.set(base + ".supplies-issued", true);
            dataCfg.set(base + ".completed", true);
            saveData();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        UUID uid = p.getUniqueId();
        boolean hadQuarrySession = diedInQuarry.contains(uid) || hasSnapshot(uid);
        if (!hadQuarrySession) return;

        // Always respawn out of the Quarry into exitWorldName on death so dying is never a free Quarry teleport
        if (event.getRespawnLocation() == null || isQuarryWorld(event.getRespawnLocation().getWorld())) {
            World exit = Bukkit.getWorld(exitWorldName);
            if (exit == null && !Bukkit.getWorlds().isEmpty()) exit = Bukkit.getWorlds().get(0);
            if (exit != null && !isQuarryWorld(exit)) {
                event.setRespawnLocation(exit.getSpawnLocation());
            }
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!p.isOnline()) return;
            if (isQuarryWorld(p.getWorld())) {
                sendToExit(p);
            } else if (hasSnapshot(uid)) {
                exitQuarryShift(p);
            } else {
                diedInQuarry.remove(uid);
            }
        }, 2L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDrop(PlayerDropItemEvent event) {
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        ItemStack stack = event.getItemDrop().getItemStack();
        if (isKitItem(stack)) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&aQuarry&8] &cState-Issued tools can't be dropped! Leave via &e/spawn &cto restore your gear."));
            return;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(droppedKey, PersistentDataType.BYTE, (byte) 1);
            stack.setItemMeta(meta);
            event.getItemDrop().setItemStack(stack);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        String msg = event.getMessage();
        if (msg == null || !msg.startsWith("/")) return;
        String[] parts = msg.substring(1).trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return;
        String root = parts[0].toLowerCase(Locale.ROOT);
        int colon = root.indexOf(':');
        if (colon >= 0 && colon + 1 < root.length()) {
            root = root.substring(colon + 1);
        }
        boolean blocked = BLOCKED_COMMANDS.contains(root);
        if (!blocked && root.equals("cmi") && parts.length >= 2) {
            blocked = BLOCKED_CMI_SUBCOMMANDS.contains(parts[1].toLowerCase(Locale.ROOT));
        }
        if (blocked) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&aQuarry&8] &cMarket, storage & crafting commands are disabled during a Quarry shift &7(your real inventory is safely stored — leave via &e/quarry leave &7first!)."));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!blockContainers || !(event.getPlayer() instanceof Player p)) return;
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        if (BLOCKED_CONTAINERS.contains(event.getInventory().getType())) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&aQuarry&8] &cContainers are disabled inside the Resource World! &7Every block you pick up auto-ships to &e/orders &7or &e/flea&7."));
        }
    }

    @EventHandler
    public void onItemBreak(PlayerItemBreakEvent event) {
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        if (!isKitItem(event.getBrokenItem())) return;
        String toolName = event.getBrokenItem().getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        Bukkit.getScheduler().runTask(this, () -> {
            if (!p.isOnline()) return;
            int left = countRemainingTools(p.getInventory());
            saveRemainingShiftTools(p);
            if (left <= 0) {
                p.sendMessage(color("&8[&aQuarry&8] &6&lShift Complete! &aAll State-Issued tools used. Returning your gear tomorrow for another shift!"));
                sendToExit(p);
            } else {
                p.sendMessage(color("&8[&aQuarry&8] &eYour " + toolName + " broke! &7(" + left + " tool(s) left in today's shift.)"));
            }
        });
    }

    private boolean isProtectedLootBlock(Block b) {
        if (b == null) return false;
        Material t = b.getType();
        if (t == Material.ENDER_CHEST
            || t == Material.DECORATED_POT
            || t == Material.SUSPICIOUS_SAND
            || t == Material.SUSPICIOUS_GRAVEL
            || t == Material.CHISELED_BOOKSHELF
            || t == Material.JUKEBOX
            || t == Material.LECTERN
            || t.name().equals("VAULT")
            || t.name().equals("TRIAL_SPAWNER")) {
            return true;
        }
        BlockState state = b.getState();
        return state instanceof Container || state instanceof Lootable;
    }

    private void warnBlockedContainer(Player p) {
        long now = System.currentTimeMillis();
        if (now - lastContainerWarnMs.getOrDefault(p.getUniqueId(), 0L) >= 2500L) {
            lastContainerWarnMs.put(p.getUniqueId(), now);
            p.sendMessage(color("&8[&aQuarry&8] &cStructure chests & loot containers are locked inside the State Quarry!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraftItem(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
        p.sendMessage(color("&8[&aQuarry&8] &cCrafting is disabled during a State Quarry shift."));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        Material placed = event.getBlockPlaced().getType();
        if (placed != Material.TORCH && placed != Material.WALL_TORCH && placed != Material.SCAFFOLDING) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!blockContainers) return;
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        Entity e = event.getRightClicked();
        if (e instanceof InventoryHolder || e instanceof ItemFrame || e instanceof ArmorStand) {
            event.setCancelled(true);
            warnBlockedContainer(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (!blockContainers) return;
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        Entity e = event.getRightClicked();
        if (e instanceof ArmorStand || e instanceof InventoryHolder || e instanceof ItemFrame) {
            event.setCancelled(true);
            warnBlockedContainer(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        if (!blockContainers || !isQuarryWorld(event.getVehicle().getWorld())) return;
        if (!(event.getVehicle() instanceof InventoryHolder)) return;
        if (event.getAttacker() instanceof Player p && p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
        if (event.getAttacker() instanceof Player p) warnBlockedContainer(p);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVehicleDestroy(VehicleDestroyEvent event) {
        if (!blockContainers || !isQuarryWorld(event.getVehicle().getWorld())) return;
        if (!(event.getVehicle() instanceof InventoryHolder)) return;
        if (event.getAttacker() instanceof Player p && p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
        if (event.getAttacker() instanceof Player p) warnBlockedContainer(p);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakEvent event) {
        if (!blockContainers || !isQuarryWorld(event.getEntity().getWorld())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onProtectedEntityDamage(EntityDamageEvent event) {
        if (!blockContainers || !isQuarryWorld(event.getEntity().getWorld())) return;
        Entity e = event.getEntity();
        if (e instanceof ItemFrame || e instanceof ArmorStand || (e instanceof InventoryHolder && !(e instanceof Player))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (!blockContainers || !isQuarryWorld(event.getLocation().getWorld())) return;
        event.blockList().removeIf(this::isProtectedLootBlock);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (!blockContainers || !isQuarryWorld(event.getBlock().getWorld())) return;
        event.blockList().removeIf(this::isProtectedLootBlock);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        if (blockContainers && isProtectedLootBlock(event.getBlock())) {
            event.setCancelled(true);
            warnBlockedContainer(p);
            return;
        }
        if (event.getBlock().getType() == Material.SCAFFOLDING) {
            event.setDropItems(false);
            event.setExpToDrop(0);
            refundKitScaffolding(p, 1);
            return;
        }
        if (event.getBlock().getType() == Material.TORCH || event.getBlock().getType() == Material.WALL_TORCH) {
            event.setDropItems(false);
            event.setExpToDrop(0);
            refundKitTorch(p, 1);
            return;
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (!isKitItem(hand) || hand.getType() == Material.COOKED_BEEF || hand.getType() == Material.TORCH || hand.getType() == Material.SCAFFOLDING) {
            event.setCancelled(true);
            long now = System.currentTimeMillis();
            if (now - lastToolWarnMs.getOrDefault(p.getUniqueId(), 0L) >= 2500L) {
                lastToolWarnMs.put(p.getUniqueId(), now);
                p.sendMessage(color("&8[&aQuarry&8] &eUse a &aState-Issued tool &eto mine here! &7(No fist mining.)"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onJobsPayment(JobsPaymentEvent event) {
        if (!disableJobsCashKeepXp) return;
        OfflinePlayer off = event.getPlayer();
        if (off == null || !off.isOnline()) return;
        Player p = off.getPlayer();
        if (p == null || !isQuarryWorld(p.getWorld())) return;
        event.set(CurrencyType.MONEY, 0.0);
        event.setAmount(0.0);
    }

    private void refundKitScaffolding(Player p, int amt) {
        if (p == null || !p.isOnline() || amt <= 0 || scaffoldingAmount <= 0) return;
        int current = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it != null && it.getType() == Material.SCAFFOLDING) current += it.getAmount();
        }
        int toGive = Math.min(amt, Math.max(0, scaffoldingAmount - current));
        if (toGive > 0) {
            p.getInventory().addItem(makeKitSupply(Material.SCAFFOLDING, toGive, "&eState-Issued Scaffolding"));
        }
    }

    private void refundKitTorch(Player p, int amt) {
        if (p == null || !p.isOnline() || amt <= 0 || torchAmount <= 0) return;
        int current = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it != null && it.getType() == Material.TORCH) current += it.getAmount();
        }
        int toGive = Math.min(amt, Math.max(0, torchAmount - current));
        while (toGive > 0) {
            int chunk = Math.min(64, toGive);
            p.getInventory().addItem(makeKitSupply(Material.TORCH, chunk, "&eQuarry Torches"));
            toGive -= chunk;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (!isQuarryWorld(event.getLocation().getWorld())) return;
        Material spawnedMat = event.getEntity().getItemStack().getType();
        if (spawnedMat == Material.SCAFFOLDING || spawnedMat == Material.TORCH) {
            event.setCancelled(true);
            int amt = event.getEntity().getItemStack().getAmount();
            Location loc = event.getLocation();
            Player nearest = null;
            double bestDistSq = 16.0 * 16.0;
            for (UUID uid : activeWorkers) {
                Player cand = Bukkit.getPlayer(uid);
                if (cand == null || !cand.isOnline() || !cand.getWorld().equals(loc.getWorld())) continue;
                double d2 = cand.getLocation().distanceSquared(loc);
                if (d2 <= bestDistSq) {
                    bestDistSq = d2;
                    nearest = cand;
                }
            }
            if (nearest != null) {
                if (spawnedMat == Material.SCAFFOLDING) refundKitScaffolding(nearest, amt);
                else refundKitTorch(nearest, amt);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        if (!isQuarryWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE) return;

        Item itemEntity = event.getItem();
        ItemStack stack = itemEntity.getItemStack();
        if (stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0) return;
        if (stack.getType() == Material.SCAFFOLDING || stack.getType() == Material.TORCH) {
            event.setCancelled(true);
            itemEntity.remove();
            return;
        }
        if (isKitItem(stack) || isDroppedItem(stack)) return;

        int qty = stack.getAmount();
        int deliveredOrders = 0;
        double paidOrders = 0.0;
        ItemStack remaining = stack.clone();

        // 1. Try open Buy Orders (/orders) first (buyer escrow pays worker 100%, 0% tax)
        if (fleaPlugin != null && fleaDeliverOrder != null) {
            try {
                double[] res = (double[]) fleaDeliverOrder.invoke(fleaPlugin, p, remaining);
                if (res != null && res.length >= 2) {
                    deliveredOrders = (int) Math.round(res[0]);
                    paidOrders = res[1];
                }
            } catch (Throwable ignored) {
            }
        }

        int remQty = qty - deliveredOrders;
        int listedFlea = 0;
        double paidState = 0.0;

        // 2. Any remaining units -> State pays worker immediately & auto-lists onto /flea under "State"
        if (remQty > 0) {
            remaining.setAmount(remQty);
            double sellUnit = queryShopSellUnit(p, remaining);
            double buyUnit = queryShopBuyUnit(p, remaining);
            if (sellUnit > 0.0) {
                double bonusMult = isPriorityMatch(remaining.getType()) ? priorityBonusMultiplier : 1.0;
                paidState = round2(sellUnit * remQty * workerPayMultiplier * bonusMult);
                if (paidState > 0.0 && !withdrawFromStateFund("Quarry payroll (" + p.getName() + ")", paidState)) {
                    long now = System.currentTimeMillis();
                    if (now - lastFundWarnMs.getOrDefault(p.getUniqueId(), 0L) >= 10_000L) {
                        lastFundWarnMs.put(p.getUniqueId(), now);
                        p.sendMessage(color("&8[&cState Quarry&8] &cThe State Fund is out of cash! Quarry payouts are paused until State /flea sales or taxes replenish it."));
                    }
                    return;
                }
                Economy econ = getEconomy();
                if (econ != null && paidState > 0.0) {
                    econ.depositPlayer(p, paidState);
                }
                double listUnit = buyUnit > 0.0
                    ? (buyUnit * stateFleaBuyRatio)
                    : (sellUnit * stateFleaFallbackSellMult);
                double listTotal = Math.max(0.01, round2(listUnit * remQty));
                if (fleaPlugin != null && fleaAddStateListing != null) {
                    try {
                        fleaAddStateListing.invoke(fleaPlugin, remaining, listTotal);
                        listedFlea = remQty;
                    } catch (Throwable ignored) {
                    }
                }
            } else {
                // Non-vendorable item (e.g. enchanted loot, stew, maps): never enter Quarry kit inventory
                event.setCancelled(true);
                itemEntity.remove();
                if (deliveredOrders > 0) {
                    recordBatch(p.getUniqueId(), paidOrders, 0, deliveredOrders);
                    String base = shiftPath(p.getUniqueId());
                    dataCfg.set(base + ".earned-today", round2(dataCfg.getDouble(base + ".earned-today", 0.0) + round2(paidOrders)));
                    dataCfg.set(base + ".shipped-today", dataCfg.getInt(base + ".shipped-today", 0) + deliveredOrders);
                }
                return;
            }
        }

        // Everything was shipped — cancel pickup & remove entity!
        event.setCancelled(true);
        itemEntity.remove();
        double totalPaid = round2(paidOrders + paidState);
        recordBatch(p.getUniqueId(), totalPaid, listedFlea, deliveredOrders);

        String base = shiftPath(p.getUniqueId());
        dataCfg.set(base + ".earned-today", round2(dataCfg.getDouble(base + ".earned-today", 0.0) + totalPaid));
        dataCfg.set(base + ".shipped-today", dataCfg.getInt(base + ".shipped-today", 0) + listedFlea + deliveredOrders);
    }

    private boolean withdrawFromStateFund(String detail, double amount) {
        if (amount <= 0.0) return true;
        Plugin gov = Bukkit.getPluginManager().getPlugin("GrandLandGov");
        if (gov == null || !gov.isEnabled()) return true; // standalone fallback if Gov plugin isn't installed
        try {
            Method m = gov.getClass().getMethod("withdrawPublicWorks", String.class, String.class, double.class);
            Object res = m.invoke(gov, "State Quarry", detail, amount);
            return !(res instanceof Boolean b) || b;
        } catch (Throwable ignored) {
            return true;
        }
    }

    private void recordBatch(UUID uid, double earned, int fleaQty, int orderQty) {
        BatchNotice b = batches.computeIfAbsent(uid, k -> new BatchNotice());
        b.earned = round2(b.earned + earned);
        b.shippedFlea += fleaQty;
        b.shippedOrders += orderQty;
        b.lastActivityMs = System.currentTimeMillis();
    }

    private void removeShiftBar(UUID uid) {
        BossBar bar = shiftBars.remove(uid);
        if (bar != null) bar.removeAll();
    }

    private void updateShiftBar(Player p, double lastEarned, int lastFlea, int lastOrders) {
        UUID uid = p.getUniqueId();
        String base = shiftPath(uid);
        String savedDate = dataCfg.getString(base + ".date", "");
        double earnedToday = todayStr().equals(savedDate) ? dataCfg.getDouble(base + ".earned-today", 0.0) : 0.0;
        int shippedToday = todayStr().equals(savedDate) ? dataCfg.getInt(base + ".shipped-today", 0) : 0;

        String prioSuffix = "";
        if (priorityMaterial != null && priorityBonusMultiplier > 1.001) {
            int bonusPct = (int) Math.round((priorityBonusMultiplier - 1.0) * 100.0);
            prioSuffix = " &8| &6★ " + prettyMat(priorityMaterial) + " +" + bonusPct + "%";
        }
        String title = color("&a&lQuarry Shift &8| &a+⛃" + MONEY_FMT.format(lastEarned)
            + " &8(&e" + lastFlea + " /flea"
            + (lastOrders > 0 ? " &8· &a" + lastOrders + " /orders" : "")
            + "&8) &8| &7Today: &6⛃" + MONEY_FMT.format(earnedToday)
            + " &8(&f" + shippedToday + " shipped&8)" + prioSuffix);
        BossBar bar = shiftBars.computeIfAbsent(uid, k -> {
            BossBar b = Bukkit.createBossBar(title, BarColor.GREEN, BarStyle.SOLID);
            b.addPlayer(p);
            return b;
        });
        bar.setTitle(title);
        bar.setProgress(1.0);
        if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
    }

    private void logQuarryEvent(String type, String actor, int qty, double amount) {
        if (eventsFile == null || amount <= 0.0) return;
        try {
            if (!getDataFolder().exists()) getDataFolder().mkdirs();
            String safeActor = String.valueOf(actor).replace("\\", "").replace("\"", "");
            String line = "{\"ts\":" + System.currentTimeMillis()
                + ",\"type\":\"" + type + "\""
                + ",\"actor\":\"" + safeActor + "\""
                + ",\"qty\":" + qty
                + ",\"amount\":" + round2(amount) + "}\n";
            java.nio.file.Files.writeString(
                eventsFile.toPath(),
                line,
                java.nio.charset.StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND
            );
        } catch (IOException ignored) {
        }
    }

    private void flushBatches() {
        for (Map.Entry<UUID, BatchNotice> e : batches.entrySet()) {
            BatchNotice b = e.getValue();
            if (b.earned <= 0.0 && b.shippedFlea <= 0 && b.shippedOrders <= 0) continue;
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || !p.isOnline() || !isQuarryWorld(p.getWorld())) {
                batches.remove(e.getKey());
                removeShiftBar(e.getKey());
                continue;
            }
            if (b.earned > 0.0) {
                logQuarryEvent("quarry_pay", p.getName(), b.shippedFlea + b.shippedOrders, b.earned);
            }
            updateShiftBar(p, b.earned, b.shippedFlea, b.shippedOrders);
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.25f, 1.4f);
            b.earned = 0.0;
            b.shippedFlea = 0;
            b.shippedOrders = 0;
        }
    }

    private double queryShopSellUnit(OfflinePlayer p, ItemStack stack) {
        if (fleaPlugin != null && fleaGetSellUnit != null) {
            try {
                Object res = fleaGetSellUnit.invoke(fleaPlugin, p, stack);
                if (res instanceof Number n) return n.doubleValue();
            } catch (Throwable ignored) {
            }
        }
        if (esguiGetSellPrice != null && sellPriceGetPrices != null) {
            try {
                Optional<?> opt = (Optional<?>) esguiGetSellPrice.invoke(null, p, stack);
                if (opt != null && opt.isPresent()) {
                    Object prices = sellPriceGetPrices.invoke(opt.get());
                    if (prices instanceof Map<?, ?> map) {
                        double sum = 0.0;
                        for (Object v : map.values()) if (v instanceof Number n) sum += n.doubleValue();
                        if (sum > 0.0 && stack.getAmount() > 0) return sum / stack.getAmount();
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return -1.0;
    }

    private double queryShopBuyUnit(OfflinePlayer p, ItemStack stack) {
        if (fleaPlugin != null && fleaGetBuyUnit != null) {
            try {
                Object res = fleaGetBuyUnit.invoke(fleaPlugin, p, stack);
                if (res instanceof Number n) return n.doubleValue();
            } catch (Throwable ignored) {
            }
        }
        return -1.0;
    }

    // -------------------- Command --------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub;
        if (args.length > 0) {
            sub = args[0].toLowerCase(Locale.ROOT);
        } else if (sender instanceof Player p && !isQuarryWorld(p.getWorld())) {
            sub = "enter";
        } else {
            sub = "status";
        }
        if (sub.equals("reload")) {
            if (!sender.hasPermission("grandlandquarry.admin")) {
                sender.sendMessage(color("&cNo permission."));
                return true;
            }
            loadSettings();
            hookFleaAndShop();
            sender.sendMessage(color("&aGrandLandQuarry reloaded."));
            return true;
        }
        if (sub.equals("reset")) {
            if (!sender.hasPermission("grandlandquarry.admin")) {
                sender.sendMessage(color("&cNo permission."));
                return true;
            }
            OfflinePlayer target = args.length > 1 ? Bukkit.getOfflinePlayer(args[1]) : (sender instanceof Player p ? p : null);
            if (target == null) {
                sender.sendMessage(color("&cUsage: /quarry reset <player>"));
                return true;
            }
            dataCfg.set(shiftPath(target.getUniqueId()), null);
            saveData();
            sender.sendMessage(color("&aReset daily Quarry shift for &e" + target.getName() + "&a."));
            return true;
        }
        if (sub.equals("enter") || sub.equals("start")) {
            if (!(sender instanceof Player p)) return true;
            if (p.getWorld().getName().toLowerCase(Locale.ROOT).startsWith("mining_world")) {
                p.sendMessage(color("&8[&aQuarry&8] &cYou cannot start a Quarry shift while inside an Extraction Raid!"));
                return true;
            }
            if (isQuarryWorld(p.getWorld())) {
                p.sendMessage(color("&8[&aQuarry&8] &7You're already inside the Resource World! Use &e/quarry leave &7to exit."));
                return true;
            }
            String base = shiftPath(p.getUniqueId());
            String savedDate = dataCfg.getString(base + ".date", "");
            boolean done = dailyShiftEnabled && todayStr().equals(savedDate) && dataCfg.getBoolean(base + ".completed", false);
            boolean isCreativeAdmin = p.hasPermission("grandlandquarry.admin") && p.getGameMode() == GameMode.CREATIVE;
            if (done && !isCreativeAdmin) {
                p.sendMessage(color("&8[&aQuarry&8] &eYou've already finished today's Quarry shift! &7Come back tomorrow for a fresh set of State-Issued tools."));
                return true;
            }
            if (activeSite.equals("NETHER")) {
                World nw = Bukkit.getWorld(netherWorldName);
                if (nw != null) {
                    p.teleport(ensureSafeNetherSpawn(nw));
                    return true;
                }
            }
            p.performCommand("resource");
            return true;
        }
        if (sub.equals("needed") || sub.equals("briefing") || sub.equals("orders")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            sendQuarryBriefing(p);
            return true;
        }
        if (sub.equals("leave")) {
            if (!(sender instanceof Player p)) return true;
            if (!isQuarryWorld(p.getWorld())) {
                p.sendMessage(color("&7You aren't inside the Resource World."));
                return true;
            }
            sendToExit(p);
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only for status.");
            return true;
        }
        String base = shiftPath(p.getUniqueId());
        String savedDate = dataCfg.getString(base + ".date", "never");
        boolean done = todayStr().equals(savedDate) && dataCfg.getBoolean(base + ".completed", false);
        double earned = todayStr().equals(savedDate) ? dataCfg.getDouble(base + ".earned-today", 0.0) : 0.0;
        int shipped = todayStr().equals(savedDate) ? dataCfg.getInt(base + ".shipped-today", 0) : 0;
        p.sendMessage(color("&6&lQuarry Shift Status &8(" + todayStr() + ")"));
        p.sendMessage(color("  &7Status: " + (done ? "&cCompleted today" : "&aAvailable / Active")));
        p.sendMessage(color("  &7Earned today: &6⛃" + MONEY_FMT.format(earned) + " &8| &7Shipped: &f" + shipped + " items"));
        if (isQuarryWorld(p.getWorld())) {
            p.sendMessage(color("  &7Exit: &e/quarry leave"));
        } else if (!done || p.hasPermission("grandlandquarry.admin")) {
            p.sendMessage(color("  &7Enter: &e/quarry &8(or &e/reserve&8)"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> out = new ArrayList<>(Arrays.asList("enter", "start", "status", "needed", "leave"));
            if (sender.hasPermission("grandlandquarry.admin")) {
                out.add("reset");
                out.add("reload");
            }
            return out;
        }
        return Collections.emptyList();
    }

    private boolean isPriorityMatch(Material picked) {
        if (priorityMaterial == null || picked == null) return false;
        if (picked == priorityMaterial) return true;
        return switch (priorityMaterial) {
            case RAW_IRON -> picked == Material.IRON_ORE || picked == Material.DEEPSLATE_IRON_ORE;
            case RAW_GOLD -> picked == Material.GOLD_ORE || picked == Material.DEEPSLATE_GOLD_ORE || picked == Material.NETHER_GOLD_ORE;
            case RAW_COPPER -> picked == Material.COPPER_ORE || picked == Material.DEEPSLATE_COPPER_ORE;
            case COAL -> picked == Material.COAL_ORE || picked == Material.DEEPSLATE_COAL_ORE;
            case DIAMOND -> picked == Material.DIAMOND_ORE || picked == Material.DEEPSLATE_DIAMOND_ORE;
            case REDSTONE -> picked == Material.REDSTONE_ORE || picked == Material.DEEPSLATE_REDSTONE_ORE;
            case LAPIS_LAZULI -> picked == Material.LAPIS_ORE || picked == Material.DEEPSLATE_LAPIS_ORE;
            case CLAY_BALL -> picked == Material.CLAY;
            case QUARTZ -> picked == Material.NETHER_QUARTZ_ORE;
            default -> false;
        };
    }

    private static String prettyMat(Material mat) {
        if (mat == null) return "None";
        String[] parts = mat.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    private void sendQuarryBriefing(Player p) {
        long now = System.currentTimeMillis();
        if (now - cachedBriefingAtMs > 15_000L) {
            List<String> lines = new ArrayList<>();
            lines.add(color("&8━━━━━━ &a&lQuarry Shift Briefing &8━━━━━━"));
            lines.add(color(" &7Active Site: " + (activeSite.equals("NETHER") ? "&c&lNether Expedition &7(Fire Res active)" : "&aOverworld Quarry")));
            if (priorityMaterial != null && priorityBonusMultiplier > 1.001) {
                int bonusPct = (int) Math.round((priorityBonusMultiplier - 1.0) * 100.0);
                lines.add(color(" &6🏛 Priority Contract: &e" + prettyMat(priorityMaterial) + " &a(+" + bonusPct + "% Quarry Bonus Pay!)"));
            }
            File fmDir = new File(getDataFolder().getParentFile(), "GrandLandFleaMarket");
            File ordersFile = new File(fmDir, "orders.yml");
            if (ordersFile.exists()) {
                try {
                    YamlConfiguration oc = YamlConfiguration.loadConfiguration(ordersFile);
                    org.bukkit.configuration.ConfigurationSection sec = oc.getConfigurationSection("orders");
                    Map<String, double[]> agg = new HashMap<>(); // mat -> [remQty, maxPrice]
                    if (sec != null) {
                        for (String k : sec.getKeys(false)) {
                            String status = sec.getString(k + ".status", "ACTIVE");
                            if (!"ACTIVE".equalsIgnoreCase(status)) continue;
                            long exp = sec.getLong(k + ".expires-at", 0L);
                            if (exp > 0L && exp <= now) continue;
                            int rem = sec.getInt(k + ".amount", 0) - sec.getInt(k + ".delivered", 0);
                            double price = sec.getDouble(k + ".price", 0.0);
                            if (rem <= 0 || price <= 0.0) continue;
                            String mat = sec.getString(k + ".material", "").toUpperCase(Locale.ROOT);
                            if (mat.isEmpty()) continue;
                            double[] cur = agg.computeIfAbsent(mat, x -> new double[]{0.0, 0.0});
                            cur[0] += rem;
                            if (price > cur[1]) cur[1] = price;
                        }
                    }
                    List<Map.Entry<String, double[]>> topOrders = new ArrayList<>(agg.entrySet());
                    topOrders.sort((a, b) -> Double.compare(b.getValue()[0] * b.getValue()[1], a.getValue()[0] * a.getValue()[1]));
                    if (!topOrders.isEmpty()) {
                        List<String> pills = new ArrayList<>();
                        for (int i = 0; i < Math.min(4, topOrders.size()); i++) {
                            Map.Entry<String, double[]> e = topOrders.get(i);
                            Material m = Material.matchMaterial(e.getKey());
                            String nm = m != null ? prettyMat(m) : e.getKey();
                            pills.add("&e" + nm + " &7(×" + ((int) e.getValue()[0]) + " @ &a⛃" + MONEY_FMT.format(e.getValue()[1]) + "&7)");
                        }
                        lines.add(color(" &c🔥 Top /orders (0% tax): " + String.join("&8, ", pills)));
                    }
                } catch (Throwable ignored) {}
            }
            File listingsFile = new File(fmDir, "listings.yml");
            if (listingsFile.exists()) {
                try {
                    YamlConfiguration lc = YamlConfiguration.loadConfiguration(listingsFile);
                    org.bukkit.configuration.ConfigurationSection sec = lc.getConfigurationSection("listings");
                    Map<String, Integer> counts = new HashMap<>();
                    if (sec != null) {
                        for (String k : sec.getKeys(false)) {
                            String seller = sec.getString(k + ".seller", "");
                            if (!"00000000-0000-0000-0000-000000000000".equals(seller)) continue;
                            String rawId = sec.getString(k + ".item.id", "");
                            String mat = rawId.replace("minecraft:", "").toUpperCase(Locale.ROOT);
                            int cnt = Math.max(1, sec.getInt(k + ".item.count", 1));
                            if (!mat.isEmpty()) counts.merge(mat, cnt, Integer::sum);
                        }
                    }
                    List<Map.Entry<String, Integer>> over = new ArrayList<>();
                    for (Map.Entry<String, Integer> e : counts.entrySet()) {
                        if (e.getValue() >= oversupplyWarningThreshold) over.add(e);
                    }
                    over.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
                    if (!over.isEmpty()) {
                        List<String> pills = new ArrayList<>();
                        for (int i = 0; i < Math.min(3, over.size()); i++) {
                            Map.Entry<String, Integer> e = over.get(i);
                            Material m = Material.matchMaterial(e.getKey());
                            String nm = m != null ? prettyMat(m) : e.getKey();
                            pills.add("&f" + nm + " &7(" + String.format(Locale.US, "%,d", e.getValue()) + ")");
                        }
                        lines.add(color(" &e⚠ Flooded on [GLPR]: " + String.join("&8, ", pills)));
                    }
                } catch (Throwable ignored) {}
            }
            lines.add(color(" &8Check anytime with &e/quarry needed &8| Full demand: &bgrandland.net"));
            cachedBriefingLines = lines;
            cachedBriefingAtMs = now;
        }
        for (String line : cachedBriefingLines) {
            p.sendMessage(line);
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
