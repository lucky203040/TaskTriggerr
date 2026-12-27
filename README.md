# Task Trigger (Fabric server mod)

Target: Minecraft Java 26.1.2, Fabric Loader 0.19.2+, Fabric API 0.155.5+26.1.2, Java 25.

This is a **server-side-only** mod. It does not add custom blocks or client assets, so players joining with a vanilla-compatible client do not need to install it.

## Commands (operator permission level 2)

- `/task fail <player>` — start a 3-second countdown, then kill that player.
- `/task succeed <player>` — show the success title, play victory sounds, and drop five diamonds above that player.
- `/task trigger fail <x> <y> <z>` — register the block at those coordinates as a fail trigger.
- `/task trigger succeed <x> <y> <z>` — register the block at those coordinates as a success trigger.
- `/task trigger remove <x> <y> <z>` — remove a registered trigger.

Right-clicking a registered block activates it for the exact player who clicked it. Triggers are currently held in memory and must be registered again after a server restart. Use coordinates from F3 (or `/data get entity @s Pos`) when registering.

## Build on Windows

1. Install a JDK 25 (not just a JRE).
2. Install Gradle 9.4 or newer, or open this folder in IntelliJ IDEA 2025.3+ and import it as a Gradle project.
3. Open Command Prompt in this folder and run: `gradle build`
4. The mod jar will be in `build/libs/`.
5. Put that jar in the server's `mods` folder. Keep your existing Fabric API jar there.
6. Restart the server. Players do not install this mod.

## Important testing note

This project is source/build material, not a precompiled or live-server-tested jar. Test it on a backup or private server first. If Gradle reports an API-signature error, send the complete build error so the source can be adjusted for your exact 26.1.2 environment.

## Build automatically with GitHub Actions (no local Gradle install)

1. Create a new, empty repository on GitHub.
2. Upload the contents of this project folder to the repository (the `.github/workflows/build.yml` file must be included at that exact path).
3. Open the repository's **Actions** tab. The workflow named **Build Task Trigger mod** should run after the first push. If it does not, open the workflow and choose **Run workflow**.
4. When the run finishes, open it and download the `task-trigger-mod` artifact. That artifact contains the compiled `.jar`.
5. Put the `.jar` in the server's `mods` folder and restart the server.

The automated build may report source/API compatibility errors because this project has not yet been compiled against your exact server. If it fails, copy the full error from the Actions log and share it so the source can be corrected. Do not put the source ZIP itself in the server's `mods` folder.
