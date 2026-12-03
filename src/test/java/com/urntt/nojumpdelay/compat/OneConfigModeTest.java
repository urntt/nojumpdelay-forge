package com.urntt.nojumpdelay.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.nojumpdelay.config.ConfigMode;
import com.urntt.nojumpdelay.config.EditableSettings;
import com.urntt.nojumpdelay.config.NoJumpDelayConfig;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import com.urntt.nojumpdelay.config.SceneRules;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the configuration modes while OneConfig is installed, with a stand-in for the OneConfig integration.
 */
class OneConfigModeTest {
	@TempDir
	Path directory;

	private final FakeOneConfig oneConfig = new FakeOneConfig();
	private final AtomicInteger opened = new AtomicInteger();
	private NoJumpDelayConfig config;

	@BeforeEach
	void setUp() {
		OneConfigBridge.register(() -> this.oneConfig, this.opened::incrementAndGet);
		this.config = NoJumpDelayConfig.load(this.directory.resolve("nojumpdelay.json"));
	}

	@AfterEach
	void tearDown() {
		OneConfigBridge.clear();
	}

	@Test
	void oneConfigAppliesUntilAModeIsChosen() {
		assertTrue(OneConfigBridge.isAvailable());
		assertNull(this.config.storedMode());
		assertEquals(ConfigMode.ONECONFIG, this.config.effectiveMode());
		assertSame(this.oneConfig, this.config.effective());
		assertEquals(Optional.of(this.oneConfig), this.config.editable());
		assertEquals(NoJumpDelayValues.ONECONFIG_DEFAULTS, NoJumpDelayValues.copyOf(this.config.effective()));
	}

	@Test
	void chosenModesApplyWhileOneConfigIsInstalled() {
		this.config.setMode(ConfigMode.CUSTOM);
		assertSame(this.config, this.config.effective());

		this.config.setMode(ConfigMode.DISABLED);
		assertEquals(NoJumpDelayValues.DISABLED, NoJumpDelayValues.copyOf(this.config.effective()));

		this.config.setMode(ConfigMode.ONECONFIG);
		assertSame(this.oneConfig, this.config.effective());
	}

	@Test
	void openOneConfigRunsTheIntegration() {
		OneConfigBridge.openOneConfig();
		assertEquals(1, this.opened.get());
	}

	/** Stands in for the settings OneConfig holds: the card toggle, and no scene rules. */
	private static final class FakeOneConfig implements EditableSettings {
		private boolean enabled = NoJumpDelayValues.ONECONFIG_DEFAULTS.enabled();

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
