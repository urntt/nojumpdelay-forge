# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`nojumpdelay` is a client-side [Forge](https://files.minecraftforge.net/) mod for Minecraft: Java Edition 1.8.9 that removes the local player's jump cooldown (the `EntityLivingBase.jumpTicks` timer).

It is the 1.8.9 Forge counterpart of [urntt/nojumpdelay](https://github.com/urntt/nojumpdelay), the Fabric mod for current Minecraft versions. The first version ported the behavior of nojumpdelay `1.1.0+26.3`; the configuration modes, the configuration screen, the optional OneConfig integration, and the icon follow nojumpdelay `1.2.0+26.3`, which models them on [urntt/noclip](https://github.com/urntt/noclip). Consult those repositories for the intended behavior and keep the mods consistent where they overlap; their code targets a different loader and Minecraft version, so port the logic rather than copying files.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- The only target is Minecraft 1.8.9 with Forge 11.15.1.2318, the final Forge build for 1.8.9. This repository is never ported to other Minecraft versions; newer versions are covered by urntt/nojumpdelay.
- `gradle.properties` is the single source of truth for the mod, Minecraft, Forge, MCP mappings, Gradle plugin, OneConfig, JUnit, and Java versions. `settings.gradle.kts`, `build.gradle.kts`, `mcmod.info`, `version.properties` (where Forge reads the mod version), and the CI workflows read them from there; do not restate them elsewhere. The one exception is `@Mod(acceptedMinecraftVersions = "[1.8.9]")`, which must be a compile-time constant and repeats the fixed target.
- Java: the mod is compiled for and runs on Java 8 (`java_version`), which Gradle provisions as a toolchain. Gradle itself runs on a newer JDK (`gradle_jdk_version`), because Loom requires it.
- Build setup: Essential's fork of Architectury Loom (the `gg.essential.loom` plugin, also used by the [Essential Gradle Toolkit](https://github.com/EssentialGG/essential-gradle-toolkit)) with MCP `stable_22` mappings and the Gradle Kotlin DSL. The layout started from [nea89o/Forge1.8.9Template](https://github.com/nea89o/Forge1.8.9Template), but that template's Loom 0.10 and Gradle 8.8 cannot run `runClient` (Gradle rejects Loom 0.10's run task), so the project uses the Loom and Gradle versions of the Essential Gradle Toolkit instead.
- Pin every plugin version to a release; do not use dynamic versions such as `0.10.0.+`.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `nojumpdelay` |
| Display name | `nojumpdelay` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.nojumpdelay` |
| Version format | `<SemVer>+1.8.9`, for example `1.0.0+1.8.9` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+1.8.9` suffix is build metadata naming the Minecraft version. Version numbers start at `1.0.0`, independent of urntt/nojumpdelay's releases.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly warn that this is a movement modification: it may conflict with server anti-cheat systems, and using it in multiplayer may get the player set back, kicked, or banned. It must also state that the mod does not try to bypass any anti-cheat, and that it is disabled in multiplayer until the player enables it: in custom mode through the multiplayer mode on the configuration screen, and in OneConfig mode, where the feature is off until the player turns it on and then applies on every server.

### Scope and behavior

- Client-only: `@Mod(clientSideOnly = true, acceptableRemoteVersions = "*")`. There is no server-side component and no networking, and joining a server never depends on whether it has this mod.
- The mod only removes the jump cooldown. Other movement features are out of scope; in particular, air jump is planned as a separate mod and must not be added here.
- Only the local player (`EntityPlayerSP`) is affected. The jump behavior of every other entity, including other players and mobs, must stay vanilla.
- The cooldown is cleared in a `TickEvent.PlayerTickEvent` (phase `START`) handler, which runs before `EntityLivingBase.onLivingUpdate` checks it. An access transformer (`src/main/resources/accesstransformer.cfg`, SRG names) makes the field writable. Do not add Mixin for this; ask the user before introducing Mixin for any future feature, since Forge 1.8.9 does not ship it and the mod would have to bundle it.
- Configuration mode, shown as the first button of the configuration screen, as in nojumpdelay and noclip:
  - Disabled: the feature is never active, and the toggle key changes nothing and only reports that the mod is disabled in its settings.
  - Custom: the mod's own settings apply: the main toggle and the scene rules (the scene defaults, the reset rules, the multiplayer mode, and the server list).
  - OneConfig: the settings registered with OneConfig apply. OneConfig manages only the main toggle, which in OneConfig 0.2.2 is the toggle on the mod's card in OneConfig's mod list, off by default. It has no scene rules: once the toggle is on, the feature applies in singleplayer and on every server, and OneConfig's profiles, each with its own values, take the place of server lists. The mod's own screen shows the main toggle greyed out with the value OneConfig applies, without the defaults, reset and multiplayer sections, next to an "Open in OneConfig" button that opens OneConfig's mod list (the mod's own OneConfig page would be empty), and the mode button's tooltip repeats the multiplayer warning. This mode is only offered when OneConfig is installed.
  - The mode is stored only once the player picks one with the mode button. Until then, OneConfig mode applies while OneConfig is installed and Custom mode otherwise; a configuration file from 1.0.0 keeps its settings and has no chosen mode. If the configuration file selects OneConfig mode but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it.
- `JumpDelayController` is the single owner of whether the feature is active: the main toggle is on and the current scene (singleplayer or a multiplayer server, determined on join) is allowed. It reads the settings of the configuration mode through suppliers, so tests can give it any settings. Settings without scene rules (OneConfig's) allow every scene and reset nothing.
- The scene comes from Forge's `FMLNetworkEvent.ClientConnectedToServerEvent` (`isLocal` means a world hosted by this client) and the connected `ServerData` address. These events arrive on network threads; `ClientEventHandler` hands them to the client thread through a lock-free queue drained at the start of each client tick. Do not use `Minecraft.addScheduledTask` from network threads, because it can block on the task queue's lock.
- The main toggle is off by default. A configurable key binding toggles it. It is unbound by default. Each toggle changes the settings of the configuration mode (the mod's own in custom mode, OneConfig's in OneConfig mode), shows the new state on the action bar (`GuiIngame.setRecordPlaying`, which vanilla 1.8.9 uses for action bar messages), and saves it, so it persists across game restarts; in disabled mode it changes nothing.
- The scene rules in this and the next three points (`SceneRules`) exist only in custom mode. Defaults depend on the scene: a singleplayer default (worlds hosted by this client, including ones opened to LAN) and a server default (servers the multiplayer mode allows). Both are off by default.
- Reset rules restore the scene's default when the player joins an allowed scene: "reset on world exit" for every world, and "reset on game exit" for the first allowed world after the game starts. Both are off by default. Resets happen on join so that they use the next scene's default and still work after a crash.
- The multiplayer mode is a hard limit: `DISABLED` (the default) rules out every server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. On a ruled-out server the feature stays off and the toggle key only reports that it is disabled there. Joining another player's LAN world or a Realm counts as multiplayer.
- Server list entries match the connected address by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- The configuration screen is built from vanilla widgets and opens through the "Config" button in Forge's mod list (`NoJumpDelayGuiFactory`) or a second key binding, "open settings", which is also unbound by default. Settings are laid out under section headers, two per row where a section has two. OneConfig 0.2.2 has no link back to a mod's own screen, unlike the OneConfig version nojumpdelay uses.

### Localization

- All user-facing text, including key binding names, the key binding category, action bar messages, and the configuration screens, uses translation keys. `SettingKeys` holds the settings' keys. Never hard-code display strings. On/off labels reuse vanilla's `options.on` and `options.off`.
- The keys and their English and Simplified Chinese texts follow nojumpdelay's `en_us.json` and `zh_cn.json`, minus the keys this port does not use (Mod Menu's description and the server list's narration).
- Provide translations in `assets/nojumpdelay/lang/en_US.lang` and `zh_CN.lang` (the 1.8.9 `.lang` format), and keep both complete whenever a translation key is added or changed.
- The description in `mcmod.info` is English only, because Forge does not translate mod metadata.

### Dependencies

- Required: Minecraft Forge only.
- Optional: [OneConfig](https://modrinth.com/mod/oneconfig), approved by the user, in its legacy 0.2.2 line, the only one released for Forge 1.8.9 (players install Polyfrost's OneConfig bootstrap jar, which downloads OneConfig when the game starts, or a mod that ships it). The build only compiles against its API jar from Polyfrost's Maven repository (`modCompileOnly`, without its dependencies); it is never bundled. OneConfig classes may only be referenced from the `com.urntt.nojumpdelay.compat.oneconfig` package, which the mod enters only when `Loader.isModLoaded("oneconfig")`, so the mod loads and works normally without it. The rest of the mod reaches it only through `compat.OneConfigBridge`.
- Test-only: Polyfrost's launch wrapper (`oneconfig_wrapper_version`), loaded into the development client together with its `--tweakClass` only with `-PoneConfigRuntime=true`. It downloads OneConfig from Polyfrost when the game starts.
- Configuration is hand-written without a config library: a JSON file in Forge's config directory, serialized with the Gson bundled with Minecraft. Any configuration screen uses vanilla widgets. Do not use Forge's `Configuration` or `GuiConfig`.
- Code must work with the libraries bundled with Minecraft 1.8.9 (for example Guava 17 and Gson 2.2.4) and with the Java 8 language level.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds the mod, `src/test` the JUnit tests, and `src/gametest` a development-only test mod that only the `runClientGameTest` task loads. Forge finds a development mod's assets next to its classes, so the build puts resources into the classes directory. The game test's `ConfigScreenAccess` lives in the `config` package to reach the configuration screen's package-private button accessor.
- The icon is the same as nojumpdelay's: the hair clip and runner pictogram shared with noclip, with the runner in mid-air above the ground at the end of a trail of hops. Each hop takes off again where the one before it landed, and older hops are fainter. Its source is `art/icon.svg`. `src/main/resources/assets/nojumpdelay/icon.png` is rendered from it at 512 x 512 pixels with a transparent background; render it again whenever the SVG changes, and keep both identical to nojumpdelay's.

### Testing

- The JUnit tests in `src/test` cover the address matching, the configuration file (defaults, modes, upgrades, unreadable files), the configuration modes with a stand-in for OneConfig, and the controller's rules, including every multiplayer mode, both reset rules, disabled mode, and settings without scene rules. `./gradlew build` runs them.
- The client game test in `src/gametest` starts Minecraft and, before joining a world, checks the defaults without a chosen mode and clicks through the configuration modes on the settings screen, checking which settings it shows and lets the player change (with screenshots in English and Simplified Chinese). In superflat worlds it then checks the jump behavior under a low ceiling and the toggle key in each configuration mode, the saved configuration, the settings key, and the reset on world exit. Run it with `./gradlew runClientGameTest`, which starts from a fresh run directory and fails if the game exits with a non-zero code. There is no dedicated-server test; the multiplayer rules are covered by the unit tests.
- Run the client game test twice: without extra mods, and with `-PoneConfigRuntime=true`, which also checks OneConfig mode and the "Open in OneConfig" button; CI does both.
- OneConfig stores its settings in its own profiles, under the file name `nojumpdelay-oneconfig.json`, apart from the mod's own `config/nojumpdelay.json`.
- Keep both test suites passing and extend them when behavior changes. A successful build does not prove that the cooldown is actually removed; only the client game test does.
- `README.md` describes how to run the tests, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project, runs the unit tests and the client game test without extra mods and with OneConfig on every push and pull request, and uploads the jar and both sets of screenshots.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+1.8.9`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
- Release only when the user asks. To release, set `mod_version` in `gradle.properties`, rename `Unreleased` in `CHANGELOG.md` to `[<version>] - <YYYY-MM-DD>` above a new empty `Unreleased` section, commit, and push. Then start the release workflow on `main`. Claude Code cloud sessions cannot push tags, so start the workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear. For example, use `README.md` for project overview and usage, and `VISION.md` for product direction, architectural principles, or long-term decisions.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game test pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
