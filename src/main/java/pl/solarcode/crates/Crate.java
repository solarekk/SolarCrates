package pl.solarcode.crates;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import java.util.*;

public class Crate {
    private final String id;
    private String displayName;
    private Location location;
    private UUID hologramUuid;
    private ItemStack keyItem;
    private final Map<Integer, CrateReward> rewards = new HashMap<>();

    public Crate(String id) {
        this.id = id;
        this.displayName = "<gradient:#FFB703:#FB8500><bold>Skrzynia " + id + "</bold></gradient>";
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    public UUID getHologramUuid() { return hologramUuid; }
    public void setHologramUuid(UUID hologramUuid) { this.hologramUuid = hologramUuid; }
    public ItemStack getKeyItem() { return keyItem; }
    public void setKeyItem(ItemStack keyItem) { this.keyItem = keyItem; }
    public Map<Integer, CrateReward> getRewards() { return rewards; }

    public static class CrateReward {
        public ItemStack item;
        public double chance;

        public CrateReward(ItemStack item, double chance) {
            this.item = item;
            this.chance = chance;
        }
    }
}
