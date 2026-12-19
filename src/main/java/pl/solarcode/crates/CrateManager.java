package pl.solarcode.crates;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class CrateManager {
    private final SolarCrates plugin;
    private final Map<String, Crate> crates = new HashMap<>();
    private final File file;
    private YamlConfiguration config;
    public final NamespacedKey keyTag;
    public final MiniMessage mm = MiniMessage.miniMessage();
    public final String PREFIX = "<gradient:#FFB703:#FB8500><bold>SolarCode</bold></gradient> <dark_gray>»</dark_gray> ";

    public CrateManager(SolarCrates plugin) {
        this.plugin = plugin;
        this.keyTag = new NamespacedKey(plugin, "solarcode_crate_key");
        this.file = new File(plugin.getDataFolder(), "crates.yml");
        loadCrates();
    }

    public Component parse(String text) {
        return mm.deserialize("<!italic>" + text);
    }

    public void loadCrates() {
        crates.clear();
        if (!file.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = config.getConfigurationSection("crates");
        if (sec == null) return;

        for (String id : sec.getKeys(false)) {
            Crate crate = new Crate(id);
            crate.setDisplayName(sec.getString(id + ".displayName", "<yellow>" + id));
            crate.setLocation(sec.getLocation(id + ".location"));
            String holoStr = sec.getString(id + ".hologram");
            if (holoStr != null) crate.setHologramUuid(UUID.fromString(holoStr));
            crate.setKeyItem(sec.getItemStack(id + ".keyItem", createDefaultKey(id)));

            ConfigurationSection rewSec = sec.getConfigurationSection(id + ".rewards");
            if (rewSec != null) {
                for (String slotStr : rewSec.getKeys(false)) {
                    int slot = Integer.parseInt(slotStr);
                    ItemStack item = rewSec.getItemStack(slotStr + ".item");
                    double chance = rewSec.getDouble(slotStr + ".chance", 50.0);
                    if (item != null) crate.getRewards().put(slot, new Crate.CrateReward(item, chance));
                }
            }
            crates.put(id.toLowerCase(), crate);
        }
    }

    public void saveCrates() {
        config = new YamlConfiguration();
        for (Crate crate : crates.values()) {
            String path = "crates." + crate.getId();
            config.set(path + ".displayName", crate.getDisplayName());
            config.set(path + ".location", crate.getLocation());
            config.set(path + ".hologram", crate.getHologramUuid() != null ? crate.getHologramUuid().toString() : null);
            config.set(path + ".keyItem", crate.getKeyItem());
            for (Map.Entry<Integer, Crate.CrateReward> entry : crate.getRewards().entrySet()) {
                config.set(path + ".rewards." + entry.getKey() + ".item", entry.getValue().item);
                config.set(path + ".rewards." + entry.getKey() + ".chance", entry.getValue().chance);
            }
        }
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void updateHologram(Crate crate) {
        if (crate.getHologramUuid() != null) {
            Entity old = Bukkit.getEntity(crate.getHologramUuid());
            if (old != null) old.remove();
        }
        Location loc = crate.getLocation();
        if (loc == null || loc.getWorld() == null) return;

        Location holoLoc = loc.clone().add(0.5, 1.45, 0.5);
        TextDisplay display = (TextDisplay) loc.getWorld().spawnEntity(holoLoc, EntityType.TEXT_DISPLAY);
        display.text(mm.deserialize(
                crate.getDisplayName() + "\n" +
                "<gray>Kliknij <green>PPM</green>, aby otworzyć</gray>\n" +
                "<gray>Kliknij <yellow>LPM</yellow>, aby podejrzeć drop</gray>"
        ));
        display.setBillboard(Display.Billboard.CENTER);
        display.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
        crate.setHologramUuid(display.getUniqueId());
        saveCrates();
    }

    public ItemStack createDefaultKey(String id) {
        ItemStack key = new ItemStack(Material.TRIAL_KEY);
        ItemMeta meta = key.getItemMeta();
        meta.displayName(parse("<gradient:#FFB703:#FB8500><bold>Klucz: " + id + "</bold></gradient>"));
        meta.lore(List.of(
                parse("<gray>Użyj na skrzyni na spawnie,</gray>"),
                parse("<gray>aby odebrać losową nagrodę!</gray>")
        ));
        meta.getPersistentDataContainer().set(keyTag, PersistentDataType.STRING, id.toLowerCase());
        key.setItemMeta(meta);
        return key;
    }

    public void giveKey(Player player, Crate crate, int amount) {
        ItemStack key = crate.getKeyItem().clone();
        ItemMeta meta = key.getItemMeta();
        meta.getPersistentDataContainer().set(keyTag, PersistentDataType.STRING, crate.getId().toLowerCase());
        key.setItemMeta(meta);
        key.setAmount(amount);
        player.getInventory().addItem(key);
    }

    public void openAdminPanel(Player player) {
        Inventory gui = Bukkit.createInventory(null, 54, parse("<dark_gray>SolarCode » Panel Skrzyń"));
        int slot = 0;
        for (Crate crate : crates.values()) {
            ItemStack icon = new ItemStack(Material.VAULT);
            ItemMeta meta = icon.getItemMeta();
            meta.displayName(parse(crate.getDisplayName()));
            meta.lore(List.of(
                    parse("<gray>ID: <white>" + crate.getId()),
                    parse("<gray>Nagrody: <gold>" + crate.getRewards().size()),
                    Component.empty(),
                    parse("<green>LPM <dark_gray>» <gray>Edytuj nagrody i szanse"),
                    parse("<yellow>PPM <dark_gray>» <gray>Odbierz klucz testowy"),
                    parse("<aqua>SHIFT + LPM <dark_gray>» <gray>Ustaw klucz z ręki")
            ));
            meta.getPersistentDataContainer().set(keyTag, PersistentDataType.STRING, crate.getId());
            icon.setItemMeta(meta);
            gui.setItem(slot++, icon);
        }
        player.openInventory(gui);
    }

    public void openRewardEditor(Player player, Crate crate) {
        Inventory gui = Bukkit.createInventory(null, 54, parse("<dark_gray>Edytor: <black>" + crate.getId()));
        for (Map.Entry<Integer, Crate.CrateReward> entry : crate.getRewards().entrySet()) {
            ItemStack display = entry.getValue().item.clone();
            ItemMeta meta = display.getItemMeta();
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(parse("<dark_gray><st>------------------</st>"));
            lore.add(parse("<gray>Szansa: <green>" + entry.getValue().chance + "%"));
            lore.add(parse("<yellow>LPM <dark_gray>» <green>+5% <dark_gray>| <yellow>PPM <dark_gray>» <red>-5%"));
            lore.add(parse("<red>SHIFT + PPM <dark_gray>» <gray>Usuń nagrodę"));
            meta.lore(lore);
            display.setItemMeta(meta);
            gui.setItem(entry.getKey(), display);
        }
        player.openInventory(gui);
    }

    public void openPreview(Player player, Crate crate) {
        Inventory gui = Bukkit.createInventory(null, 54, parse("<dark_gray>Podgląd: " + crate.getDisplayName()));
        for (Map.Entry<Integer, Crate.CrateReward> entry : crate.getRewards().entrySet()) {
            ItemStack display = entry.getValue().item.clone();
            ItemMeta meta = display.getItemMeta();
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(Component.empty());
            lore.add(parse("<gray>Szansa na trafienie: <gold>" + entry.getValue().chance + "%"));
            meta.lore(lore);
            display.setItemMeta(meta);
            gui.setItem(entry.getKey(), display);
        }
        player.openInventory(gui);
    }

    public void openCrate(Player player, Crate crate) {
        if (crate.getRewards().isEmpty()) {
            player.sendMessage(mm.deserialize(PREFIX + "<red>Ta skrzynia nie ma skonfigurowanych nagród!"));
            return;
        }
        List<Crate.CrateReward> list = new ArrayList<>(crate.getRewards().values());
        double totalWeight = list.stream().mapToDouble(r -> r.chance).sum();
        double random = Math.random() * totalWeight;
        Crate.CrateReward won = list.get(0);

        for (Crate.CrateReward reward : list) {
            random -= reward.chance;
            if (random <= 0) {
                won = reward;
                break;
            }
        }

        player.getInventory().addItem(won.item.clone());
        player.playSound(player.getLocation(), Sound.BLOCK_VAULT_OPEN_SHUTTER, 1f, 1.1f);
        player.spawnParticle(Particle.TOTEM_OF_UNDYING, crate.getLocation().clone().add(0.5, 1.0, 0.5), 25, 0.3, 0.3, 0.3, 0.1);

        Component itemName = won.item.displayName();
        player.sendMessage(mm.deserialize(PREFIX + "<gray>Otworzyłeś skrzynię i trafiłeś: ")
                .append(itemName)
                .append(mm.deserialize(" <gray>(x" + won.item.getAmount() + ")")));
    }

    public Crate getCrate(String id) { return crates.get(id.toLowerCase()); }
    public Collection<Crate> getAllCrates() { return crates.values(); }

    public Crate getCrateByLocation(Location loc) {
        return crates.values().stream()
                .filter(c -> c.getLocation() != null && c.getLocation().equals(loc))
                .findFirst().orElse(null);
    }

    public void createCrate(String id) {
        Crate crate = new Crate(id);
        crate.setKeyItem(createDefaultKey(id));
        crates.put(id.toLowerCase(), crate);
        saveCrates();
    }

    public void deleteCrate(String id) {
        Crate crate = crates.remove(id.toLowerCase());
        if (crate != null && crate.getHologramUuid() != null) {
            Entity holo = Bukkit.getEntity(crate.getHologramUuid());
            if (holo != null) holo.remove();
        }
        saveCrates();
    }
}
