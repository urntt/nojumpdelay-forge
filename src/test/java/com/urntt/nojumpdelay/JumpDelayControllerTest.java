package com.urntt.nojumpdelay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.nojumpdelay.config.MultiplayerMode;
import com.urntt.nojumpdelay.config.NoJumpDelayConfig;
import java.nio.file.Path;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JumpDelayControllerTest {
	private static final Scene SERVER_A = Scene.multiplayer("a.example.com");
	private static final Scene SERVER_B = Scene.multiplayer("b.example.com:25570");
	private static final Scene UNKNOWN_SERVER = Scene.multiplayer(null);

	@TempDir
	Path directory;

	private NoJumpDelayConfig config;
	/** A fresh controller stands for a game that has just started. */
	private JumpDelayController controller;

	@BeforeEach
	void setUp() {
		this.config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
		this.controller = new JumpDelayController(this.config);
	}

	@Test
	void singleplayerIsAlwaysAllowed() {
		assertFalse(this.controller.isActive(), "nothing should be active outside a world");
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.controller.isActive());

		this.controller.onDisconnect();
		assertFalse(this.controller.isActive(), "nothing should be active after disconnecting");
	}

	@Test
	void disabledModeRulesOutEveryServer() {
		this.controller.onJoin(SERVER_A);
		assertFalse(this.controller.isAllowed());
		assertFalse(this.controller.isActive());
		assertEquals(JumpDelayController.ToggleResult.BLOCKED, this.controller.toggle());
		assertTrue(this.config.isEnabled(), "a blocked toggle should leave the state unchanged");
	}

	@Test
	void whitelistAllowsOnlyListedServers() {
		this.config.setServers(Collections.singletonList("a.example.com"));
		this.config.setMultiplayerMode(MultiplayerMode.WHITELIST);

		this.controller.onJoin(SERVER_A);
		assertTrue(this.controller.isActive());
		this.controller.onJoin(SERVER_B);
		assertFalse(this.controller.isAllowed());
		this.controller.onJoin(UNKNOWN_SERVER);
		assertFalse(this.controller.isAllowed(), "an unknown address should not count as whitelisted");
	}

	@Test
	void blacklistAllowsEveryServerExceptListedOnes() {
		this.config.setServers(Collections.singletonList("a.example.com"));
		this.config.setMultiplayerMode(MultiplayerMode.BLACKLIST);

		this.controller.onJoin(UNKNOWN_SERVER);
		assertTrue(this.controller.isAllowed(), "an unknown address should not count as blacklisted");
		this.controller.onJoin(SERVER_B);
		assertTrue(this.controller.isAllowed());
		this.controller.onJoin(SERVER_A);
		assertFalse(this.controller.isAllowed());
	}

	@Test
	void toggleFlipsAndSavesTheState() {
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertEquals(JumpDelayController.ToggleResult.DISABLED, this.controller.toggle());
		assertFalse(this.controller.isActive());
		assertFalse(NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json")).isEnabled());
		assertEquals(JumpDelayController.ToggleResult.ENABLED, this.controller.toggle());
		assertTrue(this.controller.isActive());
	}

	@Test
	void gameExitResetAppliesToTheFirstAllowedWorldOnly() {
		this.config.setResetOnGameExit(true);
		this.config.setEnabled(false);

		this.controller.onJoin(SERVER_A);
		assertFalse(this.config.isEnabled(), "a ruled-out server should not apply the game exit reset");
		this.controller.onDisconnect();
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.config.isEnabled(), "the first allowed world after starting should restore the default");
		this.controller.onDisconnect();

		this.config.setEnabled(false);
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertFalse(this.config.isEnabled(), "later worlds should keep the state without reset on world exit");
	}

	@Test
	void worldExitResetRestoresTheDefaultOfTheJoinedScene() {
		this.config.setResetOnWorldExit(true);
		this.config.setEnabled(false);
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.config.isEnabled(), "reset on world exit should restore the singleplayer default");
		this.controller.onDisconnect();

		this.config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		this.config.setServers(Collections.singletonList("a.example.com"));
		this.config.setMultiplayerDefault(false);
		this.controller.onJoin(SERVER_A);
		assertFalse(this.config.isEnabled(), "an allowed server should restore the server default");
		this.controller.onDisconnect();

		this.config.setSingleplayerDefault(false);
		this.config.setEnabled(true);
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertFalse(this.config.isEnabled(), "the singleplayer default should be restored even when off");
	}
}
