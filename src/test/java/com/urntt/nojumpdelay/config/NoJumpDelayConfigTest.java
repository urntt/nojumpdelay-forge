package com.urntt.nojumpdelay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NoJumpDelayConfigTest {
	@TempDir
	Path directory;

	@Test
	void missingFileIsCreatedWithDefaults() {
		Path path = this.directory.resolve("nojumpdelay.json");
		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);

		assertTrue(config.isEnabled());
		assertTrue(config.singleplayerDefault());
		assertTrue(config.multiplayerDefault());
		assertFalse(config.resetOnWorldExit());
		assertFalse(config.resetOnGameExit());
		assertEquals(MultiplayerMode.DISABLED, config.multiplayerMode());
		assertTrue(config.servers().isEmpty());
		assertTrue(Files.exists(path), "a missing config file should be created");
	}

	@Test
	void settingsAreSavedImmediately() {
		Path path = this.directory.resolve("nojumpdelay.json");
		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		config.setEnabled(false);
		config.setSingleplayerDefault(false);
		config.setMultiplayerDefault(false);
		config.setResetOnWorldExit(true);
		config.setResetOnGameExit(true);
		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		config.setServers(Arrays.asList("mc.example.com", "192.168.1.5"));

		NoJumpDelayConfig reloaded = NoJumpDelayConfig.load(path);
		assertFalse(reloaded.isEnabled());
		assertFalse(reloaded.singleplayerDefault());
		assertFalse(reloaded.multiplayerDefault());
		assertTrue(reloaded.resetOnWorldExit());
		assertTrue(reloaded.resetOnGameExit());
		assertEquals(MultiplayerMode.BLACKLIST, reloaded.multiplayerMode());
		assertEquals(Arrays.asList("mc.example.com", "192.168.1.5"), reloaded.servers());
		assertTrue(read(path).contains("\"blacklist\""), "modes should be saved by their lowercase names");
	}

	@Test
	void olderFileKeepsItsSettingsAndGainsMissingOnes() throws IOException {
		Path path = this.directory.resolve("upgrade.json");
		write(path, "{\"enabled\": false, \"multiplayerMode\": \"bogus\", \"servers\": [\" a.example.com \", \"\"]}");

		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		assertFalse(config.isEnabled(), "existing settings should be kept");
		assertEquals(MultiplayerMode.DISABLED, config.multiplayerMode(), "an unknown mode should fall back to disabled");
		assertEquals(Collections.singletonList("a.example.com"), config.servers(),
				"entries should be trimmed and blanks dropped");
		assertTrue(read(path).contains("\"resetOnWorldExit\""), "missing settings should be written to the file");
	}

	@Test
	void unreadableFileFallsBackToDefaultsAndIsLeftAlone() throws IOException {
		Path path = this.directory.resolve("broken.json");
		write(path, "{ not json");

		NoJumpDelayConfig config = NoJumpDelayConfig.load(path);
		assertTrue(config.isEnabled());
		assertEquals(MultiplayerMode.DISABLED, config.multiplayerMode());
		assertEquals("{ not json", read(path), "an unreadable file should not be overwritten on load");
	}

	@Test
	void serverListIsNormalizedWhenSet() {
		NoJumpDelayConfig config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
		config.setServers(Arrays.asList("  mc.example.com ", "", "   ", "play.example.com:25566"));
		assertEquals(Arrays.asList("mc.example.com", "play.example.com:25566"), config.servers());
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
