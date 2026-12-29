package com.soramc.anime.command;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.BossType;
import com.soramc.anime.model.KunaiType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.SkillItemType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SoraAnimeCommand implements CommandExecutor, TabCompleter {

    private final SoraAnimePlugin plugin;

    public SoraAnimeCommand(SoraAnimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player p) {
                plugin.getMenuManager().openMain(p);
            } else {
                sender.sendMessage("Dùng: /anime [npc|boss|castle|give|reload]");
            }
            return true;
        }
        if (!sender.hasPermission("soraanime.admin")) {
            sender.sendMessage(TextUtil.color("&5[SoraAnime] &cBạn không có quyền dùng lệnh quản trị!"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage(TextUtil.color("&5[SoraAnime] &aĐã nạp lại config.yml v2.0.2!"));
            }
            case "npc" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Chỉ dùng trong game.");
                    return true;
                }
                String sub = args.length > 1 ? args[1].toLowerCase() : "spawn";
                switch (sub) {
                    case "spawn" -> {
                        plugin.getNpcManager().spawnAt(p.getLocation(), true);
                        p.sendMessage(TextUtil.color("&5[SoraAnime] &aĐã triệu hồi NPC Dân Làng cầm Kiếm Diệt Quỷ!"));
                    }
                    case "move" -> {
                        plugin.getNpcManager().moveNpc(p.getLocation());
                        p.sendMessage(TextUtil.color("&5[SoraAnime] &aĐã di dời NPC sang vị trí của bạn!"));
                    }
                    case "remove" -> {
                        plugin.getNpcManager().removeNpc();
                        p.sendMessage(TextUtil.color("&5[SoraAnime] &eĐã xóa NPC giao dịch!"));
                    }
                    default -> p.sendMessage(TextUtil.color("&eDùng: /anime npc <spawn|move|remove>"));
                }
            }
            case "boss" -> {
                String sub = args.length > 1 ? args[1].toLowerCase() : "list";
                if (sub.equals("kill")) {
                    plugin.getBossManager().killActiveBoss(true);
                    return true;
                }
                if (sub.equals("spawn") && args.length >= 3 && sender instanceof Player p) {
                    BossType bt = BossType.fromId(args[2]);
                    if (bt == null) {
                        p.sendMessage(TextUtil.color("&cKhông tìm thấy Boss! Danh sách: " + Arrays.stream(BossType.values()).map(BossType::getId).toList()));
                        return true;
                    }
                    plugin.getBossManager().spawnBoss(bt, p.getLocation());
                    return true;
                }
                sender.sendMessage(TextUtil.color("&eDùng: /anime boss <spawn <id>|kill|list>"));
                sender.sendMessage(TextUtil.color("&77 Boss: &f" + String.join(", ", Arrays.stream(BossType.values()).map(BossType::getId).toList())));
            }
            case "castle" -> {
                if (sender instanceof Player p) {
                    if (!plugin.getCastleManager().isAvailable()) {
                        p.sendMessage(TextUtil.color("&cThế giới Vô Hạn Thành chưa sẵn sàng hoặc đang bị tắt trong config.yml."));
                        return true;
                    }
                    plugin.getCastleManager().dropPlayersIntoCastle(List.of(p), 30, "Thử nghiệm Vô Hạn Thành!", false);
                }
            }
            case "give" -> {
                if (args.length < 4) {
                    sender.sendMessage(TextUtil.color("&eDùng: /anime give <player> <armor|skill|kunai|mat> <id> [số_lượng]"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(TextUtil.color("&cKhông tìm thấy người chơi online: " + args[1]));
                    return true;
                }
                String kind = args[2].toLowerCase();
                String id = args[3];
                int amt = 1;
                if (args.length >= 5) {
                    try { amt = Math.max(1, Integer.parseInt(args[4])); } catch (NumberFormatException ignored) {}
                }
                switch (kind) {
                    case "armor" -> {
                        AnimeSetType set = AnimeSetType.fromId(id);
                        if (set == null) { sender.sendMessage(TextUtil.color("&cSai ID bộ giáp.")); return true; }
                        for (EquipmentSlot es : set.getSlots()) {
                            AnimeItemFactory.giveOrDrop(target, plugin.getItemFactory().createArmorPiece(set, es, true));
                        }
                    }
                    case "skill" -> {
                        SkillItemType sk = SkillItemType.fromId(id);
                        if (sk == null) { sender.sendMessage(TextUtil.color("&cSai ID item kỹ năng.")); return true; }
                        AnimeItemFactory.giveOrDrop(target, plugin.getItemFactory().createSkillItem(sk));
                    }
                    case "kunai" -> {
                        KunaiType k = KunaiType.fromId(id);
                        if (k == null) { sender.sendMessage(TextUtil.color("&cSai ID kunai.")); return true; }
                        int clamped = Math.min(16, amt);
                        AnimeItemFactory.giveOrDrop(target, plugin.getItemFactory().createKunai(k, clamped));
                    }
                    case "mat" -> {
                        MaterialType m = MaterialType.fromId(id);
                        if (m == null) { sender.sendMessage(TextUtil.color("&cSai ID nguyên liệu.")); return true; }
                        int clamped = Math.min(64, amt);
                        AnimeItemFactory.giveOrDrop(target, plugin.getItemFactory().createMaterial(m, clamped));
                    }
                    default -> {
                        sender.sendMessage(TextUtil.color("&cLoại không hợp lệ: armor|skill|kunai|mat"));
                        return true;
                    }
                }
                sender.sendMessage(TextUtil.color("&aĐã phát &e" + kind + ":" + id + " &acho &f" + target.getName()));
            }
            default -> sender.sendMessage(TextUtil.color("&eDùng: /anime [npc|boss|castle|give|reload]"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("soraanime.admin")) return List.of();
        if (args.length == 1) return List.of("npc", "boss", "castle", "give", "reload");
        if (args.length == 2 && args[0].equalsIgnoreCase("npc")) return List.of("spawn", "move", "remove");
        if (args.length == 2 && args[0].equalsIgnoreCase("boss")) return List.of("spawn", "kill", "list");
        if (args.length == 3 && args[0].equalsIgnoreCase("boss") && args[1].equalsIgnoreCase("spawn")) {
            return Arrays.stream(BossType.values()).map(BossType::getId).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) return List.of("armor", "skill", "kunai", "mat");
        if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            List<String> out = new ArrayList<>();
            switch (args[2].toLowerCase()) {
                case "armor" -> Arrays.stream(AnimeSetType.values()).forEach(s -> out.add(s.getId()));
                case "skill" -> Arrays.stream(SkillItemType.values()).forEach(s -> out.add(s.getId()));
                case "kunai" -> Arrays.stream(KunaiType.values()).forEach(s -> out.add(s.getId()));
                case "mat" -> Arrays.stream(MaterialType.values()).forEach(s -> out.add(s.getId()));
                default -> {}
            }
            return out;
        }
        return List.of();
    }
}
