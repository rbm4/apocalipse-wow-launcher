package cloud.apocalipse.launcher.games.zomboid;

import cloud.apocalipse.launcher.games.zomboid.config.ZomboidJvmSettings;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidLaunchMode;
import cloud.apocalipse.launcher.games.zomboid.config.ZomboidOptimization;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class ProjectZomboidLauncher {
    private static final String GAME_MAIN_CLASS = "zombie.gameStates.MainScreenState";
    private static final String STEAM_VM_ARGUMENT = "-Dzomboid.steam=1";
    private static final String DISABLE_LUA = "-Dapocbr.lua.enabled=false";
    private static final String DISABLE_LUA_TELEMETRY = "-Dapocbr.telemetry.lua.enabled=false";

    private static final List<String> CLIENT_VM_ARGUMENTS = List.of(
            "-Djava.awt.headless=true",
            "--enable-native-access=ALL-UNNAMED",
            "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
            STEAM_VM_ARGUMENT,
            "-Dzomboid.znetlog=1",
            "-Djava.library.path=win64/;.",
            "-XX:-CreateCoredumpOnCrash",
            "-XX:-OmitStackTraceInFastThrow");

    private static final List<String> UNSELECTED_AGENT_FEATURES = List.of(
            "-Dapocbr.postgres.enabled=false",
            DISABLE_LUA,
            "-Dapocbr.npc.enabled=false",
            "-Dapocbr.restart.enabled=false",
            "-Dapocbr.networkDiagnostics.enabled=false",
            "-Dapocbr.hotfixes.xmlCaseInsensitive.enabled=false",
            "-Dapocbr.hotfixes.optionalAnimationFolders.enabled=false",
            "-Dapocbr.hotfixes.assetLogs.enabled=false");

    private final AgentReleaseCache agentCache;
    private final AgentReleaseCache zombieBuddyCache;
    private final ViewpointWorkshop viewpointWorkshop;
    private final Path consoleLog;
    private final Path telemetrySummary;
    private final BooleanSupplier steamRunning;

    public ProjectZomboidLauncher(Path appDataDirectory, AgentReleaseCache agentCache,
                                  AgentReleaseCache zombieBuddyCache) {
        this(appDataDirectory, agentCache, zombieBuddyCache,
                new ViewpointWorkshop(Path.of(System.getProperty("user.home"), "Zomboid"),
                        new SteamWorkshopDownloader(appDataDirectory.resolve("steamcmd"))::download),
                ProjectZomboidLauncher::isSteamRunning);
    }

    ProjectZomboidLauncher(Path appDataDirectory, AgentReleaseCache agentCache,
                           AgentReleaseCache zombieBuddyCache, ViewpointWorkshop viewpointWorkshop,
                           BooleanSupplier steamRunning) {
        this.agentCache = agentCache;
        this.zombieBuddyCache = zombieBuddyCache;
        this.viewpointWorkshop = viewpointWorkshop;
        this.consoleLog = appDataDirectory.resolve("project-zomboid-console.log");
        this.telemetrySummary = appDataDirectory.resolve("project-zomboid-frame-telemetry.json");
        this.steamRunning = steamRunning;
    }

    public record Launch(Process process, Optional<Path> consoleLog, Optional<Path> telemetrySummary) {
    }

    public record LocalClient(Path directory, Path agent) {
    }

    public record WorkshopProgress(Status status, String modName, int position, int total) {
        public enum Status { PREPARING, CHECKING, VERIFIED, STAGING }
    }

    public static final class SteamNotRunningException extends IOException {
        private SteamNotRunningException() {
            super("The Steam client must be running to launch Project Zomboid with Java agents.");
        }
    }

    public static Optional<Path> findExecutable(Path directory) {
        Path executable64 = directory.resolve("ProjectZomboid64.exe");
        if (Files.isRegularFile(executable64)) {
            return Optional.of(executable64);
        }
        Path executable32 = directory.resolve("ProjectZomboid32.exe");
        return Files.isRegularFile(executable32) ? Optional.of(executable32) : Optional.empty();
    }

    public Launch launchLocal(LocalClient client, Set<ZomboidOptimization> optimizations,
                              boolean collectTelemetry) throws IOException {
        Path workingDirectory = client.directory().toAbsolutePath().normalize();
        Path java = workingDirectory.resolve("jre64/bin/java.exe");
        Path agentJar = client.agent().toAbsolutePath().normalize();
        List<String> gameJars = List.of("projectzomboid.jar",
                "apocbr-lib/postgresql-42.7.14.jar", "apocbr-lib/HikariCP-7.1.0.jar");
        List<Path> requiredFiles = new ArrayList<>(List.of(java, agentJar));
        gameJars.forEach(jar -> requiredFiles.add(workingDirectory.resolve(jar)));
        for (Path file : requiredFiles) {
            if (!Files.isRegularFile(file)) {
                throw new IOException("Local Project Zomboid launch requires " + file);
            }
        }
        Path localLog = consoleLog.resolveSibling("project-zomboid-local-console.log");
        Files.createDirectories(localLog.getParent());
        Optional<Path> summary = prepareTelemetry(collectTelemetry,
                telemetrySummary.resolveSibling("project-zomboid-local-frame-telemetry.json"));
        List<String> command = new ArrayList<>(List.of(
                java.toString(),
                "-Dapocbr.development=true",
                "-javaagent:" + agentJar,
                "-Djava.awt.headless=true",
                "--enable-native-access=ALL-UNNAMED",
                "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
                "-Xmx8g",
                STEAM_VM_ARGUMENT,
                "-Dzomboid.znetlog=1",
                "-Djava.library.path=win64/;.",
                "-XX:-CreateCoredumpOnCrash",
                "-XX:-OmitStackTraceInFastThrow",
                "-XX:+UseZGC",
                "-Doshi.util.wmi.timeout=5000"));
        addTelemetryArguments(command, summary);
        for (ZomboidOptimization optimization : ZomboidOptimization.values()) {
            if (optimization.availableOnClient()) {
                command.add(optimization.vmArgument(optimizations.contains(optimization)));
            }
        }
        command.addAll(List.of("-cp", ".;" + String.join(";", gameJars), GAME_MAIN_CLASS));
        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(workingDirectory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(localLog.toFile());
        builder.environment().put("_JAVA_OPTIONS", "");
        return new Launch(builder.start(), Optional.of(localLog), summary);
    }

    public Launch launch(Path directory, ZomboidLaunchMode mode, Set<ZomboidOptimization> optimizations,
                         Consumer<AgentReleaseCache.Progress> progress, Consumer<WorkshopProgress> workshopProgress)
            throws IOException, InterruptedException {
        return launch(directory, mode, optimizations, "", false, progress, workshopProgress);
    }

    public Launch launch(Path directory, ZomboidLaunchMode mode, Set<ZomboidOptimization> optimizations,
                         String luaModsToWarm, boolean collectTelemetry, Consumer<AgentReleaseCache.Progress> progress,
                         Consumer<WorkshopProgress> workshopProgress) throws IOException, InterruptedException {
        Path workingDirectory = directory.toAbsolutePath().normalize();
        findExecutable(workingDirectory).orElseThrow(
                () -> new IOException("Project Zomboid executable was not found in " + workingDirectory));
        if (!steamRunning.getAsBoolean()) {
            throw new SteamNotRunningException();
        }
        Path java = workingDirectory.resolve("jre64/bin/javaw.exe");
        Path gameJar = workingDirectory.resolve("projectzomboid.jar");
        if (!Files.isRegularFile(java) || !Files.isRegularFile(gameJar)) {
            throw new IOException("Java agents require the Build 42 game JAR and bundled 64-bit Java runtime.");
        }
        List<String> heap = new ZomboidJvmSettings(workingDirectory).heapArguments();
        Path agent = agentCache.resolve(progress);
        // Install ApocBR transformers before ZombieBuddy preloads game classes.
        List<Path> agents = List.of(agent, zombieBuddyCache.resolve(progress));
        Set<String> workshopJavaApprovals = viewpointWorkshop.synchronize(workshopProgress, mode);
        Optional<Path> summary = prepareTelemetry(collectTelemetry, telemetrySummary);
        ProcessBuilder builder = new ProcessBuilder(
                agentCommand(java, gameJar, agents, heap, mode, optimizations, workshopJavaApprovals, summary, luaModsToWarm))
                .directory(workingDirectory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(consoleLog.toFile());
        // JVM options inherited from the shell could otherwise override the selected agent settings.
        builder.environment().remove("_JAVA_OPTIONS");
        builder.environment().remove("JAVA_TOOL_OPTIONS");
        builder.environment().remove("JDK_JAVA_OPTIONS");
        return new Launch(builder.start(), Optional.of(consoleLog), summary);
    }

    private static Optional<Path> prepareTelemetry(boolean collectTelemetry, Path path) throws IOException {
        if (!collectTelemetry) {
            return Optional.empty();
        }
        Path destination = path.toAbsolutePath();
        Files.deleteIfExists(destination);
        return Optional.of(destination);
    }

    private static void addTelemetryArguments(List<String> command, Optional<Path> summary) {
        summary.ifPresent(path -> {
            command.add("-Dapocbr.clientTelemetry.enabled=true");
            command.add("-Dapocbr.clientTelemetry.path=" + path.toAbsolutePath());
        });
    }

    private static boolean isSteamRunning() {
        try (var processes = ProcessHandle.allProcesses()) {
            return processes.flatMap(process -> process.info().command().stream())
                    .map(command -> Path.of(command).getFileName())
                    .anyMatch(name -> name != null && "steam.exe".equalsIgnoreCase(name.toString()));
        }
    }

    static List<String> agentCommand(Path java, Path gameJar, List<Path> agents, List<String> heap,
                                     ZomboidLaunchMode mode, Set<ZomboidOptimization> enabled,
                                     Set<String> workshopJavaApprovals) {
        return agentCommand(java, gameJar, agents, heap, mode, enabled, workshopJavaApprovals, Optional.empty());
    }

    static List<String> agentCommand(Path java, Path gameJar, List<Path> agents, List<String> heap,
                                     ZomboidLaunchMode mode, Set<ZomboidOptimization> enabled,
                                     Set<String> workshopJavaApprovals, Optional<Path> telemetrySummary) {
        return agentCommand(java, gameJar, agents, heap, mode, enabled, workshopJavaApprovals, telemetrySummary, "");
    }

    static List<String> agentCommand(Path java, Path gameJar, List<Path> agents, List<String> heap,
                                     ZomboidLaunchMode mode, Set<ZomboidOptimization> enabled,
                                     Set<String> workshopJavaApprovals, Optional<Path> telemetrySummary,
                                     String luaModsToWarm) {
        List<String> command = new ArrayList<>();
        command.add(java.toString());
        command.addAll(CLIENT_VM_ARGUMENTS);
        command.addAll(heap);
        command.addAll(UNSELECTED_AGENT_FEATURES);
        addTelemetryArguments(command, telemetrySummary);
        if (!mode.isStandard()) {
            command.add(DISABLE_LUA_TELEMETRY);
        }
        command.add("-Dapocbr.launcher.mods=" + String.join(",", mode.properties().carriedMods()));
        if (!luaModsToWarm.isEmpty()) {
            command.add("-Dapocbr.experimental.asyncLuaPreparation.modsToWarm=" + luaModsToWarm);
        }
        command.add("-Dapocbr.launcher.java.approvals=" + String.join(",", workshopJavaApprovals.stream().sorted().toList()));
        for (ZomboidOptimization optimization : ZomboidOptimization.values()) {
            command.add(optimization.vmArgument(mode.allowsOptimization(optimization) && enabled.contains(optimization)));
        }
        for (Path agent : agents) {
            command.add("-javaagent:" + agent.toAbsolutePath());
        }
        command.add("-cp");
        command.add(gameJar.toString());
        command.add(GAME_MAIN_CLASS);
        return command;
    }
}
