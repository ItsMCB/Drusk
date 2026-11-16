package me.itsmcb.drusk.features.specialitems;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.framework.TextUtils;
import me.itsmcb.vexelcore.bukkit.api.menu.Menu;
import me.itsmcb.vexelcore.bukkit.api.menu.MenuButton;
import me.itsmcb.vexelcore.bukkit.api.menu.MenuRowSize;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Axis;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.Campfire;
import org.bukkit.block.Furnace;
import org.bukkit.block.Smoker;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.block.data.Openable;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.Snowable;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class SpecialItemsListener implements Listener {

    private final Drusk instance;
    private final NamespacedKey key;

    public SpecialItemsListener(Drusk instance, NamespacedKey key) {
        this.instance = instance;
        this.key = key;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ItemStack inHand = event.getItemInHand();
        if (!inHand.hasItemMeta()) {
            return;
        }
        PersistentDataContainer container = inHand.getItemMeta().getPersistentDataContainer();
        if (container.has(key)) {
            String data = container.get(key, PersistentDataType.STRING);
            if (data == null) {
                return;
            }
            if (data.equals("end_portal")) {
                setBlock(event.getBlockPlaced().getLocation(), Material.END_PORTAL);
            }
            if (data.equals("nether_portal_x")) {
                setBlock(event.getBlockPlaced().getLocation(), Material.NETHER_PORTAL, Axis.X);
            }
            if (data.equals("nether_portal_z")) {
                setBlock(event.getBlockPlaced().getLocation(), Material.NETHER_PORTAL, Axis.Z);
            }
            if (data.equals("lit_furnace")) {
                Furnace furnace = (Furnace) event.getBlockPlaced().getState();
                BlockData blockData = event.getBlock().getBlockData();
                ((Lightable) blockData).setLit(true);
                furnace.setBlockData(blockData);
                furnace.update(true, false);
            }
            if (data.equals("lit_smoker")) {
                Smoker smoker = (Smoker) event.getBlockPlaced().getState();
                BlockData blockData = event.getBlock().getBlockData();
                ((Lightable) blockData).setLit(true);
                smoker.setBlockData(blockData);
                smoker.update(true, false);
            }
            if (data.equals("unlit_campfire")) {
                Campfire campfire = (Campfire) event.getBlockPlaced().getState();
                BlockData blockData = event.getBlock().getBlockData();
                ((Lightable) blockData).setLit(false);
                campfire.setBlockData(blockData);
                campfire.update(true, false);
            }
            if (data.equals("snowy_grass")) {
                Block block = event.getBlock();
                BlockData blockData = event.getBlock().getBlockData();
                ((Snowable) blockData).setSnowy(true);
                block.setBlockData(blockData);
            }
            if (data.equals("end_gateway")) {
                Block block = event.getBlock();
                block.setType(Material.END_GATEWAY);
            }
            if (data.equals("open_trapdoor")) {
                Block block = event.getBlock();
                Openable openable = (Openable) block.getBlockData();
                openable.setOpen(true);
                block.setBlockData(openable);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void itemClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        ItemStack itemStack = event.getItem();
        if (itemStack == null) {
            return;
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return;
        }
        int heldSlot = event.getPlayer().getInventory().getHeldItemSlot();
        // Light Block - Editor
        if (action.equals(Action.RIGHT_CLICK_AIR) && itemStack.getType().equals(Material.LIGHT)) {
            Menu menu = new Menu(MenuRowSize.TWO, "&3Set Light Amount").clickToClose(true);
            for (int i = 1; i < 16; i++) {
                int finalI = i;
                ItemStack lightItem = new ItemStack(Material.LIGHT);
                BlockDataMeta blockDataMeta = (BlockDataMeta) lightItem.getItemMeta();
                BlockData blockData = lightItem.getType().createBlockData();
                ((Light) blockData).setLevel(i);
                blockDataMeta.setBlockData(blockData);
                lightItem.setItemMeta(blockDataMeta);

                MenuButton item = new MenuButton(lightItem)
                        .name("&d&lLevel " + i)
                        .addLore("&7Edit the light level of your current light block.");
                item.leftClick(e -> {
                    if (e.getCurrentItem() == null) {
                        return;
                    }
                    event.getPlayer().getInventory().setItem(heldSlot, item.getCleanItemStack());
                    TextUtils.send(event.getPlayer(), "<gray>Set light level to <dark_aqua><level></dark_aqua></gray>",
                            Placeholder.unparsed("level", String.valueOf(finalI)));
                });
                menu.addButton(item);
            }
            instance.getMenuManager().open(menu, event.getPlayer());
        }

        // Requires data
        PersistentDataContainer container = itemMeta.getPersistentDataContainer();
        if (!container.has(key)) {
            return;
        }
        String data = container.get(key, PersistentDataType.STRING);
        if (data == null) {
            return;
        }

        // Customizable Trapdoor Editor
        if (action.equals(Action.RIGHT_CLICK_AIR) && getTrapdoors().contains(itemStack.getType()) && data.equals("open_trapdoor")) {
            List<Material> trapdoors = getTrapdoors();
            Menu menu = new Menu(MenuRowSize.getMenuSizeForItems(Math.max(27, trapdoors.size())), "&3Customize Trapdoor").clickToClose(true);
            trapdoors.forEach(td -> {
                MenuButton item = new MenuButton(td).addLore("&7Customizable trapdoor (Right-Click)").leftClick(e -> {
                    if (e.getCurrentItem() == null) {
                        return;
                    }
                    event.getPlayer().getInventory().setItem(heldSlot, itemStack.withType(td));
                    TextUtils.send(event.getPlayer(), "<gray>Set trapdoor type to <dark_aqua><type></dark_aqua></gray>",
                            Placeholder.unparsed("type", td.name()));
                });
                menu.addButton(item);
            });
            instance.getMenuManager().open(menu, event.getPlayer());
        }

        // Arctic Fox - Spawn
        if (action.equals(Action.RIGHT_CLICK_BLOCK) && !event.isCancelled() && itemStack.getType().equals(Material.FOX_SPAWN_EGG)) {
            if (data.equals("fox_snow")) {
                event.setCancelled(true); // Prevent a regular fox from being spawned
                Location location = event.getInteractionPoint();
                if (location == null && event.getClickedBlock() != null) {
                    location = event.getClickedBlock().getRelative(event.getBlockFace()).getLocation().toCenterLocation();
                }
                if (location == null || location.getWorld() == null) {
                    return;
                }
                location.getWorld().spawn(location, Fox.class, CreatureSpawnEvent.SpawnReason.CUSTOM, fox -> {
                    fox.setFoxType(Fox.Type.SNOW);
                    fox.customName(null); // Remove custom name (otherwise it will be the same as the spawn egg)
                });
            }
        }
    }

    public List<Material> getTrapdoors() {
        return Tag.TRAPDOORS.getValues().stream().toList();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityPlace(HangingPlaceEvent event) {
        ItemStack itemStack = event.getItemStack();
        if (itemStack == null) {
            return;
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return;
        }
        PersistentDataContainer container = itemMeta.getPersistentDataContainer();
        if (container.has(key)) {
            String data = container.get(key, PersistentDataType.STRING);
            if (data == null) {
                return;
            }
            if (data.equals("glow") && (event.getEntity().getType().equals(EntityType.ITEM_FRAME) || event.getEntity().getType().equals(EntityType.GLOW_ITEM_FRAME))) {
                ItemFrame itemFrame = (ItemFrame) event.getEntity();
                itemFrame.setVisible(false);
            }
        }
    }

    private void setBlock(Location location, Material material, Axis axis) {
        Orientable orientable = (Orientable) material.createBlockData();
        orientable.setAxis(axis);
        location.getWorld().setBlockData(location, orientable);
    }

    private void setBlock(Location location, Material material) {
        location.getWorld().setBlockData(location, material.createBlockData());
    }
}