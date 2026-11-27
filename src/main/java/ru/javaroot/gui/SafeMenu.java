package ru.javaroot.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.javaroot.cfg.Msg;
import ru.javaroot.db.mdl.Report;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public abstract class SafeMenu implements InventoryHolder {

    protected static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Moscow"));

    protected Inventory inv;
    private long lastClickAt;

    public final void open(Player player) {
        this.inv = createInventory();
        render(player);
        player.openInventory(inv);
    }

    protected abstract Inventory createInventory();

    protected abstract void render(Player player);

    public abstract void handleClick(InventoryClickEvent event);

    public boolean tryAcquireClick(long cooldownMs) {
        long now = System.currentTimeMillis();
        if (now - lastClickAt < cooldownMs) {
            return false;
        }
        lastClickAt = now;
        return true;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    protected static ItemStack makeItem(Material mat, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            if (lore != null && !lore.isEmpty()) {
                meta.lore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    protected static ItemStack reportItem(Report r, Msg msg) {
        String date = DATE_FMT.format(Instant.ofEpochMilli(r.createdAt()));
        String resolver = r.resolverName() != null ? r.resolverName() : msg.unknownValue();
        String status = msg.statusColor(r.status()) + msg.statusLabel(r.status());
        String locStr = r.hasLoc()
                ? r.world() + " " + (int) Math.floor(r.x()) + " " + (int) Math.floor(r.y()) + " " + (int) Math.floor(r.z())
                : msg.unknownValue();

        Map<String, String> vars = Map.ofEntries(
                Map.entry("%id%", String.valueOf(r.id())),
                Map.entry("%reporter%", r.reporterName()),
                Map.entry("%reported%", r.reportedName()),
                Map.entry("%date%", date),
                Map.entry("%status%", status),
                Map.entry("%status_color%", ""),
                Map.entry("%resolver%", resolver),
                Map.entry("%location%", locStr)
        );
        Map<String, String> literalVars = Map.of("%reason%", r.reason());

        Component name = msg.itemName(msg.reportItemName(), vars);
        List<Component> lore = msg.itemLore(msg.reportLore(), vars, literalVars);
        return makeItem(Material.PAPER, name, lore);
    }
}
