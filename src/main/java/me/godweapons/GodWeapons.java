package me.godweapons;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GodWeapons extends JavaPlugin implements Listener {

    private NamespacedKey key;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> noFall = new HashMap<>();

    @Override
    public void onEnable() {
        key = new NamespacedKey(this, "type");
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;

        Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1])
                : sender instanceof Player p ? p : null;
        if (target == null) {
            sender.sendMessage("Player not found.");
            return true;
        }

        ItemStack item;
        if (args[0].equalsIgnoreCase("mace")) {
            item = create(Material.MACE, "mace", "God Mace", "Right-click to leap");
            ItemMeta meta = item.getItemMeta();
            meta.addEnchant(Enchantment.DENSITY, 10, true);
            meta.addEnchant(Enchantment.BREACH, 6, true);
            meta.addEnchant(Enchantment.WIND_BURST, 3, true);
            item.setItemMeta(meta);
        } else if (args[0].equalsIgnoreCase("spear")) {
            item = create(Material.NETHERITE_SPEAR, "spear", "God Spear", "Every hit strikes lightning");
            ItemMeta meta = item.getItemMeta();
            meta.addEnchant(Enchantment.SHARPNESS, 10, true);
            meta.addEnchant(Enchantment.LUNGE, 5, true);
            meta.addEnchant(Enchantment.FIRE_ASPECT, 5, true);
            meta.addEnchant(Enchantment.LOOTING, 5, true);
            item.setItemMeta(meta);
        } else {
            return false;
        }

        target.getInventory().addItem(item);
        sender.sendMessage("Gave a god weapon to " + target.getName());
        return true;
    }

    private ItemStack create(Material material, String type, String name, String hint) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text(hint, NamedTextColor.GRAY)));
        meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, type);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isHolding(Player player, String type) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!item.hasItemMeta()) return false;
        return type.equals(item.getItemMeta().getPersistentDataContainer()
                .get(key, PersistentDataType.STRING));
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()) return;
        if (!isHolding(player, "mace")) return;

        long now = System.currentTimeMillis();
        if (now < cooldowns.getOrDefault(player.getUniqueId(), 0L)) return;
        cooldowns.put(player.getUniqueId(), now + 5000);
        noFall.put(player.getUniqueId(), now + 10000);

        player.setVelocity(player.getLocation().getDirection().multiply(0.8).setY(1.6));
    }

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (event.getCause() == EntityDamageEvent.DamageCause.THORNS) return;
        if (!isHolding(player, "spear")) return;

        event.getEntity().getWorld().strikeLightningEffect(event.getEntity().getLocation());
        event.setDamage(73); // 10 hearts through full Prot IV netherite
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        Long until = noFall.remove(event.getEntity().getUniqueId());
        if (until != null && System.currentTimeMillis() < until) {
            event.setCancelled(true);
        }
    }
}
File 5: .github/workflows/build.yml
name: Build
on: [push, workflow_dispatch]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '25'
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '9.2.0'
      - run: gradle build
      - uses: actions/upload-artifact@v4
        with:
          name: GodWeapons
          path: build/libs/*.jar
