package pl.solarcode.crates;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class GuiListener implements Listener {
    private final SolarCrates plugin;

    public GuiListener(SolarCrates plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Block block = e.getClickedBlock();
        if (block == null) return;

        CrateManager cm = plugin.getCrateManager();
        Crate crate = cm.getCrateByLocation(block.getLocation());
        if (crate == null) return;

        e.setCancelled(true);
        Player player = e.getPlayer();

        if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
            cm.openPreview(player, crate);
        } else if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.hasItemMeta()) {
                String tag = hand.getItemMeta().getPersistentDataContainer()
                        .get(cm.keyTag, PersistentDataType.STRING);
                if (crate.getId().equalsIgnoreCase(tag)) {
                    hand.setAmount(hand.getAmount() - 1);
                    cm.openCrate(player, crate);
                    return;
                }
            }
            player.sendMessage(cm.mm.deserialize(cm.PREFIX + "<red>Potrzebujesz klucza do skrzyni: " + crate.getDisplayName()));
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        String plainTitle = PlainTextComponentSerializer.plainText().serialize(e.getView().title());
        CrateManager cm = plugin.getCrateManager();

        if (plainTitle.startsWith("Podgląd: ")) {
            e.setCancelled(true);
            return;
        }

        if (plainTitle.equals("SolarCode » Panel Skrzyń")) {
            e.setCancelled(true);
            ItemStack clicked = e.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;

            String crateId = clicked.getItemMeta().getPersistentDataContainer()
                    .get(cm.keyTag, PersistentDataType.STRING);
            Crate crate = cm.getCrate(crateId);
            if (crate == null) return;

            if (e.isShiftClick() && e.isLeftClick()) {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (!hand.getType().isAir()) {
                    crate.setKeyItem(hand.clone());
                    cm.saveCrates();
                    player.sendMessage(cm.mm.deserialize(cm.PREFIX + "<green>Ustawiono przedmiot z ręki jako klucz!"));
                }
            } else if (e.isLeftClick()) {
                cm.openRewardEditor(player, crate);
            } else if (e.isRightClick()) {
                cm.giveKey(player, crate, 1);
            }
            return;
        }

        if (plainTitle.startsWith("Edytor: ")) {
            String crateId = plainTitle.replace("Edytor: ", "");
            Crate crate = cm.getCrate(crateId);
            if (crate == null) return;

            if (e.getClickedInventory() == e.getView().getTopInventory()) {
                e.setCancelled(true);
                int slot = e.getSlot();
                ItemStack cursor = e.getCursor();

                if (!cursor.getType().isAir()) {
                    crate.getRewards().put(slot, new Crate.CrateReward(cursor.clone(), 25.0));
                    cm.saveCrates();
                    cm.openRewardEditor(player, crate);
                    return;
                }

                Crate.CrateReward reward = crate.getRewards().get(slot);
                if (reward == null) return;

                if (e.isShiftClick() && e.isRightClick()) {
                    crate.getRewards().remove(slot);
                } else if (e.isLeftClick()) {
                    reward.chance = Math.min(100.0, reward.chance + 5.0);
                } else if (e.isRightClick()) {
                    reward.chance = Math.max(1.0, reward.chance - 5.0);
                }
                cm.saveCrates();
                cm.openRewardEditor(player, crate);
            }
        }
    }
}
