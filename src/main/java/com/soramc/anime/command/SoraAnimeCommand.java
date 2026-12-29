package com.soramc.anime.command;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.ArmorTier;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.NarutoWeaponType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class SoraAnimeCommand implements CommandExecutor, TabCompleter {

    private final SoraAnimePlugin plugin;

    public SoraAnimeCommand(SoraAnimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Lệnh /anime chỉ dùng trong game hoặc kèm tham số quản trị.");
                return true;
            }
            if (!player.hasPermission("soraanime.use")) {
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không có quyền sử dụng lệnh này."));
                return true;
            }
            plugin.getMenuManager().openHub(player);
            return true;
        }

        if (!sender.hasPermission("soraanime.admin")) {
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không có quyền dùng lệnh quản trị."));
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> {
                plugin.reloadConfig();
                plugin.getHookManager().initHooks();
                sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã tải lại cấu hình SoraAnime."));
            }
            case "give" -> handleGive(sender, args);
            case "boss" -> handleBoss(sender, args);
            default -> sendAdminHelp(sender);
        }
        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&eDùng: /anime give <người_chơi> <bộ_giáp|infinity_sword|vũ_khí_naruto|shard|crystal|emblem> [free|premium|số_lượng]"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&cKhông tìm thấy người chơi &f" + args[1]));
            return;
        }
        String itemKey = args[2].toLowerCase();
        AnimeItemFactory factory = plugin.getItemFactory();

        if ("infinity_sword".equals(itemKey)) {
            giveSafe(target, factory.createInfinitySword());
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã trao &cNhật Luân Vô Hạn Đao &acho &f" + target.getName()));
            return;
        }

        NarutoWeaponType nw = NarutoWeaponType.fromId(itemKey);
        if (nw != null) {
            int amt = nw.isVaultMoney() ? Math.max(1, Math.min(16, plugin.getConfig().getInt("prices-vault.kunai-pack-amount", 16))) : 1;
            giveSafe(target, factory.createNarutoWeapon(nw, amt));
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã trao &f" + amt + "x " + nw.getColoredName() + " &acho &f" + target.getName()));
            return;
        }

        MaterialType mat = MaterialType.fromId(itemKey);
        if (mat != null) {
            int amt = 1;
            if (args.length >= 4) {
                try {
                    amt = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
                } catch (NumberFormatException ignored) {
                    amt = 1;
                }
            }
            giveSafe(target, factory.createMaterial(mat, amt));
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã trao &f" + amt + "x " + mat.getDisplayName() + " &acho &f" + target.getName()));
            return;
        }

        AnimeSetType set = AnimeSetType.fromId(itemKey);
        if (set == null) {
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&cKhông nhận diện được mã vật phẩm: &f" + itemKey));
            return;
        }
        ArmorTier tier = (args.length >= 4 && "free".equalsIgnoreCase(args[3])) ? ArmorTier.FREE : ArmorTier.PREMIUM;
        for (EquipmentSlot slot : set.getSlots()) {
            ItemStack piece = factory.createArmorPiece(set, slot, tier);
            if (piece != null) {
                giveSafe(target, piece);
            }
        }
        sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã trao trọn bộ &f" + set.getDisplayName()
                + " &7(" + (tier == ArmorTier.PREMIUM ? "Cao Cấp" : "Cày Chay") + ") &acho &f" + target.getName()));
    }

    private void handleBoss(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.color(plugin.prefix() + "&eDùng: /anime boss <spawn|kill|setspawn> [cursed_lord|infinity_demon|meteor_titan]"));
            return;
        }
        String action = args[1].toLowerCase();
        switch (action) {
            case "spawn" -> {
                String key = args.length >= 3 ? args[2].toLowerCase() : "cursed_lord";
                var loc = (sender instanceof Player p) ? p.getLocation() : plugin.getBossManager().getConfiguredSpawn();
                if (plugin.getBossManager().spawnBoss(key, loc)) {
                    sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã gọi Trùm &f" + key));
                } else {
                    sender.sendMessage(TextUtil.color(plugin.prefix() + "&cKhông thể gọi Trùm &f" + key + "&c. Kiểm tra tên Trùm trong config.yml."));
                }
            }
            case "kill" -> {
                plugin.getBossManager().clearActiveBoss(true);
                sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã xóa Trùm sự kiện hiện tại."));
            }
            case "setspawn" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Chỉ người chơi trong game mới đặt được tọa độ Trùm.");
                    return;
                }
                plugin.getBossManager().setConfiguredSpawn(p.getLocation());
                sender.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã lưu tọa độ xuất hiện Trùm sự kiện tại vị trí hiện tại."));
            }
            default -> sendAdminHelp(sender);
        }
    }

    private void sendAdminHelp(CommandSender sender) {
        sender.sendMessage(TextUtil.color(plugin.prefix() + "&eLệnh quản trị SoraAnime:"));
        sender.sendMessage(TextUtil.color("  &f/anime give <người_chơi> <mã_đồ> [free|premium]"));
        sender.sendMessage(TextUtil.color("  &f/anime boss spawn <cursed_lord|infinity_demon|meteor_titan>"));
        sender.sendMessage(TextUtil.color("  &f/anime boss kill &7| &f/anime boss setspawn"));
        sender.sendMessage(TextUtil.color("  &f/anime reload"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("soraanime.admin")) {
            return out;
        }
        if (args.length == 1) {
            out.addAll(List.of("give", "boss", "reload"));
        } else if (args.length == 2 && "boss".equalsIgnoreCase(args[0])) {
            out.addAll(List.of("spawn", "kill", "setspawn"));
        } else if (args.length == 3 && "boss".equalsIgnoreCase(args[0]) && "spawn".equalsIgnoreCase(args[1])) {
            out.addAll(List.of("cursed_lord", "infinity_demon", "meteor_titan"));
        } else if (args.length == 2 && "give".equalsIgnoreCase(args[0])) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        } else if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            for (AnimeSetType set : AnimeSetType.values()) {
                out.add(set.getId());
            }
            out.addAll(List.of("infinity_sword", "shard", "crystal", "emblem"));
            for (NarutoWeaponType w : NarutoWeaponType.values()) {
                out.add(w.getId());
            }
        } else if (args.length == 4 && "give".equalsIgnoreCase(args[0])) {
            out.addAll(List.of("premium", "free"));
        }
        String last = args[args.length - 1].toLowerCase();
        out.removeIf(s -> !s.toLowerCase().startsWith(last));
        return out;
    }

    private void giveSafe(Player target, ItemStack item) {
        if (item == null) {
            return;
        }
        var overflow = target.getInventory().addItem(item);
        for (ItemStack rem : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), rem);
        }
    }
}
