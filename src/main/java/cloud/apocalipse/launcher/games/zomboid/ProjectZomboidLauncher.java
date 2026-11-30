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
    private static final String STEAM_VM_ARGUMENT = "-Dzomboid.steam=1";
    private static final String PEER_PROTOCOL_MOD = "apocalipsebr_peer_to_peer_protocol";
    private static final String PEER_PROTOCOL_WORKSHOP_MODS = "../../workshop/content/108600/3847446314/mods";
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
        this.steamRunning = steamRunning;
    }

    public record Launch(Process process, Optional<Path> consoleLog) {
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

    public Launch launch(Path directory, ZomboidLaunchMode mode, Set<ZomboidOptimization> optimizations,
                         Consumer<AgentReleaseCache.Progress> progress, Consumer<WorkshopProgress> workshopProgress)
            throws IOException, InterruptedException {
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
        ProcessBuilder builder = new ProcessBuilder(
                agentCommand(java, gameJar, agents, heap, mode, optimizations, workshopJavaApprovals))
                .directory(workingDirectory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(consoleLog.toFile());
        // JVM options inherited from the shell could otherwise override the selected agent settings.
        builder.environment().remove("_JAVA_OPTIONS");
        builder.environment().remove("JAVA_TOOL_OPTIONS");
        builder.environment().remove("JDK_JAVA_OPTIONS");
        return new Launch(builder.start(), Optional.of(consoleLog));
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
        List<String> command = new ArrayList<>();
        command.add(java.toString());
        command.addAll(CLIENT_VM_ARGUMENTS);
        command.addAll(heap);
        command.addAll(UNSELECTED_AGENT_FEATURES);
        if (mode != ZomboidLaunchMode.STANDARD) {
            command.add(DISABLE_LUA_TELEMETRY);
        }
        var startupMods = new ArrayList<>(mode.properties().carriedMods());
        Path peerProtocol = gameJar.resolveSibling(PEER_PROTOCOL_WORKSHOP_MODS).normalize().resolve(PEER_PROTOCOL_MOD);
        if (Files.isRegularFile(peerProtocol.resolve("42/mod.info"))) {
            startupMods.add(PEER_PROTOCOL_MOD);
        }
        command.add("-Dapocbr.launcher.mods=" + String.join(",", startupMods));
        command.add("-Dapocbr.launcher.java.approvals=" + String.join(",", workshopJavaApprovals.stream().sorted().toList()));
        for (ZomboidOptimization optimization : ZomboidOptimization.values()) {
            command.add(optimization.vmArgument(mode.allowsOptimization(optimization) && enabled.contains(optimization)));
        }
        for (Path agent : agents) {
            command.add("-javaagent:" + agent.toAbsolutePath());
        }
        command.add("-cp");
        command.add(gameJar.toString());
        command.add("zombie.gameStates.MainScreenState");
        return command;
    }
}
