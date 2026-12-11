package cloud.apocalipse.launcher.games.zomboid;

import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchMode;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchModeProperties;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidOptimization;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidWorkshopItem;

import java.util.List;
import java.util.Set;

final class ZomboidLaunchModes {
    static final ZomboidLaunchMode STANDARD = ZomboidLaunchMode.STANDARD;
    static final ZomboidLaunchMode VIEWPOINT = mode("viewpoint", "Viewpoint",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "PZVoxelStudioViewpoint",
                    peerProtocol().modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    peerProtocol()));
    static final ZomboidLaunchMode VIEWPOINT_VISIBLE_LOOT = mode("viewpoint-visible-loot", "Viewpoint Visible Loot",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot", "PZVoxelStudioViewpoint",
                    peerProtocol().modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    peerProtocol()));
    static final ZomboidLaunchMode VIEWPOINT_RIGHT_CLICK = mode("viewpoint-right-click", "Viewpoint Visible Loot + Right Click Fix",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot",
                    "ViewpointRightClick", "PZVoxelStudioViewpoint", peerProtocol().modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3819018807", "ViewpointRightClick", false),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    peerProtocol()));
    static final ZomboidLaunchMode VIEWPOINT_TREE_FLICKER_PATCH = mode("viewpoint-tree-flicker-patch", "Viewpoint + Tree Flicker Patch",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot",
                    "ViewpointRightClick", "ViewpointDisableIsometricUpkeep", "PZVoxelStudioViewpoint",
                    peerProtocol().modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3819018807", "ViewpointRightClick", false),
                    new ZomboidWorkshopItem("3842290180", "ViewpointDisableIsometricUpkeep", true),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    peerProtocol()));
    static final ZomboidLaunchMode VIEWPOINT_IMMERSIVE_DRIVING = mode("viewpoint-immersive-driving", "Viewpoint + Immersive Driving",
            Set.of(ZomboidOptimization.CHARACTER_STATS, ZomboidOptimization.LUA_DISPATCH),
            List.of("ZombieBuddy", "APOCALISEBR_PACK", "Viewpoint", "ViewpointVisibleLoot",
                    "ViewpointRightClick", "ViewpointDisableIsometricUpkeep", "ImmersiveDriving",
                    "PZVoxelStudioViewpoint", peerProtocol().modId()),
            List.of(
                    new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false),
                    new ZomboidWorkshopItem("3809306528", "Viewpoint", true),
                    new ZomboidWorkshopItem("3818189653", "ViewpointVisibleLoot", false),
                    new ZomboidWorkshopItem("3819018807", "ViewpointRightClick", false),
                    new ZomboidWorkshopItem("3842290180", "ViewpointDisableIsometricUpkeep", true),
                    new ZomboidWorkshopItem("3817413313", "ImmersiveDriving", true),
                    new ZomboidWorkshopItem("3810302175", "PZVoxelStudioViewpoint", false),
                    peerProtocol()));

    private static ZomboidWorkshopItem peerProtocol() {
        return new ZomboidWorkshopItem("3847446314", "apocalipsebr_peer_to_peer_protocol", true);
    }

    static final List<ZomboidLaunchMode> ALL = List.of(STANDARD, VIEWPOINT, VIEWPOINT_VISIBLE_LOOT,
            VIEWPOINT_RIGHT_CLICK, VIEWPOINT_TREE_FLICKER_PATCH, VIEWPOINT_IMMERSIVE_DRIVING);

    private ZomboidLaunchModes() {
    }

    private static ZomboidLaunchMode mode(String id, String displayName, Set<ZomboidOptimization> disabled,
            List<String> mods, List<ZomboidWorkshopItem> items) {
        return new ZomboidLaunchMode(id, displayName, new ZomboidLaunchModeProperties(disabled, mods, items));
    }
}
