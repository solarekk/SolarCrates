package pl.solarcode.crates;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class SolarCrates extends JavaPlugin implements CommandExecutor, TabCompleter {
    private CrateManager crateManager;

    @Override
    public void onEnable() {
        crateManager = new CrateManager(this);
        PluginCommand cmd = getCommand("case");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);
    }

    public CrateManager getCrateManager() {
        return crateManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        if (args.length == 0 || args[0].equalsIgnoreCase("edit")) {
            crateManager.openAdminPanel(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> {
                if (args.length < 2) return false;
                crateManager.createCrate(args[1]);
                player.sendMessage(crateManager.mm.deserialize(crateManager.PREFIX + "<green>Utworzono skrzynię: <yellow>" + args[1]));
            }
            case "delete" -> {
                if (args.length < 2) return false;
                crateManager.deleteCrate(args[1]);
                player.sendMessage(crateManager.mm.deserialize(crateManager.PREFIX + "<red>Usunięto skrzynię: <yellow>" + args[1]));
            }
            case "ustaw-lokacje" -> {
                if (args.length < 2) return false;
                Crate crate = crateManager.getCrate(args[1]);
                Block target = player.getTargetBlockExact(5);
                if (crate != null && target != null) {
                    crate.setLocation(target.getLocation());
                    crateManager.updateHologram(crate);
                    player.sendMessage(crateManager.mm.deserialize(crateManager.PREFIX + "<green>Przypisano blok i utworzono hologram dla: <yellow>" + args[1]));
                }
            }
            case "give" -> {
                if (args.length < 4) return false;
                Player target = Bukkit.getPlayer(args[1]);
                Crate crate = crateManager.getCrate(args[2]);
                int amount = Integer.parseInt(args[3]);
                if (target != null && crate != null) {
                    crateManager.giveKey(target, crate, amount);
                    player.sendMessage(crateManager.mm.deserialize(crateManager.PREFIX + "<green>Nadano klucze graczowi <yellow>" + target.getName()));
                }
            }
            case "reload" -> {
                crateManager.loadCrates();
                player.sendMessage(crateManager.mm.deserialize(crateManager.PREFIX + "<green>Przeładowano konfigurację!"));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("edit", "create", "delete", "ustaw-lokacje", "give", "reload");
        }
        if (args.length == 2 && List.of("delete", "ustaw-lokacje").contains(args[0].toLowerCase())) {
            return crateManager.getAllCrates().stream().map(Crate::getId).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return crateManager.getAllCrates().stream().map(Crate::getId).toList();
        }
        return Collections.emptyList();
    }
}
