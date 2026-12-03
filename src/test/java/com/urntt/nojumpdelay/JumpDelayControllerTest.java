package com.urntt.nojumpdelay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.nojumpdelay.config.ConfigMode;
import com.urntt.nojumpdelay.config.EditableSettings;
import com.urntt.nojumpdelay.config.MultiplayerMode;
import com.urntt.nojumpdelay.config.NoJumpDelayConfig;
import com.urntt.nojumpdelay.config.SceneRules;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the controller wired to the mod's own configuration, as the mod does, and to settings without scene rules,
 * as OneConfig's are.
 */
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
		this.controller = new JumpDelayController(this.config::effective, this.config::editable);
	}

	@Test
	void featureIsOffByDefault() {
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.controller.isAllowed());
		assertFalse(this.controller.isActive(), "the feature should be off until it is turned on");
	}

	@Test
	void singleplayerIsAlwaysAllowed() {
		this.config.setEnabled(true);
		assertFalse(this.controller.isActive(), "nothing should be active outside a world");
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.controller.isActive());

		this.controller.onDisconnect();
		assertFalse(this.controller.isActive(), "nothing should be active after disconnecting");
	}

	@Test
	void disabledMultiplayerModeRulesOutEveryServer() {
		this.config.setEnabled(true);
		this.controller.onJoin(SERVER_A);
		assertFalse(this.controller.isAllowed());
		assertFalse(this.controller.isActive());
		assertEquals(JumpDelayController.ToggleResult.BLOCKED, this.controller.toggle());
		assertTrue(this.config.enabled(), "a blocked toggle should leave the state unchanged");
	}

	@Test
	void whitelistAllowsOnlyListedServers() {
		this.config.setEnabled(true);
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
		assertEquals(JumpDelayController.ToggleResult.ENABLED, this.controller.toggle());
		assertTrue(this.controller.isActive());
		assertTrue(NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json")).enabled());
		assertEquals(JumpDelayController.ToggleResult.DISABLED, this.controller.toggle());
		assertFalse(this.controller.isActive());
	}

	@Test
	void disabledModeKeepsTheCooldownAndIgnoresTheToggleKey() {
		this.config.setEnabled(true);
		this.config.setResetOnWorldExit(true);
		this.config.setMode(ConfigMode.DISABLED);

		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertFalse(this.controller.isActive(), "disabled mode should keep the jump cooldown");
		assertEquals(JumpDelayController.ToggleResult.UNAVAILABLE, this.controller.toggle());
		assertTrue(this.config.enabled(), "disabled mode should change no setting, not even by a reset");

		this.config.setMode(ConfigMode.CUSTOM);
		assertTrue(this.controller.isActive(), "custom mode should apply the kept settings again");
	}

	@Test
	void settingsWithoutSceneRulesAllowEveryServerAndResetNothing() {
		FakeOneConfig oneConfig = new FakeOneConfig();
		JumpDelayController controller = new JumpDelayController(() -> oneConfig,
				() -> Optional.<EditableSettings>of(oneConfig));

		controller.onJoin(SERVER_A);
		assertTrue(controller.isAllowed(), "without scene rules every server should be allowed");
		assertFalse(controller.isActive(), "OneConfig's toggle should be off by default");
		assertEquals(JumpDelayController.ToggleResult.ENABLED, controller.toggle());
		assertTrue(controller.isActive());
		controller.onJoin(UNKNOWN_SERVER);
		assertTrue(controller.isActive(), "nothing should be reset on join");
	}

	@Test
	void gameExitResetAppliesToTheFirstAllowedWorldOnly() {
		this.config.setSingleplayerDefault(true);
		this.config.setResetOnGameExit(true);

		this.controller.onJoin(SERVER_A);
		assertFalse(this.config.enabled(), "a ruled-out server should not apply the game exit reset");
		this.controller.onDisconnect();
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.config.enabled(), "the first allowed world after starting should restore the default");
		this.controller.onDisconnect();

		this.config.setEnabled(false);
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertFalse(this.config.enabled(), "later worlds should keep the state without reset on world exit");
	}

	@Test
	void worldExitResetRestoresTheDefaultOfTheJoinedScene() {
		this.config.setSingleplayerDefault(true);
		this.config.setResetOnWorldExit(true);
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.config.enabled(), "reset on world exit should restore the singleplayer default");
		this.controller.onDisconnect();

		this.config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		this.config.setServers(Collections.singletonList("a.example.com"));
		this.controller.onJoin(SERVER_A);
		assertFalse(this.config.enabled(), "an allowed server should restore the server default, which is off");
		this.controller.onDisconnect();

		this.config.setSingleplayerDefault(false);
		this.config.setEnabled(true);
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertFalse(this.config.enabled(), "the singleplayer default should be restored even when off");
	}

	/** Stands in for the settings OneConfig holds: the card toggle, and no scene rules. */
	private static final class FakeOneConfig implements EditableSettings {
		private boolean enabled;

		@Override
		public boolean enabled() {
			return this.enabled;
		}

		@Override
		public void setEnabled(final boolean enabled) {
			this.enabled = enabled;
		}

		@Override
		public SceneRules sceneRules() {
			return null;
		}
	}
}
