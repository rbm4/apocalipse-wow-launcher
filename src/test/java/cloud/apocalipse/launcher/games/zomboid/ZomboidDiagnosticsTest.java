package cloud.apocalipse.launcher.games.zomboid;

import cloud.apocalipse.launcher.games.zomboid.config.ProjectZomboidConfig;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ZomboidDiagnosticsTest {
    @TempDir Path directory;

    @Test void logShowsRecentUtf8OutputAcrossAppendAndTruncation() throws IOException {
        Path log = directory.resolve("process.log");
        Files.writeString(log, "old\n".repeat(40_000) + "Iniciando…\n");
        assertTrue(ZomboidDiagnostics.logTail(log).endsWith("Iniciando…\n"));
        assertTrue(ZomboidDiagnostics.logTail(log).length() <= 128 * 1024);
        Files.writeString(log, "Pronto!\n", StandardOpenOption.APPEND);
        assertTrue(ZomboidDiagnostics.logTail(log).endsWith("Iniciando…\nPronto!\n"));
        Files.writeString(log, "Novo processo\n");
        assertEquals("Novo processo\n", ZomboidDiagnostics.logTail(log));
        Files.writeString(log, "é".repeat(100_000) + "\n");
        String longLineTail = ZomboidDiagnostics.logTail(log);
        assertTrue(longLineTail.startsWith("é"));
        assertTrue(longLineTail.endsWith("é\n"));
    }

    @Test void readsAgentStatisticsAndRejectsUnsupportedData() throws IOException {
        Path path = directory.resolve("summary.json");
        Files.writeString(path, """
                {"schemaVersion":1,"frames":10,"totalNanos":100000000,"maxNanos":55000000,
                "slowFrames":1,"cadenceNanos":150000000,"cadenceSamples":9}
                """);
        var summary = ZomboidDiagnostics.frameSummary(path).orElseThrow();
        assertEquals(10.0, summary.meanFrameMillis());
        assertEquals(55.0, summary.maxFrameMillis());
        assertEquals(60.0, summary.averageFrameStepRate());
        assertEquals(1, summary.slowFrames());
        Files.writeString(path, "{\"schemaVersion\":2}");
        assertThrows(IOException.class, () -> ZomboidDiagnostics.frameSummary(path));
    }

    @Test void collectionIsOptInAndPassesTheLocalPathAsOneJvmArgument() throws IOException {
        var config = new ProjectZomboidConfig(directory);
        assertFalse(config.clientTelemetryEnabled());
        config.saveClientTelemetry(true);
        assertTrue(new ProjectZomboidConfig(directory).clientTelemetryEnabled());
        Path output = directory.resolve("directory with spaces").resolve("summary.json");
        var enabled = ProjectZomboidLauncher.agentCommand(Path.of("javaw"), Path.of("game.jar"),
                List.of(), List.of(), ZomboidLaunchMode.STANDARD, Set.of(), Set.of(), Optional.of(output));
        assertTrue(enabled.contains("-Dapocbr.clientTelemetry.enabled=true"));
        assertTrue(enabled.contains("-Dapocbr.clientTelemetry.path=" + output));
        var disabled = ProjectZomboidLauncher.agentCommand(Path.of("javaw"), Path.of("game.jar"),
                List.of(), List.of(), ZomboidLaunchMode.STANDARD, Set.of(), Set.of());
        assertFalse(disabled.stream().anyMatch(argument -> argument.contains("apocbr.clientTelemetry.")));
    }
}
