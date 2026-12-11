package cloud.apocalipse.launcher.games.zomboid.config;

import java.util.List;
import java.util.Set;

public record ZomboidLaunchMode(String id, String displayName, ZomboidLaunchModeProperties properties) {
    private static final String STANDARD_ID = "standard";
    private static final ZomboidWorkshopItem PEER_PROTOCOL =
            new ZomboidWorkshopItem("3847446314", "apocalipsebr_peer_to_peer_protocol", true);

    public static final ZomboidLaunchMode STANDARD = new ZomboidLaunchMode(STANDARD_ID, "Padrão",
            new ZomboidLaunchModeProperties(Set.of(),
                    List.of("ZombieBuddy", "APOCALISEBR_PACK", PEER_PROTOCOL.modId()),
                    List.of(new ZomboidWorkshopItem("3619862853", "ZombieBuddy", false), PEER_PROTOCOL)));

    public boolean isStandard() {
        return STANDARD_ID.equals(id);
    }

    public boolean allowsOptimization(ZomboidOptimization optimization) {
        return optimization.availableOnClient() && !properties.disabledOptimizations().contains(optimization);
    }
}
