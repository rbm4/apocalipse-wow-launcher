# Project Zomboid integration

In **Opções**, use **Detectar pasta (recomendado)** to find an existing Steam installation. The launcher checks the Windows uninstall entries for Steam app 108600 first. If the registered folder is missing or invalid, it reads the registered Steam installation paths, then uses `steamapps/libraryfolders.vdf` and `appmanifest_108600.acf` to locate the game in the default library or on another drive. Auto-detection accepts a folder containing the Project Zomboid Windows executable.

Steam manages library locations under **Settings → Storage**. [Steam Support](https://help.steampowered.com/en/faqs/view/4bd4-4528-6b2e-8327)

Detection runs in the background and saves the result in `project-zomboid.properties` in the launcher's application data directory. If detection finds no installation or fails, the saved folder is retained and **Escolher pasta** remains available for manual selection.

## Play and server status

The home tab shows the current season (Season 5) and points players to **Opções** to enable the optional Apocalipse BR features. Its status widget uses the same 320 × 200 viewport as the WoW realm status.

**Atualizar e Jogar** becomes available after saving a Project Zomboid installation folder. Each launcher session starts in **Padrão**. The launcher fetches the platform's published profile revision in the background when the window opens. The selector starts with the bundled **Padrão** and switches to the published profiles, including their ordered mod lists, when a valid response arrives. If the service is unavailable or returns invalid data, **Padrão** remains available for that session. All modes use the Build 42 game JAR and bundled 64-bit Java runtime with Steam enabled. The action stays disabled until the game exits.

Use **Ver detalhes** on the home tab to see the timestamped launch log. Launch failures open the log automatically. **Status do Servidor** embeds the TrackyServer widget for **APOCALIPSE [BR]**.

The status WebView uses a stylesheet to display the bundled Zomboid PNG in the widget header because JavaFX fails to render TrackyServer's WebP logo. The stylesheet is scoped to that logo and the widget still fetches live status from TrackyServer.

## Game log and client telemetry

After launch, select the **Log do processo do jogo** path on the home tab to open a separate live log window. It follows the newest output and shows up to the most recent 128 KiB of the process log. The launcher starts reading the file when the window opens and stops when it closes. The viewer refreshes the displayed text only when the log tail changes, preserving the scroll position between updates. The path remains available after the game exits.

Enable **Opções → Gravar telemetria local do jogo** before launching to collect frame statistics with a compatible ApocBR agent. Select **Telemetria do jogo · últimos 5 minutos** on the home tab after launch to see the latest frame count, game-thread frame rate, mean and maximum frame-step times, and count of frames that took at least 50 ms. The window updates once per second. The setting defaults off and takes effect on the next launch. The last summary remains available after exit and stays on the local machine.

## Game memory

**Opções → RAM máxima (Java)** reads the current `-Xmx` value from the `vmArgs` array in the selected installation's `ProjectZomboid64.json`. Enter a size such as `8G` or `4096M` and select **Aplicar** to save it directly to that file. The launcher preserves the other JVM arguments and settings and checks that the new maximum is at least the configured `-Xms`. Both launch modes use the updated value the next time the game starts.

## ApocBR optimizations

**Opções → Otimizações ApocBR** highlights the most effective client optimizations before grouping the other switches by engine subsystem. Hover over a checkbox to see which engine behavior it changes. Select the **i** beside an option to open its guide or section in the default browser on GitHub. The links also work for the dedicated server switches shown for reference. The launcher saves client selections in `project-zomboid.properties`. Link targets are maintained in `ZomboidOptimization`; building reconciliation links to the published algorithm section while the standalone agent guide is awaiting publication.

Under **Otimizações de maior impacto**, **Reduzir a área carregada do mapa** is off by default and takes effect the next time the game starts. It passes `-Dapocbr.optimization.clientChunkMap.enabled=true` to a compatible agent. At 1920×1080 and above, the cap reduces the client's map window from 19×19 to 13×13 chunks (361 to 169 slots per player, about 53% fewer). Smaller windows keep their original size. The cap reduces the amount of world data the client can keep loaded and can shrink visible map coverage when zoomed out.

**Reconciliação de construções** is also off by default and can be enabled independently of the chunk-map cap. It passes `-Dapocbr.optimization.clientBuildingReconciliation.enabled=true` to a compatible agent on the next launch. The agent reduces work when updating buildings and rooms after map regions change by tracking visited regions and chunks that need refreshing more efficiently.

A profile can temporarily disable optimizations such as character stats and Lua dispatch. Switching to a profile that allows those options restores their saved selections. The Viewpoint profiles in revision 1 force these JVM arguments.

- `-Dapocbr.optimization.characterStats.enabled=false`
- `-Dapocbr.optimization.luaDispatch.enabled=false`
- `-Dapocbr.telemetry.lua.enabled=false`
- `-Dapocbr.lua.enabled=false`

In every mode, **Atualizar e Jogar** checks for the Steam client before downloading agents or starting the game. If Steam is closed, the launcher asks the player to open Steam, sign in, and try again. Steam must be running for the game to initialize Steamworks. [Steamworks API reference](https://partner.steamgames.com/doc/api/steam_api#SteamAPI_Init)

With Steam running, **Atualizar e Jogar** requests the latest stable release. The release must include the shaded `apocbr-agent.jar` asset with GitHub's SHA-256 digest. The launcher hashes the cached JAR and downloads the asset only if the verified copy is missing or corrupt. It checks the downloaded size, checksum, and agent entry point before storing the file under `zomboid-agent` in the launcher data directory. A failed check opens the launch log with the error. [ApocBR Zomboid Patches](https://github.com/rbm4/apocalipsebr-zomboid-patches/releases/latest)

The optimized launch uses the game's bundled 64-bit Java runtime and the original `projectzomboid.jar` on the classpath. The agent and game run in the same JVM, which receives the Steam property and explicit properties for each checkbox. This includes `false` for unchecked switches whose agent defaults are enabled. The optimized launch reads its heap settings from `ProjectZomboid64.json`. The agent targets the game build used by its release. The launch log shows the location of the agent and game process output.

## Launch profiles and Workshop mods

Every mode checks the latest stable releases of both agents. The **Apocalipse [BR] ZombieBuddy** JAR must support the launcher mod list and Java approvals. The launcher verifies the size, SHA-256 digest, and agent entry point and reuses matching cached copies. It starts ApocBR first so its transformers are registered before ZombieBuddy preloads game classes.

The published profile determines which Workshop items the launcher downloads and verifies through anonymous SteamCMD for app `108600`. The six profiles in revision 1 and the bundled **Padrão** include ApocalipseBR Peer-to-Peer Protocol (`3847446314`, Java) alongside the Workshop items below.

| Mode | Workshop items |
| --- | --- |
| Padrão | ZombieBuddy (`3619862853`) |
| Viewpoint | ZombieBuddy (`3619862853`), Viewpoint (`3809306528`), PZVoxelStudioViewpoint (`3810302175`) |
| Viewpoint Visible Loot | ZombieBuddy (`3619862853`), Viewpoint (`3809306528`), ViewpointVisibleLoot (`3818189653`), PZVoxelStudioViewpoint (`3810302175`) |
| Viewpoint Visible Loot + Right Click Fix | All Viewpoint Visible Loot items plus ViewpointRightClick (`3819018807`) |
| Viewpoint + Tree Flicker Patch | All items from the Right Click Fix profile plus ViewpointDisableIsometricUpkeep (`3842290180`, Java) |
| Viewpoint + Immersive Driving | All items from the Tree Flicker Patch profile plus ImmersiveDriving (`3817413313`, Java) |

The Tree Flicker Patch requires Project Zomboid 42.22. Its published metadata pins ZombieBuddy to 2.3.4, but the updated ZombieBuddy fork accepts the launcher-verified copy through its 2.x compatibility layer. Player-installed copies still follow the published version range.

The launcher checks the mod metadata and Java JARs, then stages the selected items together in `%USERPROFILE%/Zomboid/Workshop/Apocalipse Launcher - Viewpoint/Contents/mods`. It reuses a complete stage when its Steam manifest IDs and registered Java digests match. A failed download or validation retains the prior stage and opens the details log.

The launcher passes an ordered list of mod IDs in `apocbr.launcher.mods`. ZombieBuddy merges it into the local game's mod list in memory. The separately installed `APOCALISEBR_PACK` is included when available, including in multiplayer. Other profile mods apply only to local sessions. ZombieBuddy still accepts `apocbr.launcher.template=viewpoint` and its existing hash property from older launchers.

The launcher finds Java JAR declarations in the verified Workshop mod metadata for the selected profile. It passes the resulting approvals in `apocbr.launcher.java.approvals` as comma-separated `modId:workshopId:sha256` entries. ZombieBuddy checks the mod ID, Workshop ID, staged path, and digest before approving a managed JAR for that session. Existing signature and Steam ban checks still apply.

The profile endpoint can also publish `luaModsToWarm` at the release level, for example `Roccos_Tiles;Louisville_v42;apocalipsebrxpdrops`. The launcher takes the list and selected profile from the same launch snapshot. Older releases and the built-in fallback use an empty list. With **Asynchronous Lua preparation (experimental)** enabled and allowed by the profile, a compatible ApocBR agent prefetches Lua from locally available mods while joining multiplayer. Workshop downloads and mod activation continue to use the existing game and profile flows.

The launcher enables the peer protocol mod in local sessions. When ZombieBuddy discovers duplicate copies of a Java mod covered by a launcher approval, it gives the launcher-staged copy priority. Multiplayer mod selection continues to follow the existing server list rules.

## Localhost development client

With Steam running, select **LauncherApp - Project Zomboid (Steam, localhost)** in VS Code. It builds and opens the JavaFX launcher on the Project Zomboid screen. Once the window appears, the launcher starts the local client through its usual game launch task. Set the paths for `--zomboid-local <Steam game directory> <ApocBR agent JAR>` in `.vscode/launch.json` and build the ApocBR agent before running the profile.

The profile uses the Steam installation's bundled Java, the local ApocBR agent in development mode, and the PostgreSQL and HikariCP JARs under the installation's `apocbr-lib` directory. The launcher stays open and shows the game process log. Use **Jogar via localhost** to retry or start another session after the game exits. Connect to your local server from the game's main menu.

In localhost mode, **Opções** shows the installation path from the VS Code profile and lets you browse and change the shared client optimization and telemetry settings. Changes apply the next time the launcher starts the client. When frame telemetry is enabled, the Home tab opens the local client's separate telemetry summary. The localhost profile uses the development task's 8 GiB heap.
