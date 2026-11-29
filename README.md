# nojumpdelay

A simple client-side Forge mod for Minecraft: Java Edition 1.8.9 that removes the player's jump cooldown.

In vanilla Minecraft, holding the jump key waits 10 ticks between jumps. This matters whenever a jump ends early, for example when you hit your head on a low ceiling. With this mod, you jump again as soon as you land. Only your own player is affected.

This is the Minecraft 1.8.9 Forge version of [nojumpdelay](https://github.com/urntt/nojumpdelay), which is available for current Minecraft versions on Fabric.

## Multiplayer warning

**This mod is disabled in multiplayer by default. To use it in multiplayer, change the settings on its configuration screen.**

This mod changes player movement. Servers that run anti-cheat systems may detect it, which can get your movement set back, get you kicked, or get you banned, and using it may break a server's rules. Check each server's rules before joining with this mod enabled. Use it in multiplayer at your own risk.

## Installation

1. Install [Minecraft Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.8.9.html) for Minecraft 1.8.9.
2. Download the jar from this repository's [Releases](https://github.com/urntt/nojumpdelay-forge/releases) page.
3. Put the jar into your `.minecraft/mods` folder.

The mod has no other dependencies.

## Usage

The mod is enabled by default in singleplayer and disabled on multiplayer servers.

The mod adds two key bindings in **Options → Controls**, both unbound by default:

- **Toggle No Jump Delay** turns the mod on or off and shows the new state on the action bar. On a server that the multiplayer settings rule out, it only shows that the mod is disabled there.
- **Open nojumpdelay Settings** opens the configuration screen. You can also open it with the **Config** button in Forge's **Mods** list.

### Settings

All settings are saved to `config/nojumpdelay.json` as soon as you change them.

| Setting | Default | Meaning |
| --- | --- | --- |
| No Jump Delay | On | The current state, the same one the toggle key switches. |
| Singleplayer Default | On | The state a reset restores in singleplayer worlds, including worlds you open to LAN. |
| Server Default | On | The state a reset restores on servers that the multiplayer mode allows. |
| Reset on World Exit | Off | Every world starts from its default state instead of keeping the last state. |
| Reset on Game Exit | Off | After restarting the game, the first world where the mod is allowed starts from its default state. |
| Mode | Disabled | **Disabled**: never active on servers. **Whitelist**: active only on servers in the server list. **Blacklist**: active on all servers except those in the server list. |
| Server List | Empty | The addresses the whitelist and blacklist modes use. |

The multiplayer mode is a hard limit: on a server it rules out, the mod stays off whatever the current state is. Joining another player's LAN world or a Realm counts as multiplayer.

Server list entries are compared with the address you connect to, ignoring upper and lower case. An entry without a port, such as `mc.example.com`, matches the server on any port, while an entry with a port, such as `mc.example.com:25566`, matches only that port. The server list screen marks invalid addresses in red and does not save until they are fixed or removed.

## Development

Gradle runs on the JDK version set by `gradle_jdk_version` in `gradle.properties`. It compiles and runs the mod with the Java version set by `java_version` (Java 8, which Minecraft 1.8.9 requires), and downloads that JDK automatically if it is not installed.

Build the mod and run the unit tests:

```bash
./gradlew build
```

The jar is written to `build/libs/`.

Start the game with the mod:

```bash
./gradlew runClient
```

Run the client game test, which starts Minecraft, creates test worlds, and checks the jump behavior, the key bindings, the reset on world exit, the settings screens, and the saved configuration:

```bash
./gradlew runClientGameTest
```

The game test needs a display. On a headless Linux machine, run it under Xvfb with Mesa's OpenGL driver and `xrandr`, which the game's LWJGL 2 needs (`xvfb`, `libgl1-mesa-dri`, and `x11-xserver-utils` on Ubuntu):

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the test are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)
