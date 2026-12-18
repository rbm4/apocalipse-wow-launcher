package cloud.apocalipse.launcher.games.zomboid;

import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchMode;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchModeProperties;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidOptimization;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidWorkshopItem;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class ZomboidProfileClient {
    private static final URI ENDPOINT = URI.create(
            "https://plataforma.apocalipse.cloud/api/v1/public/launcher-profiles");
    private static final Pattern PROFILE_ID = Pattern.compile("[a-z][a-z0-9-]{0,63}");
    private static final Pattern MOD_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
    private static final Pattern LUA_MOD_ID = Pattern.compile("[A-Za-z0-9_\\-][A-Za-z0-9_.\\-]{0,127}");
    private static final Pattern WINDOWS_DEVICE_NAME = Pattern.compile("(?i:CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9])");
    private static final Pattern WORKSHOP_ID = Pattern.compile("[1-9][0-9]{0,19}");
    private static final int MAX_RELEASE_BYTES = 256 * 1024;
    private static final int MAX_LUA_MODS_LENGTH = 16_384;
    private final URI endpoint;

    public ZomboidProfileClient() {
        this(ENDPOINT);
    }

    ZomboidProfileClient(URI endpoint) {
        this.endpoint = endpoint;
    }

    public Release fetch() throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .build();
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new IOException("Launcher profile request returned HTTP " + response.statusCode());
            }
            if (response.body().length > MAX_RELEASE_BYTES) {
                throw new IOException("Launcher profile release exceeds the maximum size.");
            }
            return decode(new String(response.body(), StandardCharsets.UTF_8));
        }
    }

    private static Release decode(String json) throws IOException {
        try {
            var payload = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(json, Payload.class);
            if (payload == null || payload.revision() <= 0 || payload.profiles() == null) {
                throw new IllegalArgumentException("Missing release revision or profiles.");
            }
            Set<String> profileIds = new HashSet<>();
            List<ZomboidLaunchMode> profiles = new ArrayList<>();
            for (var profile : payload.profiles()) {
                var mode = toMode(profile);
                if (!profileIds.add(mode.id())) {
                    throw new IllegalArgumentException("Duplicate profile ID.");
                }
                profiles.add(mode);
            }
            if (profiles.stream().noneMatch(ZomboidLaunchMode::isStandard)) {
                throw new IllegalArgumentException("Missing standard profile.");
            }
            return new Release(payload.revision(), luaModsToWarm(payload.luaModsToWarm()), List.copyOf(profiles));
        } catch (JsonParseException | IllegalArgumentException | NullPointerException failure) {
            throw new IOException("Invalid launcher profile release.", failure);
        }
    }

    private static String luaModsToWarm(JsonElement value) {
        if (value == null || value.isJsonNull()) return "";
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected a semicolon-delimited string for Lua mods to warm.");
        }
        String list = value.getAsString();
        if (list.length() > MAX_LUA_MODS_LENGTH) {
            throw new IllegalArgumentException("Lua mods to warm exceeds the maximum length.");
        }
        List<String> ordered = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (String entry : list.split(";")) {
            String id = entry.strip();
            if (id.isEmpty()) continue;
            if (!LUA_MOD_ID.matcher(id).matches()) {
                throw new IllegalArgumentException("Invalid Lua mod ID to warm.");
            }
            if (ids.add(id)) ordered.add(id);
        }
        return String.join(";", ordered);
    }

    private static ZomboidLaunchMode toMode(Profile profile) {
        if (!PROFILE_ID.matcher(profile.id()).matches() || profile.displayName().isBlank()
                || profile.displayName().length() > 255 || profile.displayName().chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid profile ID or name.");
        }
        var disabled = EnumSet.noneOf(ZomboidOptimization.class);
        for (String optimization : profile.disabledOptimizations()) {
            disabled.add(ZomboidOptimization.valueOf(optimization));
        }
        Set<String> modIds = new HashSet<>();
        Set<String> workshopIds = new HashSet<>();
        List<String> carriedMods = new ArrayList<>();
        List<ZomboidWorkshopItem> workshopItems = new ArrayList<>();
        for (Mod mod : profile.mods()) {
            if (!MOD_ID.matcher(mod.modId()).matches() || WINDOWS_DEVICE_NAME.matcher(mod.modId()).matches()
                    || !modIds.add(mod.modId().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Invalid or duplicate mod ID.");
            }
            boolean requiresJavaJar = Objects.requireNonNull(mod.requiresJavaJar());
            if (mod.workshopId() != null) {
                if (!WORKSHOP_ID.matcher(mod.workshopId()).matches() || !workshopIds.add(mod.workshopId())) {
                    throw new IllegalArgumentException("Invalid or duplicate Workshop ID.");
                }
                workshopItems.add(new ZomboidWorkshopItem(mod.workshopId(), mod.modId(), requiresJavaJar));
            } else if (requiresJavaJar) {
                throw new IllegalArgumentException("Java mod requires a Workshop ID.");
            }
            carriedMods.add(mod.modId());
        }
        return new ZomboidLaunchMode(profile.id(), profile.displayName(),
                new ZomboidLaunchModeProperties(Set.copyOf(disabled), List.copyOf(carriedMods), List.copyOf(workshopItems)));
    }

    public record Release(long revision, String luaModsToWarm, List<ZomboidLaunchMode> profiles) {
        public static final Release BUNDLED = new Release(0, "", List.of(ZomboidLaunchMode.STANDARD));
    }
    private record Payload(long revision, JsonElement luaModsToWarm, List<Profile> profiles) {}
    private record Profile(String id, String displayName, List<String> disabledOptimizations, List<Mod> mods) {}
    private record Mod(String modId, String workshopId, Boolean requiresJavaJar) {}
}
