package me.itsmcb.drusk.features.tools;

import me.itsmcb.drusk.Drusk;
import me.itsmcb.vexelcore.bukkit.api.menu.Menu;
import me.itsmcb.vexelcore.bukkit.api.menu.MenuButton;
import me.itsmcb.vexelcore.bukkit.api.menu.MenuRowSize;
import me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.util.EulerAngle;

public class ArmorStandEditorList implements Listener {

    public static EulerAngle reset = new EulerAngle(0,0,0);

    private Drusk instance;

    public ArmorStandEditorList(Drusk instance) {
        this.instance = instance;
    }

    public static void resetAllPoses(ArmorStand armorStand) {
        armorStand.setHeadPose(reset);
        armorStand.setBodyPose(reset);
        armorStand.setLeftArmPose(reset);
        armorStand.setRightArmPose(reset);
        armorStand.setLeftLegPose(reset);
        armorStand.setRightLegPose(reset);
    }

    @EventHandler
    public void hitArmorStand(EntityDamageByEntityEvent event) {
        if (!(event.getDamager().getType().equals(EntityType.PLAYER) && event.getEntity().getType().equals(EntityType.ARMOR_STAND))) {
            return;
        }
        Player player = ((Player) event.getDamager()).getPlayer();
        ArmorStand armorStand = (ArmorStand) event.getEntity();
        if (player == null) {
            return;
        }
        if (!(player.isSneaking()) || !player.hasPermission("drusk.editor.armorstand")) {
            return;
        }
        ArmorStandEditStartEvent editStartEvent = new ArmorStandEditStartEvent(armorStand, player);
        Bukkit.getPluginManager().callEvent(editStartEvent);
        if (editStartEvent.isCancelled()) {
            return;
        }
        event.setCancelled(true);
        new BukkitMsgBuilder("&aYou selected an armor stand!").send(player);


        Menu editor = new Menu(MenuRowSize.THREE, "Armor Stand Editor")
                .clickToClose(false)
                .addButton(1, new MenuButton(Material.SMOOTH_STONE_SLAB).name("&aPlate").leftClick(e -> {
                    armorStand.setBasePlate(!armorStand.hasBasePlate());
                }))
                .addButton(2, new MenuButton(Material.BONE).name("&aSize").leftClick(e -> {
                    armorStand.setSmall(!armorStand.isSmall());
                }))
                .addButton(3, new MenuButton(Material.BONE).name("&aArms").leftClick(e -> {
                    armorStand.setArms(!armorStand.hasArms());
                }))
                .addButton(4, new MenuButton(Material.SPIDER_EYE).name("&aVisible").leftClick(e -> {
                    armorStand.setVisible(!armorStand.isVisible());
                }))
                .addButton(5, new MenuButton(Material.FEATHER).name("&aGravity").leftClick(e -> {
                    armorStand.setGravity(!armorStand.hasGravity());
                }))
                .addButton(6, new MenuButton(Material.GLOW_INK_SAC).name("&aGlowing").leftClick(e -> {
                    armorStand.setGlowing(!armorStand.isGlowing());
                }))
                .addButton(7, new MenuButton(Material.NAME_TAG).name("&aShow Name").leftClick(e -> {
                    armorStand.setCustomNameVisible(!armorStand.isCustomNameVisible());
                }))
                .addButton(10, new MenuButton(Material.LEATHER_HELMET).name("&aHead Pose").leftClick(e -> {
                    instance.getMenuManager().open(createPoseEditor(armorStand, PosePart.HEAD), player);
                }))
                .addButton(11, new MenuButton(Material.LEATHER_CHESTPLATE).name("&aBody Pose").leftClick(e -> {
                    instance.getMenuManager().open(createPoseEditor(armorStand, PosePart.BODY), player);
                }))
                .addButton(12, new MenuButton(Material.STICK).name("&aLeft Arm Pose").leftClick(e -> {
                    instance.getMenuManager().open(createPoseEditor(armorStand, PosePart.LEFT_ARM), player);
                }))
                .addButton(13, new MenuButton(Material.STICK).name("&aRight Arm Pose").leftClick(e -> {
                    instance.getMenuManager().open(createPoseEditor(armorStand, PosePart.RIGHT_ARM), player);
                }))
                .addButton(14, new MenuButton(Material.LEATHER_LEGGINGS).name("&aLeft Leg Pose").leftClick(e -> {
                    instance.getMenuManager().open(createPoseEditor(armorStand, PosePart.LEFT_LEG), player);
                }))
                .addButton(15, new MenuButton(Material.LEATHER_LEGGINGS).name("&aRight Leg Pose").leftClick(e -> {
                    instance.getMenuManager().open(createPoseEditor(armorStand, PosePart.RIGHT_LEG), player);
                }))
                .addButton(16, new MenuButton(Material.CLOCK).name("&aReset Whole Body Pose").leftClick(e -> {
                    resetAllPoses(armorStand);
                }))
                .addButton(22, new MenuButton(Material.RED_CONCRETE).name("&cRemove").addLore("&cIt can't be brought back once removed!").leftClick(e -> {
                    armorStand.remove();
                    player.closeInventory();
                }));
        instance.getMenuManager().open(editor, player);
    }

    public enum PosePart {
        HEAD("Head"),
        BODY("Body"),
        LEFT_ARM("Left Arm"),
        RIGHT_ARM("Right Arm"),
        LEFT_LEG("Left Leg"),
        RIGHT_LEG("Right Leg");

        private String posePart;

        PosePart(String posePart) {
            this.posePart = posePart;
        }

        public String getPosePart() {
            return posePart;
        }

        @Override
        public String toString() {
            return String.valueOf(getPosePart());
        }
    }

