# nojumpdelay

## English

English | [中文](#中文)

A simple client-side Forge mod for Minecraft: Java Edition 1.8.9 that removes the player's jump cooldown.

In vanilla Minecraft, holding the jump key waits 10 ticks between jumps. This matters whenever a jump ends early, for example when you hit your head on a low ceiling. With this mod, you jump again as soon as you land. Only your own player is affected.

This is the Minecraft 1.8.9 Forge version of [nojumpdelay](https://github.com/urntt/nojumpdelay), which is available for current Minecraft versions on Fabric.

## Multiplayer warning

**This mod is disabled in multiplayer by default.**

In custom mode, it stays off on every server until you allow servers in the multiplayer settings on its configuration screen. In OneConfig mode, the mod is off until you turn it on in OneConfig, and then it applies on every server you join.

This mod changes player movement. Servers that run anti-cheat systems may detect it, which can get your movement set back, get you kicked, or get you banned, and using it may break a server's rules. This mod does not try to bypass any anti-cheat. Check each server's rules before enabling it there, and use it in multiplayer at your own risk.

## Installation

1. Install [Minecraft Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.8.9.html) for Minecraft 1.8.9.
2. Download the jar from this repository's [Releases](https://github.com/urntt/nojumpdelay-forge/releases) page.
3. Put the jar into your `.minecraft/mods` folder.

[OneConfig](https://modrinth.com/mod/oneconfig) is optional. When installed, it can manage the mod's settings; see [Configuration modes](#configuration-modes). For Forge 1.8.9, OneConfig comes as a small bootstrap jar that downloads OneConfig when the game starts, and mods that use OneConfig include it.

## Usage

The mod is off until you turn it on. In custom mode, it stays off on multiplayer servers until you allow them in the multiplayer settings.

The mod adds two key bindings in **Options → Controls**, both unbound by default:

- **Toggle No Jump Delay** turns the mod on or off and shows the new state on the action bar. On a server that the multiplayer settings rule out, it only shows that the mod is disabled there.
- **Open nojumpdelay Settings** opens the configuration screen. You can also open it with the **Config** button in Forge's **Mods** list.

The toggle key changes the setting of the current configuration mode: the mod's own setting in custom mode, and OneConfig's in OneConfig mode. In disabled mode it changes nothing and only shows that the mod is disabled in its settings.

### Configuration modes

The first button on the configuration screen chooses where the settings come from:

| Mode | Meaning |
| --- | --- |
| Disabled | The jump cooldown is never removed, and the toggle key changes nothing. |
| Custom | The settings on the mod's own configuration screen apply. |
| OneConfig | The toggle on the mod's card in OneConfig's mod list, which is off by default, turns the mod on and off. OneConfig has no defaults, reset rules, or multiplayer settings: once you turn the mod on there, it applies in singleplayer and on every server you join. To use a different setting on some servers, use OneConfig profiles. The mod's own screen then shows the value OneConfig applies without letting you change it, and its **Open in OneConfig** button opens OneConfig's mod list. This mode is only offered when OneConfig is installed. |

Until you choose a mode, OneConfig mode applies when OneConfig is installed, and custom mode otherwise. Your choice is saved, and if you choose OneConfig mode and later remove OneConfig, the custom settings apply until you install it again or choose another mode.

### Settings

The mod's own settings are saved to `config/nojumpdelay.json` as soon as you change them. In OneConfig mode, OneConfig saves its setting itself. The settings below can only be changed in custom mode; the defaults, reset, and multiplayer settings only exist there.

| Setting | Default | Meaning |
| --- | --- | --- |
| No Jump Delay | Off | The current state, the same one the toggle key switches. |
| Singleplayer Default | Off | The state a reset restores in singleplayer worlds, including worlds you open to LAN. |
| Server Default | Off | The state a reset restores on servers that the multiplayer mode allows. |
| Reset on World Exit | Off | Every world starts from its default state instead of keeping the last state. |
| Reset on Game Exit | Off | After restarting the game, the first world where the mod is allowed starts from its default state. |
| Multiplayer Mode | Disabled | **Disabled**: never active on servers. **Whitelist**: active only on servers in the server list. **Blacklist**: active on all servers except those in the server list. |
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

Run the client game test, which starts Minecraft, creates test worlds, and checks the configuration modes and screens, the jump behavior and the toggle key in each mode, the settings key, the reset on world exit, and the saved configuration:

```bash
./gradlew runClientGameTest
```

Run it again with OneConfig, which the test setup downloads when the game starts, to also check OneConfig mode:

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

The same property also starts `./gradlew runClient` with OneConfig.

The game test needs a display. On a headless Linux machine, run it under Xvfb with Mesa's OpenGL driver and `xrandr`, which the game's LWJGL 2 needs (`xvfb`, `libgl1-mesa-dri`, and `x11-xserver-utils` on Ubuntu):

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the test are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft: Java Edition 1.8.9、移除玩家跳跃冷却的客户端 Forge 模组。

在原版 Minecraft 中，持续按住跳跃键跳跃时会在跳跃间等待 10 个游戏刻（即 0.5 秒）。如果你在头顶方块的情况下跳跃，每个跳跃都结束得很早，这时跳跃间隔时间就十分明显。装上这个模组后，玩家一旦落地就会重新跳起（只对自己有效）。

这是 [nojumpdelay](https://github.com/urntt/nojumpdelay) 的 Minecraft 1.8.9 Forge 版本。nojumpdelay 本身是适用于当前 Minecraft 版本的 Fabric 模组。

## 多人游戏警告

**该模组在多人游戏下默认禁用。**

在自定义模式下，它会在所有服务器上保持关闭，但是可以在配置界面的多人游戏设置中针对相关服务器手动开启。在 OneConfig 模式下，模组默认关闭，但是可以在 OneConfig 的界面中手动开启，并在每个服务器上生效。

该模组会影响玩家的移动，使用它也可能违反服务器规则。运行反作弊系统的服务器可能会检测到它，从而导致你的移动被拉回、踢出或封禁。此模组不会尝试绕过任何反作弊系统。请在多人游戏使用前查看各服务器的规则，并自行承担使用风险。

## 安装

1. 安装适用于 Minecraft 1.8.9 的 [Minecraft Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.8.9.html)。
2. 从仓库的[发布页](https://github.com/urntt/nojumpdelay-forge/releases)下载模组 jar。
3. 将下载的模组 jar 放进 `.minecraft/mods` 文件夹。

可选安装 [OneConfig](https://modrinth.com/mod/oneconfig)。安装后，可以通过它管理该模组的设置，详见下方[配置模式](#配置模式)。在 Forge 1.8.9 上，OneConfig 以一个小型引导 jar 的形式提供，它会在游戏启动时下载 OneConfig，使用 OneConfig 的模组也会自带这个 jar。

## 使用

该模组默认禁用，需要手动开启。在自定义模式下，在多人游戏中使用需要额外的手动开启步骤。

该模组在**选项 → 按键控制**中添加了两个可绑定项，默认均未绑定：

- **切换无跳跃冷却**会开启或关闭模组并在动作栏中提示新的状态。在被多人游戏设置排除的服务器中使用则会提示该模组已禁用。
- **打开 nojumpdelay 设置**会打开配置界面。也可以通过 Forge **Mods** 列表中的 **Config** 按钮打开配置界面。

切换快捷键会根据当前配置模式修改对应设置：在自定义模式下会修改模组自己的开关设置，在 OneConfig 模式下则会修改 OneConfig 中的开关设置。在禁用模式下它不会修改任何设置，只会提示模组已在配置中禁用。

### 配置模式

配置界面的第一个按钮用于选择模组设置的来源。

| 模式 | 说明 |
| --- | --- |
| 禁用 | 始终保留跳跃冷却，切换快捷键也不会改变任何设置。 |
| 自定义 | 使用模组自身配置界面中的设置。 |
| OneConfig | 通过 OneConfig 模组列表中对应模组卡片上的开关控制模组，默认关闭。OneConfig 不提供默认值、恢复默认规则或多人游戏设置：在 OneConfig 中启用模组后，无跳跃冷却会在单人游戏和加入的所有服务器上生效。如需按服务器区分，请使用 OneConfig profile。该模式下，模组自身的配置界面会显示 OneConfig 当前生效的值，但不能在这里修改。**在 OneConfig 中打开**按钮会打开 OneConfig 的模组列表。只有安装了 OneConfig 后才能选择此模式。 |

在手动选择配置模式之前，如果已经安装了 OneConfig，默认会使用 OneConfig 模式。如果没有安装 OneConfig，则默认使用自定义模式。选择的配置模式会被保存。如果选择了 OneConfig 模式，但随后卸载了 OneConfig，那么模组会暂时使用自定义设置，直到重新安装 OneConfig 或选择其他模式。

### 设置

模组自身的设置保存在 `config/nojumpdelay.json`。每次修改设置时，配置文件都会立即保存。在 OneConfig 模式下，设置由 OneConfig 自行保存。以下设置只能在自定义模式下修改。默认状态、重置规则和多人游戏设置也只存在于该模式中。

| 设置 | 默认值 | 说明 |
| --- | --- | --- |
| 无跳跃冷却 | 关闭 | 当前是否移除跳跃冷却，和切换快捷键控制的是同一个设置。 |
| 单人模式默认启用 | 关闭 | 需要恢复默认时，单人世界里无跳跃冷却恢复成的状态，包括开放至局域网的世界。 |
| 服务器默认启用 | 关闭 | 需要恢复默认时，在多人模式允许的服务器上无跳跃冷却恢复成的状态。 |
| 退出世界时恢复默认 | 关闭 | 每个世界都从默认状态开始，而不是沿用上次的状态。 |
| 退出游戏时恢复默认 | 关闭 | 重启游戏后，第一个允许生效的世界从默认状态开始。 |
| 多人模式 | 全部禁用 | **全部禁用**：在所有多人服务器上都不允许生效。**白名单**：只在服务器列表中的服务器上允许生效。**黑名单**：在服务器列表以外的服务器上允许生效。 |
| 服务器列表 | 空 | 白名单和黑名单模式使用的服务器地址。 |

多人模式限制是一个强限制。如果当前服务器被多人模式排除，那么无论当前开关状态如何，模组都不会生效。加入其他玩家开放的局域网世界或 Realm 也视为多人游戏。

服务器列表中的条目会与实际连接的服务器地址进行比较，不区分大小写。不带端口的条目（例如 `mc.example.com`）会匹配该服务器的所有端口，而带端口的条目（例如 `mc.example.com:25566`）只会匹配指定端口。服务器列表界面会以红色标记无效地址，在修正或删除这些地址之前无法保存。

## 开发

Gradle 使用 `gradle.properties` 中 `gradle_jdk_version` 指定的 JDK 版本运行。它会使用 `java_version` 指定的 Java 版本（即 Minecraft 1.8.9 所需的 Java 8）编译和运行模组，如果没有安装该版本的 JDK，会自动下载。

构建模组并运行单元测试：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。

启动加载了该模组的游戏：

```bash
./gradlew runClient
```

运行会启动 Minecraft、创建测试世界，并检查配置模式和配置界面、各模式下的跳跃行为和切换快捷键、设置快捷键、退出世界时恢复默认以及配置文件的保存情况的客户端游戏测试：

```bash
./gradlew runClientGameTest
```

同时加载 OneConfig 再次运行测试，以检查 OneConfig 模式。测试配置会在游戏启动时下载 OneConfig：

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

同一个属性也可以让 `./gradlew runClient` 加载 OneConfig 启动游戏。

游戏测试需要图形显示环境。在无图形界面的 Linux 机器上，需要通过 Xvfb 运行测试，并安装 Mesa 的 OpenGL 驱动以及游戏的 LWJGL 2 所需的 `xrandr`（Ubuntu 上的软件包为 `xvfb`、`libgl1-mesa-dri` 和 `x11-xserver-utils`）：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试生成的截图保存在 `build/run/clientGameTest/screenshots/`。

## 许可证

[MIT](LICENSE)
