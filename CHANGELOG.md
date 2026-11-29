# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+1.8.9`.

## [Unreleased]

## [1.0.0+1.8.9] - 2026-11-29

### Added

- Remove the local player's jump cooldown on Minecraft 1.8.9 with Forge, so holding the jump key jumps again as soon as the player lands. The features match [nojumpdelay](https://github.com/urntt/nojumpdelay) `1.1.0+26.3` for Fabric.
- Add a key binding, unbound by default, that toggles the feature and shows the new state on the action bar.
- Save the settings to `config/nojumpdelay.json`. The feature is enabled by default.
- Add a configuration screen built from vanilla widgets, with separate defaults for singleplayer worlds and allowed servers, and options to reset to the default on world exit or game exit. It opens from the Config button in Forge's mod list or with an "Open nojumpdelay Settings" key binding, unbound by default.
- Add multiplayer modes (disabled, whitelist, blacklist) and a server list screen for editing the addresses they use. The mod is disabled on multiplayer servers by default.
- Add English and Simplified Chinese translations.
