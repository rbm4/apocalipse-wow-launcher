package cloud.apocalipse.launcher.games.zomboid.config;

import java.util.List;
import java.util.Set;

public enum ZomboidLaunchMode {
    STANDARD("Project Zomboid",
            Set.of(),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", SharedWorkshop.PEER_PROTOCOL.modId()),
            List.of(new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false), SharedWorkshop.PEER_PROTOCOL)),
    VIEWPOINT("Viewpoint",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "PZVoxelStudioViewpoint",
                    SharedWorkshop.PEER_PROTOCOL.modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    SharedWorkshop.PEER_PROTOCOL)),
    VIEWPOINT_VISIBLE_LOOT("Viewpoint Visible Loot",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot", "PZVoxelStudioViewpoint",
                    SharedWorkshop.PEER_PROTOCOL.modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    SharedWorkshop.PEER_PROTOCOL)),
    VIEWPOINT_RIGHT_CLICK("Viewpoint Visible Loot + Right Click Fix",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot",
                    "ViewpointRightClick", "PZVoxelStudioViewpoint", SharedWorkshop.PEER_PROTOCOL.modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3819018807", "ViewpointRightClick", false),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    SharedWorkshop.PEER_PROTOCOL)),
    VIEWPOINT_TREE_FLICKER_PATCH("Viewpoint + Tree Flicker Patch",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot",
                    "ViewpointRightClick", "ViewpointDisableIsometricUpkeep", "PZVoxelStudioViewpoint",
                    SharedWorkshop.PEER_PROTOCOL.modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3819018807", "ViewpointRightClick", false),
                    new ZomboidWorkshopItem("3842290180", "ViewpointDisableIsometricUpkeep", true),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    SharedWorkshop.PEER_PROTOCOL)),
    VIEWPOINT_IMMERSIVE_DRIVING("Viewpoint + Immersive Driving",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot",
                    "ViewpointRightClick", "ViewpointDisableIsometricUpkeep", "ImmersiveDriving",
                    "PZVoxelStudioViewpoint", SharedWorkshop.PEER_PROTOCOL.modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3819018807", "ViewpointRightClick", false),
                    new ZomboidWorkshopItem("3842290180", "ViewpointDisableIsometricUpkeep", true),
                    new ZomboidWorkshopItem("3817413313", "ImmersiveDriving", true),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    SharedWorkshop.PEER_PROTOCOL));

    private static class SharedWorkshop {
        private static final ZomboidWorkshopItem PEER_PROTOCOL =
                new ZomboidWorkshopItem("3847446314", "apocalipsebr_peer_to_peer_protocol", true);
    }

    private final String displayName;
    private final ZomboidLaunchModeProperties properties;

    ZomboidLaunchMode(String displayName, Set<ZomboidOptimization> disabledOptimizations, List<String> carriedMods,
            List<ZomboidWorkshopItem> carriedWorkshopItems) {
        this.displayName = displayName;
        this.properties = new ZomboidLaunchModeProperties(disabledOptimizations, carriedMods, carriedWorkshopItems);
    }

    public String displayName() {
        return displayName;
    }

    public ZomboidLaunchModeProperties properties() {
        return properties;
    }

    public Set<ZomboidOptimization> disabledOptimizations() {
        return this.properties.disabledOptimizations();
    }

    public boolean allowsOptimization(ZomboidOptimization optimization) {
        return optimization.availableOnClient() && !properties.disabledOptimizations().contains(optimization);
    }
}