    private Menu createPoseEditor(ArmorStand armorStand, PosePart pose) {
        Menu editor = new Menu(InventoryType.DISPENSER, pose.getPosePart()+" Pose Editor")
                .clickToClose(false)
                .addButton(0, new MenuButton(Material.GREEN_WOOL).name("&e&lAdd X").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(armorStand.getHeadPose().add(0.25,0,0));
                        case BODY -> armorStand.setBodyPose(armorStand.getBodyPose().add(0.25,0,0));
                        case LEFT_ARM -> armorStand.setLeftArmPose(armorStand.getLeftArmPose().add(0.25,0,0));
                        case RIGHT_ARM -> armorStand.setRightArmPose(armorStand.getRightArmPose().add(0.25,0,0));
                        case LEFT_LEG -> armorStand.setLeftLegPose(armorStand.getLeftLegPose().add(0.25,0,0));
                        case RIGHT_LEG -> armorStand.setRightLegPose(armorStand.getRightLegPose().add(0.25,0,0));
                    }
                }))
                .addButton(3, new MenuButton(Material.RED_WOOL).name("&e&lRemove X").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(armorStand.getHeadPose().add(-0.25,0,0));
                        case BODY -> armorStand.setBodyPose(armorStand.getBodyPose().add(-0.25,0,0));
                        case LEFT_ARM -> armorStand.setLeftArmPose(armorStand.getLeftArmPose().add(-0.25,0,0));
                        case RIGHT_ARM -> armorStand.setRightArmPose(armorStand.getRightArmPose().add(-0.25,0,0));
                        case LEFT_LEG -> armorStand.setLeftLegPose(armorStand.getLeftLegPose().add(-0.25,0,0));
                        case RIGHT_LEG -> armorStand.setRightLegPose(armorStand.getRightLegPose().add(-0.25,0,0));
                    }
                }))
                .addButton(1, new MenuButton(Material.GREEN_WOOL).name("&e&lAdd Y").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(armorStand.getHeadPose().add(0,0.25,0));
                        case BODY -> armorStand.setBodyPose(armorStand.getBodyPose().add(0,0.25,0));
                        case LEFT_ARM -> armorStand.setLeftArmPose(armorStand.getLeftArmPose().add(0,0.25,0));
                        case RIGHT_ARM -> armorStand.setRightArmPose(armorStand.getRightArmPose().add(0,0.25,0));
                        case LEFT_LEG -> armorStand.setLeftLegPose(armorStand.getLeftLegPose().add(0,0.25,0));
                        case RIGHT_LEG -> armorStand.setRightLegPose(armorStand.getRightLegPose().add(0,0.25,0));
                    }
                }))
                .addButton(4, new MenuButton(Material.RED_WOOL).name("&e&lRemove Y").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(armorStand.getHeadPose().add(0,-0.25,0));
                        case BODY -> armorStand.setBodyPose(armorStand.getBodyPose().add(0,-0.25,0));
                        case LEFT_ARM -> armorStand.setLeftArmPose(armorStand.getLeftArmPose().add(0,-0.25,0));
                        case RIGHT_ARM -> armorStand.setRightArmPose(armorStand.getRightArmPose().add(0,-0.25,0));
                        case LEFT_LEG -> armorStand.setLeftLegPose(armorStand.getLeftLegPose().add(0,-0.25,0));
                        case RIGHT_LEG -> armorStand.setRightLegPose(armorStand.getRightLegPose().add(0,-0.25,0));
                    }
                }))
                .addButton(2, new MenuButton(Material.GREEN_WOOL).name("&e&lAdd Z").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(armorStand.getHeadPose().add(0,0,0.25));
                        case BODY -> armorStand.setBodyPose(armorStand.getBodyPose().add(0,0,0.25));
                        case LEFT_ARM -> armorStand.setLeftArmPose(armorStand.getLeftArmPose().add(0,0,0.25));
                        case RIGHT_ARM -> armorStand.setRightArmPose(armorStand.getRightArmPose().add(0,0,0.25));
                        case LEFT_LEG -> armorStand.setLeftLegPose(armorStand.getLeftLegPose().add(0,0,0.25));
                        case RIGHT_LEG -> armorStand.setRightLegPose(armorStand.getRightLegPose().add(0,0,0.25));
                    }
                }))
                .addButton(5, new MenuButton(Material.RED_WOOL).name("&e&lRemove Z").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(armorStand.getHeadPose().add(0,0,-0.25));
                        case BODY -> armorStand.setBodyPose(armorStand.getBodyPose().add(0,0,-0.25));
                        case LEFT_ARM -> armorStand.setLeftArmPose(armorStand.getLeftArmPose().add(0,0,-0.25));
                        case RIGHT_ARM -> armorStand.setRightArmPose(armorStand.getRightArmPose().add(0,0,-0.25));
                        case LEFT_LEG -> armorStand.setLeftLegPose(armorStand.getLeftLegPose().add(0,0,-0.25));
                        case RIGHT_LEG -> armorStand.setRightLegPose(armorStand.getRightLegPose().add(0,0,-0.25));
                    }
                }))
                .addButton(7, new MenuButton(Material.CLOCK).name("&e&lReset "+pose.posePart+" Pose").leftClick(e -> {
                    switch (pose) {
                        case HEAD -> armorStand.setHeadPose(reset);
                        case BODY -> armorStand.setBodyPose(reset);
                        case LEFT_ARM -> armorStand.setLeftArmPose(reset);
                        case RIGHT_ARM -> armorStand.setRightArmPose(reset);
                        case LEFT_LEG -> armorStand.setLeftLegPose(reset);
                        case RIGHT_LEG -> armorStand.setRightLegPose(reset);
                    }
                }));
        return editor;
    }
}