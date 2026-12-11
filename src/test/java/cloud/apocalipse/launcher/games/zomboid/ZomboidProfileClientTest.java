package cloud.apocalipse.launcher.games.zomboid;

import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchMode;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidOptimization;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidWorkshopItem;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZomboidProfileClientTest {
    private static final String RELEASE = """
            {"revision":7,"profiles":[
              {"id":"standard","displayName":"Padrão","disabledOptimizations":[],"mods":[]},
              {"id":"custom","displayName":"Perfil Novo","disabledOptimizations":["CLIENT_CHUNK_MAP"],"mods":[
                {"modId":"LocalPack","workshopId":null,"requiresJavaJar":false},
                {"modId":"JavaMod","workshopId":"123456","requiresJavaJar":true}
              ]}
            ]}
            """;

    @Test
    void usesTheFetchedProfilesForModsAndCompatibilityAtLaunch() throws Exception {
        var release = fetch(200, RELEASE);
        assertEquals(7, release.revision());
        var standard = release.profiles().getFirst();
        assertTrue(standard.isStandard());
        assertTrue(standard.properties().carriedMods().isEmpty());
        assertFalse(ZomboidLaunchMode.STANDARD.properties().carriedMods().isEmpty());

        var custom = release.profiles().getLast();
        assertEquals("Perfil Novo", custom.displayName());
        assertEquals(List.of("LocalPack", "JavaMod"), custom.properties().carriedMods());
        assertEquals(List.of(new ZomboidWorkshopItem("123456", "JavaMod", true)),
                custom.properties().carriedWorkshopItems());
        assertFalse(custom.allowsOptimization(ZomboidOptimization.CLIENT_CHUNK_MAP));
        var command = ProjectZomboidLauncher.agentCommand(Path.of("javaw.exe"), Path.of("projectzomboid.jar"),
                List.of(), List.of(), custom, Set.of(), Set.of());
        assertTrue(command.contains("-Dapocbr.launcher.mods=LocalPack,JavaMod"));
    }

    @Test
    void rejectsUnavailableOrInvalidReleasesBeforeReplacingTheDefault() {
        assertThrows(IOException.class, () -> fetch(404, ""));
        assertThrows(IOException.class, () -> fetch(200, "invalid json"));
        assertThrows(IOException.class, () -> fetch(200, RELEASE.replace("standard", "other")));
        assertThrows(IOException.class, () -> fetch(200, RELEASE.replace("custom", "standard")));
        assertThrows(IOException.class, () -> fetch(200, RELEASE.replace("JavaMod", "../outside")));
        assertThrows(IOException.class, () -> fetch(200, RELEASE.replace("123456", "invalid")));
        assertThrows(IOException.class, () -> fetch(200, RELEASE.replace("CLIENT_CHUNK_MAP", "UNKNOWN")));
    }

    private static ZomboidProfileClient.Release fetch(int status, String json) throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/public/launcher-profiles", exchange -> {
            try (exchange) {
                byte[] body = json.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1/public/launcher-profiles");
            return new ZomboidProfileClient(uri).fetch();
        } finally {
            server.stop(0);
        }
    }
}
