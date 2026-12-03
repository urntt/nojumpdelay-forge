# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+1.8.9`.

## [Unreleased]

## [1.1.0+1.8.9] - 2026-12-03

### Added

- Add a configuration mode as the first button of the configuration screen. **Disabled** keeps the jump cooldown and makes the toggle key change nothing, **Custom** uses the mod's own settings, and **OneConfig** uses the setting in OneConfig.
- Add optional [OneConfig](https://modrinth.com/mod/oneconfig) support for OneConfig 0.2.2, the version for Forge 1.8.9. OneConfig manages the mod's toggle on its card in OneConfig's mod list, which is off by default. It has no defaults, reset rules, or multiplayer settings: once the mod is turned on there, it applies in singleplayer and on every server, and OneConfig profiles take the place of server lists. In OneConfig mode, the toggle key changes OneConfig's setting, and the configuration screen's **Open in OneConfig** button opens OneConfig's mod list.

### Changed

- The mod is now off by default, and so are the singleplayer and server defaults. Settings from earlier versions are kept.
- Until a configuration mode is chosen, OneConfig mode applies when OneConfig is installed, and custom mode otherwise.
- The configuration screen shows the defaults, reset, and multiplayer settings two per row and only lets you change the settings in custom mode. In the other modes it shows the values that apply.
- The multiplayer mode's tooltip now warns that servers with anti-cheat may set you back, kick you, or ban you.
- New mod icon, the same as nojumpdelay's for Fabric: a runner that takes off again as soon as it lands.

## [1.0.0+1.8.9] - 2026-11-29

### Added

- Remove the local player's jump cooldown on Minecraft 1.8.9 with Forge, so holding the jump key jumps again as soon as the player lands. The features match [nojumpdelay](https://github.com/urntt/nojumpdelay) `1.1.0+26.3` for Fabric.
- Add a key binding, unbound by default, that toggles the feature and shows the new state on the action bar.
- Save the settings to `config/nojumpdelay.json`. The feature is enabled by default.
- Add a configuration screen built from vanilla widgets, with separate defaults for singleplayer worlds and allowed servers, and options to reset to the default on world exit or game exit. It opens from the Config button in Forge's mod list or with an "Open nojumpdelay Settings" key binding, unbound by default.
- Add multiplayer modes (disabled, whitelist, blacklist) and a server list screen for editing the addresses they use. The mod is disabled on multiplayer servers by default.
- Add English and Simplified Chinese translations.
