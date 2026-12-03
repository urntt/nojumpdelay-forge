package com.urntt.nojumpdelay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the mod's own configuration without OneConfig, which these tests never register.
 */
class NoJumpDelayConfigTest {
	@TempDir
	Path directory;

	@Test
	void missingFileIsCreatedWithDefaults() {
		Path path = this.directory.resolve("nojumpdelay.json");
		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);

		assertFalse(config.enabled(), "the feature should be off by default");
		assertEquals(SceneRules.DEFAULTS, config.sceneRules());
		assertEquals(NoJumpDelayValues.DEFAULTS, NoJumpDelayValues.copyOf(config));
		assertNull(config.storedMode(), "no mode should be chosen yet");
		assertEquals(ConfigMode.CUSTOM, config.effectiveMode(), "without OneConfig, custom mode should apply");
		assertTrue(Files.exists(path), "a missing config file should be created");
		assertFalse(read(path).contains("\"mode\""), "an unchosen mode should not be written");
	}

	@Test
	void settingsAreSavedImmediately() {
		Path path = this.directory.resolve("nojumpdelay.json");
		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		config.setMode(ConfigMode.DISABLED);
		config.setEnabled(true);
		config.setSingleplayerDefault(true);
		config.setMultiplayerDefault(true);
		config.setResetOnWorldExit(true);
		config.setResetOnGameExit(true);
		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		config.setServers(Arrays.asList("mc.example.com", "192.168.1.5"));

		NoJumpDelayConfig reloaded = NoJumpDelayConfig.load(path);
		assertEquals(ConfigMode.DISABLED, reloaded.storedMode());
		assertTrue(reloaded.enabled());
		assertEquals(new SceneRules(true, true, true, true, MultiplayerMode.BLACKLIST,
				Arrays.asList("mc.example.com", "192.168.1.5")), reloaded.sceneRules());
		assertTrue(read(path).contains("\"blacklist\""), "modes should be saved by their lowercase names");
		assertTrue(read(path).contains("\"disabled\""), "the chosen configuration mode should be saved");
	}

	@Test
	void fileFromOneZeroKeepsItsSettingsAndHasNoMode() throws IOException {
		Path path = this.directory.resolve("upgrade.json");
		write(path, "{\"enabled\": true, \"singleplayerDefault\": true, \"multiplayerDefault\": true,"
				+ " \"resetOnWorldExit\": false, \"resetOnGameExit\": false, \"multiplayerMode\": \"whitelist\","
				+ " \"servers\": [\" a.example.com \", \"\"]}");

		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		assertTrue(config.enabled(), "existing settings should be kept");
		assertTrue(config.sceneRules().singleplayerDefault());
		assertTrue(config.sceneRules().multiplayerDefault());
		assertEquals(MultiplayerMode.WHITELIST, config.multiplayerMode());
		assertEquals(Collections.singletonList("a.example.com"), config.servers(),
				"entries should be trimmed and blanks dropped");
		assertNull(config.storedMode(), "an older file has no chosen mode");
	}

	@Test
	void unknownNamesFallBack() throws IOException {
		Path path = this.directory.resolve("unknown.json");
		write(path, "{\"mode\": \"bogus\", \"multiplayerMode\": \"bogus\"}");

		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		assertNull(config.storedMode(), "an unknown configuration mode should count as no choice");
		assertEquals(MultiplayerMode.DISABLED, config.multiplayerMode(), "an unknown mode should fall back to disabled");
	}

	@Test
	void unreadableFileFallsBackToDefaultsAndIsLeftAlone() throws IOException {
		Path path = this.directory.resolve("broken.json");
		write(path, "{ not json");

		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		assertEquals(NoJumpDelayValues.DEFAULTS, NoJumpDelayValues.copyOf(config));
		assertEquals("{ not json", read(path), "an unreadable file should not be overwritten on load");
	}

	@Test
	void serverListIsNormalizedWhenSet() {
		NoJumpDelayConfig config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
		config.setServers(Arrays.asList("  mc.example.com ", "", "   ", "play.example.com:25566"));
		assertEquals(Arrays.asList("mc.example.com", "play.example.com:25566"), config.servers());
	}

	@Test
	void customModeUsesTheOwnSettings() {
		NoJumpDelayConfig config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
		config.setMode(ConfigMode.CUSTOM);
		assertSame(config, config.effective());
		assertEquals(Optional.of(config), config.editable());
	}

	@Test
	void disabledModeAppliesNothingAndEditsNothing() {
		NoJumpDelayConfig config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
		config.setEnabled(true);
		config.setMode(ConfigMode.DISABLED);
		assertEquals(ConfigMode.DISABLED, config.effectiveMode());
		assertEquals(NoJumpDelayValues.DISABLED, NoJumpDelayValues.copyOf(config.effective()));
		assertFalse(config.editable().isPresent(), "nothing should be editable in disabled mode");
		assertTrue(config.enabled(), "disabled mode should keep the custom settings");
	}

	@Test
	void oneConfigModeWithoutOneConfigFallsBackToCustom() {
		NoJumpDelayConfig config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
		config.setMode(ConfigMode.ONECONFIG);
		assertEquals(ConfigMode.ONECONFIG, config.storedMode(), "the choice should be kept");
		assertEquals(ConfigMode.CUSTOM, config.effectiveMode());
		assertSame(config, config.effective());
		assertEquals(Optional.of(config), config.editable());
	}

	private static void write(final Path path, final String content) throws IOException {
		Files.write(path, content.getBytes(StandardCharsets.UTF_8));
	}

	private static String read(final Path path) {
		try {
			return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}
}
