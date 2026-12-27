package org.ThienNguyen.feature.storage;

import java.io.IOException;
import java.util.*;
import org.ThienNguyen.Main;
import org.ThienNguyen.command.FeatureCommands;
import org.ThienNguyen.core.compat.PaperNames;
import org.ThienNguyen.feature.itemedit.EditorMenu;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class StorageCommands extends FeatureCommands {
    public StorageCommands(Main plugin) { super(plugin); }

    public void storage(CommandSender sender, String[] args) {
        var storage = plugin.getItemStorageManager();
        try {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "storage" -> {
                    if (args.length == 1) { browse(sender,null); return; }
                    if (args[1].equalsIgnoreCase("reload") && args.length == 2) {
                        sender.sendMessage(storage.reload() ? PFX_OK + "Đã nạp kho items/." : PFX_ERR + "Lỗi YAML. Giữ kho đang dùng, xem console.");
                        return;
                    }
                    if (args[1].equalsIgnoreCase("import") && args.length == 4) {
                        if (!sender.hasPermission("myitem.admin") && !sender.hasPermission("myitem.load")) {
                            sender.sendMessage(PFX_ERR + "Cần thêm quyền myitem.load."); return;
                        }
                        StorageFiles.validate(args[2],args[3]);
                        var old = plugin.getItemDatabase().loadItem(args[3]);
                        if (old == null) throw new IllegalArgumentException("Không tìm thấy ID SQLite: " + args[3]);
                        storage.store(args[2],args[3],old,false);
                        sender.sendMessage(PFX_OK + "Đã sao chép sang " + args[2] + "/" + args[3] + ".");
                        return;
                    }
                    sender.sendMessage(PFX + "/mi storage <browse|create|save|load|delete|import|reload>");
                }
                case "list", "browse" -> {
                    if (args.length > 2) throw new IllegalArgumentException("/mi " + args[0] + " [TYPE]");
                    String type = args.length == 2 ? args[1] : null;
                    if (args[0].equalsIgnoreCase("browse")) browse(sender,type);
                    else {
                        var list = type == null ? storage.getTypeNames() : storage.getIdsByType(type);
                        sender.sendMessage(PFX + (type == null ? "TYPE" : type) + " (" + list.size() + "): §f"
                                + String.join(", ",list.subList(0,Math.min(list.size(),50))));
                        if (list.size() > 50) sender.sendMessage("§7Xem đầy đủ: /mi browse" + (type == null ? "" : " " + type));
                    }
                }
                case "create", "save" -> {
                    boolean create = args[0].equalsIgnoreCase("create");
                    if (create && args.length == 2) {
                        StorageFiles.validate(args[1],"id");
                        if (!storage.createTypeFile(args[1])) throw new IllegalArgumentException("TYPE đã có hoặc không ghi được tệp.");
                        sender.sendMessage(PFX_OK + "Đã tạo items/" + args[1] + ".yml");
                        return;
                    }
                    if (args.length < 3 || args.length > 4 || (!create && args.length == 4 && !args[3].equalsIgnoreCase("confirm")))
                        throw new IllegalArgumentException(create ? "/mi create TYPE ID [MATERIAL]" : "/mi save TYPE ID [confirm]");
                    ItemStack item;
                    if (create && args.length == 4) {
                        var material = PaperNames.matchMaterial(args[3]);
                        if (material == null || !material.isItem() || material.isAir()) throw new IllegalArgumentException("Vật liệu không hợp lệ.");
                        item = new ItemStack(material);
                    } else {
                        if (!(sender instanceof Player p)) throw new IllegalArgumentException("Console: /mi create TYPE ID MATERIAL");
                        item = p.getInventory().getItemInMainHand();
                        if (item.getType().isAir()) throw new IllegalArgumentException("Cầm vật phẩm cần lưu hoặc dùng /mi create TYPE ID MATERIAL.");
                    }
                    storage.store(args[1],args[2],item,!create && args.length == 4);
                    sender.sendMessage(PFX_OK + "Đã lưu " + args[1] + "/" + args[2] + " §7• /mi get " + args[1] + " " + args[2]);
                }
                case "delete" -> {
                    if (args.length < 3) throw new IllegalArgumentException("/mi delete TYPE ID confirm");
                    if (args.length != 4 || !args[3].equalsIgnoreCase("confirm"))
                        throw new IllegalArgumentException("Xác nhận: /mi delete " + args[1] + " " + args[2] + " confirm");
                    storage.delete(args[1],args[2]);
                    sender.sendMessage(PFX_OK + "Đã xóa " + args[1] + "/" + args[2]);
                }
                case "edit" -> {
                    if (args.length == 1) { EditorMenu.open(sender,args); return; }
                    if (args.length != 3 || !(sender instanceof Player player)) throw new IllegalArgumentException("/mi edit TYPE ID");
                    if (!player.getInventory().getItemInMainHand().getType().isAir()) throw new IllegalArgumentException("Để trống tay chính trước khi lấy bản sửa.");
                    var copy = require(storage,args);
                    player.getInventory().setItemInMainHand(copy);
                    org.ThienNguyen.feature.combat.CombatCacheListener.refreshCache(player);
                    player.sendMessage(PFX + "Đang sửa bản sao. Lưu lại bằng §e/mi save " + args[1] + " " + args[2] + " confirm");
                    EditorMenu.open(sender,args);
                }
                case "get", "give" -> {
                    boolean give = args[0].equalsIgnoreCase("give");
                    if (args.length < 3 || args.length > (give ? 5 : 4)) throw new IllegalArgumentException(give
                            ? "/mi give TYPE ID [player] [amount]" : "/mi get TYPE ID [amount]");
                    Player target = give && args.length >= 4 ? Bukkit.getPlayerExact(args[3]) : sender instanceof Player p ? p : null;
                    if (target == null) throw new IllegalArgumentException("Cần chỉ định người chơi đang online.");
                    ItemStack item = require(storage,args);
                    int count = args.length == (give ? 5 : 4) ? Integer.parseInt(args[args.length-1]) : item.getAmount();
                    if (!validAmount(sender,count)) return;
                    int max = Math.max(1,item.getMaxStackSize());
                    if (count > max * 36) throw new IllegalArgumentException("Tối đa 36 stack mỗi lần cấp.");
                    boolean overflow = false;
                    for (int left=count; left>0; left-=max) {
                        var stack = item.clone();
                        stack.setAmount(Math.min(left,max));
                        var excess = target.getInventory().addItem(stack);
                        if (!excess.isEmpty()) overflow = true;
                        excess.values().forEach(rest -> target.getWorld().dropItemNaturally(target.getLocation(),rest));
                    }
                    if (overflow) target.sendMessage(PFX_WRN + "Túi đầy, phần dư đã rơi dưới chân.");
                    sender.sendMessage(PFX_OK + args[1] + "/" + args[2] + " ×" + count + " → " + target.getName());
                    if (target != sender) target.sendMessage(PFX_OK + "Nhận " + args[1] + "/" + args[2] + " ×" + count);
                }
            }
        } catch (NumberFormatException invalid) {
            sender.sendMessage(PFX_ERR + "Số lượng phải là số nguyên dương.");
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(PFX_ERR + invalid.getMessage());
        } catch (IOException | IllegalStateException failed) {
            plugin.getLogger().warning("Storage: " + failed.getMessage());
            sender.sendMessage(PFX_ERR + "Không thể cập nhật kho. Kiểm tra tệp YAML và console.");
        }
    }
    private ItemStack require(ItemStorageManager storage,String[] args) {
        var item = storage.getItem(args[1],args[2]);
        if (item == null) throw new IllegalArgumentException("Không tìm thấy " + args[1] + "/" + args[2] + ". Dùng /mi list " + args[1]);
        return item;
    }
    private void browse(CommandSender sender,String type) {
        if (!(sender instanceof Player player)) throw new IllegalArgumentException("Console: /mi list [TYPE]");
        if (type == null) plugin.getMiBrowseGUI().openTypePage(player,0);
        else if (plugin.getItemStorageManager().getTypeNames().stream().anyMatch(type::equalsIgnoreCase))
            plugin.getMiBrowseGUI().openItemPage(player,type,0);
        else throw new IllegalArgumentException("Không có TYPE: " + type);
    }
}
