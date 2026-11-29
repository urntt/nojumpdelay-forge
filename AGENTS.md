# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`nojumpdelay` is a client-side [Forge](https://files.minecraftforge.net/) mod for Minecraft: Java Edition 1.8.9 that removes the local player's jump cooldown (the `EntityLivingBase.jumpTicks` timer).

It is the 1.8.9 Forge counterpart of [urntt/nojumpdelay](https://github.com/urntt/nojumpdelay), the Fabric mod for current Minecraft versions. The first version ports the behavior of nojumpdelay `1.1.0+26.3`. Consult that repository for the intended behavior; its code targets a different loader and Minecraft version, so port the logic rather than copying files.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- The only target is Minecraft 1.8.9 with Forge 11.15.1.2318, the final Forge build for 1.8.9. This repository is never ported to other Minecraft versions; newer versions are covered by urntt/nojumpdelay.
- `gradle.properties` is the single source of truth for the mod, Minecraft, Forge, MCP mappings, Gradle plugin, JUnit, and Java versions. `settings.gradle.kts`, `build.gradle.kts`, `mcmod.info`, `version.properties` (where Forge reads the mod version), and the CI workflows read them from there; do not restate them elsewhere. The one exception is `@Mod(acceptedMinecraftVersions = "[1.8.9]")`, which must be a compile-time constant and repeats the fixed target.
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
- `README.md` must clearly warn that this is a movement modification: it may conflict with server anti-cheat systems, and using it in multiplayer may get the player set back, kicked, or banned.

### Scope and behavior

- Client-only: `@Mod(clientSideOnly = true, acceptableRemoteVersions = "*")`. There is no server-side component and no networking, and joining a server never depends on whether it has this mod.
- The mod only removes the jump cooldown. Other movement features are out of scope; in particular, air jump is planned as a separate mod and must not be added here.
- Only the local player (`EntityPlayerSP`) is affected. The jump behavior of every other entity, including other players and mobs, must stay vanilla.
- The cooldown is cleared in a `TickEvent.PlayerTickEvent` (phase `START`) handler, which runs before `EntityLivingBase.onLivingUpdate` checks it. An access transformer (`src/main/resources/accesstransformer.cfg`, SRG names) makes the field writable. Do not add Mixin for this; ask the user before introducing Mixin for any future feature, since Forge 1.8.9 does not ship it and the mod would have to bundle it.
- `JumpDelayController` is the single owner of whether the feature is active: the toggle state is on and the current scene (singleplayer or a multiplayer server, determined on join) is allowed.
- The scene comes from Forge's `FMLNetworkEvent.ClientConnectedToServerEvent` (`isLocal` means a world hosted by this client) and the connected `ServerData` address. These events arrive on network threads; `ClientEventHandler` hands them to the client thread through a lock-free queue drained at the start of each client tick. Do not use `Minecraft.addScheduledTask` from network threads, because it can block on the task queue's lock.
- The toggle state is enabled by default. A configurable key binding toggles it. It is unbound by default. Each toggle shows the new state on the action bar (`GuiIngame.setRecordPlaying`, which vanilla 1.8.9 uses for action bar messages) and saves it to the configuration file, so it persists across game restarts.
- Defaults depend on the scene: a singleplayer default (worlds hosted by this client, including ones opened to LAN) and a server default (servers the multiplayer mode allows). Both are on by default.
- Reset rules restore the scene's default when the player joins an allowed scene: "reset on world exit" for every world, and "reset on game exit" for the first allowed world after the game starts. Both are off by default. Resets happen on join so that they use the next scene's default and still work after a crash.
- The multiplayer mode is a hard limit: `DISABLED` (the default) rules out every server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. On a ruled-out server the feature stays off and the toggle key only reports that it is disabled there. Joining another player's LAN world or a Realm counts as multiplayer.
- Server list entries match the connected address by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- The configuration screen is built from vanilla widgets and opens through the "Config" button in Forge's mod list (`NoJumpDelayGuiFactory`) or a second key binding, "open settings", which is also unbound by default.

### Localization

- All user-facing text, including key binding names, the key binding category, action bar messages, and the configuration screens, uses translation keys. Never hard-code display strings. On/off labels reuse vanilla's `options.on` and `options.off`.
- Provide translations in `assets/nojumpdelay/lang/en_US.lang` and `zh_CN.lang` (the 1.8.9 `.lang` format), and keep both complete whenever a translation key is added or changed.
- The description in `mcmod.info` is English only, because Forge does not translate mod metadata.

### Dependencies

- Required: Minecraft Forge only.
- Configuration is hand-written without a config library: a JSON file in Forge's config directory, serialized with the Gson bundled with Minecraft. Any configuration screen uses vanilla widgets. Do not use Forge's `Configuration` or `GuiConfig`.
- Code must work with the libraries bundled with Minecraft 1.8.9 (for example Guava 17 and Gson 2.2.4) and with the Java 8 language level.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds the mod, `src/test` the JUnit tests, and `src/gametest` a development-only test mod that only the `runClientGameTest` task loads. Forge finds a development mod's assets next to its classes, so the build puts resources into the classes directory.

### Testing

- The JUnit tests in `src/test` cover the address matching, the configuration file (defaults, upgrades, unreadable files), and the controller's rules, including every multiplayer mode and both reset rules. `./gradlew build` runs them.
- The client game test in `src/gametest` starts Minecraft, creates superflat worlds, and checks the jump behavior under a low ceiling, the toggle key, the saved configuration, the settings key and screens (with screenshots in English and Simplified Chinese), and the reset on world exit. Run it with `./gradlew runClientGameTest`, which starts from a fresh run directory and fails if the game exits with a non-zero code. There is no dedicated-server test; the multiplayer rules are covered by the unit tests.
- Keep both test suites passing and extend them when behavior changes. A successful build does not prove that the cooldown is actually removed; only the client game test does.
- `README.md` describes how to run the tests, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project, runs the unit tests and the client game test on every push and pull request, and uploads the jar and the screenshots.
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

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game test pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
