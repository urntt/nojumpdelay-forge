package com.urntt.nojumpdelay.gametest;

import com.urntt.nojumpdelay.NoJumpDelay;
import com.urntt.nojumpdelay.Scene;
import com.urntt.nojumpdelay.compat.OneConfigBridge;
import com.urntt.nojumpdelay.config.ConfigMode;
import com.urntt.nojumpdelay.config.ConfigScreenAccess;
import com.urntt.nojumpdelay.config.EditableSettings;
import com.urntt.nojumpdelay.config.MultiplayerMode;
import com.urntt.nojumpdelay.config.NoJumpDelayConfig;
import com.urntt.nojumpdelay.config.NoJumpDelayConfigScreen;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import com.urntt.nojumpdelay.config.ServerListScreen;
import com.urntt.nojumpdelay.config.SettingKeys;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.Loader;
import org.lwjgl.input.Keyboard;

/**
 * Checks the defaults, the configuration modes and screens, the feature and the toggle key in each mode, the settings
 * key, and the reset on world exit in singleplayer worlds. The test client runs without OneConfig by default and with
 * it when Gradle is given {@code -PoneConfigRuntime=true}; the checks follow whichever modes are offered. The
 * multiplayer rules are covered by the unit tests.
 */
final class NoJumpDelayClientGameTest {
	/** Number of ticks the jump key is held while counting jumps. */
	private static final int OBSERVED_TICKS = 100;
	/** Vanilla cooldown between two jumps, in ticks. */
	private static final int VANILLA_JUMP_DELAY = 10;
	/** Upper bound on the jumps vanilla allows within {@link #OBSERVED_TICKS}. */
	private static final int MAX_VANILLA_JUMPS = OBSERVED_TICKS / VANILLA_JUMP_DELAY + 1;
	/** At GUI scale 2, the test window (set in build.gradle.kts) shows every row of the configuration screen. */
	private static final int FULL_LIST_GUI_SCALE = 2;
	private static final int AUTO_GUI_SCALE = 0;
	/** Settings that only exist with scene rules, that is outside OneConfig mode. */
	private static final List<String> SCENE_RULE_KEYS = Arrays.asList(SettingKeys.SINGLEPLAYER_DEFAULT,
			SettingKeys.MULTIPLAYER_DEFAULT, SettingKeys.RESET_ON_WORLD_EXIT, SettingKeys.RESET_ON_GAME_EXIT,
			SettingKeys.MULTIPLAYER_MODE, SettingKeys.EDIT_SERVERS);

	private final ClientGameTestContext context;
	private final boolean oneConfigInstalled = Loader.isModLoaded(OneConfigBridge.MOD_ID);

	NoJumpDelayClientGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	void run() {
		// Xvfb windows may never get focus; keep the game from pausing itself.
		this.context.runOnClient(client -> client.gameSettings.pauseOnLostFocus = false);
		ClientGameTestContext.LOGGER.info("OneConfig installed: {}", this.oneConfigInstalled);

		// The run directory starts empty, so these see a fresh installation with no mode chosen yet.
		this.checkDefaults();
		this.checkConfigScreens();

		KeyBinding toggleKey = this.context.bindKey(NoJumpDelay.TOGGLE_KEY_NAME, Keyboard.KEY_J);
		KeyBinding openSettingsKey = this.context.bindKey(NoJumpDelay.OPEN_SETTINGS_KEY_NAME, Keyboard.KEY_K);

		this.joinWorld();
		this.placeLowCeiling();

		this.checkCustomMode(toggleKey);
		this.checkSettingsKey(openSettingsKey);
		this.checkDisabledMode(toggleKey);
		if (this.oneConfigInstalled) {
			this.checkOneConfigMode(toggleKey);
		}
		this.configure(config -> config.setMode(ConfigMode.CUSTOM));
		this.checkResetOnWorldExit(toggleKey);

		this.context.unbindKey(toggleKey);
		this.context.unbindKey(openSettingsKey);
	}

	private void checkDefaults() {
		check(new File(Loader.instance().getConfigDir(), NoJumpDelay.MOD_ID + ".json").isFile(),
				"the config file should be created on startup");
		check(OneConfigBridge.isAvailable() == this.oneConfigInstalled,
				"OneConfig mode should be available exactly when OneConfig is installed");
		NoJumpDelayConfig config = NoJumpDelay.config();
		check(config.storedMode() == null, "no mode should be chosen yet, was " + config.storedMode());
		ConfigMode unchosen = this.unchosenMode();
		check(config.effectiveMode() == unchosen, "without a choice, the mode should be " + unchosen + ", was "
				+ config.effectiveMode());
		NoJumpDelayValues applied = this.context.computeOnClient(client -> NoJumpDelayValues.copyOf(config.effective()));
		NoJumpDelayValues expected = this.oneConfigInstalled ? NoJumpDelayValues.ONECONFIG_DEFAULTS : NoJumpDelayValues.DEFAULTS;
		check(applied.equals(expected), "without a choice, " + unchosen + " mode's defaults should apply, was " + applied);
		check(this.scene().kind() == Scene.Kind.NONE, "the title screen should not count as a world");
	}

	/**
	 * Clicks through the configuration modes on the settings screen and checks which settings it shows and lets the
	 * player change in each, then takes screenshots of the screens in English and Simplified Chinese. Leaves custom
	 * mode selected.
	 */
	private void checkConfigScreens() {
		this.context.setScreen(() -> new NoJumpDelayConfigScreen(null));
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("nojumpdelay-config-default");

		List<ConfigMode> offered = this.oneConfigInstalled
				? Arrays.asList(ConfigMode.values())
				: Arrays.asList(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		ConfigMode mode = this.unchosenMode();
		for (int i = 0; i < offered.size(); i++) {
			this.checkSettingButtons(mode);
			ConfigMode next = offered.get((offered.indexOf(mode) + 1) % offered.size());
			this.context.runOnClient(client -> ConfigScreenAccess.click(this.screen(client.currentScreen),
					ConfigScreenAccess.buttons(this.screen(client.currentScreen)).get(SettingKeys.MODE)));
			this.context.waitTicks(2);
			ConfigMode stored = this.context.computeOnClient(client -> NoJumpDelay.config().storedMode());
			check(stored == next, "the mode button should switch from " + mode + " to " + next + ", stored " + stored);
			mode = next;
		}
		this.context.setScreen(() -> null);

		this.configure(config -> {
			config.setMode(ConfigMode.CUSTOM);
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			config.setServers(Arrays.asList("mc.example.com", "192.168.1.5"));
		});
		this.takeSettingsScreenshots("en_us");
		this.context.switchLanguage("zh_CN");
		check(!I18n.format(SettingKeys.TITLE).equals(SettingKeys.TITLE), "the Simplified Chinese translation should be loaded");
		this.takeSettingsScreenshots("zh_cn");
		this.context.switchLanguage("en_US");

		List<ConfigMode> otherModes = new ArrayList<>(offered);
		otherModes.remove(ConfigMode.CUSTOM);
		for (ConfigMode other : otherModes) {
			this.configure(config -> config.setMode(other));
			this.context.setScreen(() -> new NoJumpDelayConfigScreen(null));
			this.context.moveCursor(0, 0);
			this.context.takeScreenshot("nojumpdelay-config-screen-" + other.name().toLowerCase(Locale.ROOT));
		}
		if (this.oneConfigInstalled) {
			this.checkOpenInOneConfig();
		}
		this.context.setScreen(() -> null);
		this.configure(config -> {
			config.setMode(ConfigMode.CUSTOM);
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(Collections.<String>emptyList());
		});
	}

	/** The "Open in OneConfig" button of the settings screen in OneConfig mode opens OneConfig's own screen. */
	private void checkOpenInOneConfig() {
		this.configure(config -> config.setMode(ConfigMode.ONECONFIG));
		this.context.setScreen(() -> new NoJumpDelayConfigScreen(null));
		this.context.waitTicks(2);
		this.context.runOnClient(client -> ConfigScreenAccess.click(this.screen(client.currentScreen),
				ConfigScreenAccess.buttons(this.screen(client.currentScreen)).get(SettingKeys.OPEN_ONECONFIG)));
		this.context.waitFor("OneConfig's screen", client -> client.currentScreen != null
				&& !(client.currentScreen instanceof NoJumpDelayConfigScreen));
		String screen = this.context.computeOnClient(client -> client.currentScreen.getClass().getName());
		ClientGameTestContext.LOGGER.info("Open in OneConfig opened {}", screen);
		check(screen.startsWith("cc.polyfrost.oneconfig."), "Open in OneConfig should open OneConfig's screen, opened "
				+ screen);
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("nojumpdelay-oneconfig-page");
		this.context.setScreen(() -> null);
	}

	/** Checks which buttons the open settings screen shows in {@code mode} and which of them can be pressed. */
	private void checkSettingButtons(final ConfigMode mode) {
		this.context.waitTicks(2);
		Map<String, Boolean> enabled = this.context.computeOnClient(client -> {
			Map<String, Boolean> states = new LinkedHashMap<>();
			for (Map.Entry<String, GuiButton> entry : ConfigScreenAccess.buttons(this.screen(client.currentScreen)).entrySet()) {
				states.put(entry.getKey(), entry.getValue().enabled);
			}
			return states;
		});
		ClientGameTestContext.LOGGER.info("Settings screen in {} mode: {}", mode, enabled);
		boolean custom = mode == ConfigMode.CUSTOM;
		check(Boolean.TRUE.equals(enabled.get(SettingKeys.MODE)), "the mode button should always work");
		check(enabled.containsKey(SettingKeys.OPEN_ONECONFIG) == (mode == ConfigMode.ONECONFIG),
				"the OneConfig button should be shown exactly in OneConfig mode");
		check(Boolean.valueOf(custom).equals(enabled.get(SettingKeys.ENABLED)),
				"the main toggle should be editable exactly in custom mode");
		for (String key : SCENE_RULE_KEYS) {
			if (mode == ConfigMode.ONECONFIG) {
				check(!enabled.containsKey(key), key + " should be left out in OneConfig mode");
			} else {
				check(Boolean.valueOf(custom).equals(enabled.get(key)), key + " should be editable exactly in custom mode");
			}
		}
	}

	private void takeSettingsScreenshots(final String language) {
		this.context.setScreen(() -> new NoJumpDelayConfigScreen(null));
		// Keep the cursor away from the widgets so no tooltip covers them.
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("nojumpdelay-config-screen-" + language);
		this.context.setGuiScale(FULL_LIST_GUI_SCALE);
		this.context.takeScreenshot("nojumpdelay-config-screen-full-" + language);
		// The multiplayer mode's tooltip carries the anti-cheat warning.
		int[] center = this.context.computeOnClient(client -> {
			GuiButton button = ConfigScreenAccess.buttons(this.screen(client.currentScreen)).get(SettingKeys.MULTIPLAYER_MODE);
			return new int[] {button.xPosition + button.width / 2, button.yPosition + button.height / 2};
		});
		this.context.moveCursor(center[0], center[1]);
		this.context.takeScreenshot("nojumpdelay-config-screen-tooltip-" + language);
		this.context.moveCursor(0, 0);
		this.context.setGuiScale(AUTO_GUI_SCALE);

		this.context.setScreen(() -> new ServerListScreen(new NoJumpDelayConfigScreen(null), NoJumpDelay.config()));
		this.context.takeScreenshot("nojumpdelay-server-list-" + language);
		this.context.setScreen(() -> null);
	}

	/** In custom mode the mod's own toggle applies, and the toggle key switches and saves it. */
	private void checkCustomMode(final KeyBinding toggleKey) {
		this.configure(config -> config.setEnabled(true));
		this.checkCooldownRemoved("in custom mode with the mod enabled");

		this.context.pressKey(toggleKey);
		check(!this.isEnabled(), "toggle key should disable the feature");
		check(!loadSavedConfig().enabled(), "disabled state should be saved to the config file");
		this.context.takeScreenshot("nojumpdelay-toggled-off");

		this.checkVanillaCooldown("in custom mode with the mod disabled");

		this.context.pressKey(toggleKey);
		check(this.isEnabled(), "toggle key should enable the feature again");
		check(loadSavedConfig().enabled(), "enabled state should be saved to the config file");
		this.context.takeScreenshot("nojumpdelay-toggled-on");
	}

	private void checkSettingsKey(final KeyBinding openSettingsKey) {
		this.context.pressKey(openSettingsKey);
		this.context.waitFor("the settings screen", client -> client.currentScreen instanceof NoJumpDelayConfigScreen);
		this.context.setScreen(() -> null);
	}

	/** Disabled mode keeps the cooldown even though the custom toggle is on, and the toggle key changes nothing. */
	private void checkDisabledMode(final KeyBinding toggleKey) {
		this.configure(config -> config.setMode(ConfigMode.DISABLED));
		this.checkVanillaCooldown("in disabled mode with the custom toggle on");

		this.context.pressKey(toggleKey);
		check(this.isEnabled(), "the toggle key should change nothing in disabled mode");
		check(loadSavedConfig().enabled(), "the saved toggle should stay unchanged in disabled mode");
		this.context.takeScreenshot("nojumpdelay-toggle-unavailable");
	}

	/** OneConfig mode follows the toggle on the mod's OneConfig card, which the toggle key switches. */
	private void checkOneConfigMode(final KeyBinding toggleKey) {
		this.configure(config -> config.setMode(ConfigMode.ONECONFIG));
		check(!this.oneConfigEnabled(), "OneConfig's toggle should be off by default");
		this.checkVanillaCooldown("in OneConfig mode with OneConfig's toggle off");

		this.context.pressKey(toggleKey);
		check(this.oneConfigEnabled(), "the toggle key should turn on OneConfig's toggle");
		check(this.isEnabled(), "the custom toggle should stay as it was");
		this.context.takeScreenshot("nojumpdelay-toggled-on-oneconfig");
		this.checkCooldownRemoved("in OneConfig mode with OneConfig's toggle on");

		this.context.pressKey(toggleKey);
		check(!this.oneConfigEnabled(), "the toggle key should turn OneConfig's toggle off again");
	}

	/** With reset on world exit, every world starts from the singleplayer default. */
	private void checkResetOnWorldExit(final KeyBinding toggleKey) {
		this.configure(config -> {
			config.setSingleplayerDefault(true);
			config.setResetOnWorldExit(true);
		});
		// Leave this world disabled to check the reset on world exit below.
		this.context.pressKey(toggleKey);
		check(!this.isEnabled(), "toggle key should disable the feature before leaving");
		this.leaveWorld();

		this.joinWorld();
		check(this.isEnabled(), "reset on world exit should restore the singleplayer default");
		this.configure(config -> config.setResetOnWorldExit(false));
		this.context.pressKey(toggleKey);
		check(!this.isEnabled(), "toggle key should disable the feature before leaving");
		this.leaveWorld();

		this.joinWorld();
		check(!this.isEnabled(), "without reset on world exit the state should carry over");
		this.leaveWorld();
	}

	private ConfigMode unchosenMode() {
		return this.oneConfigInstalled ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
	}

	private NoJumpDelayConfigScreen screen(final Object screen) {
		check(screen instanceof NoJumpDelayConfigScreen, "the settings screen should be open, was " + screen);
		return (NoJumpDelayConfigScreen) screen;
	}

	private void joinWorld() {
		this.context.createWorld();
		this.context.waitFor("the controller to see the joined world",
				client -> NoJumpDelay.controller().scene().kind() != Scene.Kind.NONE);
		Scene scene = this.scene();
		ClientGameTestContext.LOGGER.info("Joined {}", scene);
		check(scene.kind() == Scene.Kind.SINGLEPLAYER, "a world hosted by this client should count as singleplayer");
	}

	private void leaveWorld() {
		this.context.leaveWorld();
		this.context.waitFor("the controller to see the disconnect",
				client -> NoJumpDelay.controller().scene().kind() == Scene.Kind.NONE);
	}

	/**
	 * Surrounds the space above the player's head with blocks 0.2 blocks above it, so each jump ends after a few
	 * ticks, well within the vanilla cooldown.
	 */
	private void placeLowCeiling() {
		BlockPos ceiling = this.context.computeOnClient(client -> new BlockPos(client.thePlayer).up(2));
		this.context.runOnClient(client -> {
			MinecraftServer server = client.getIntegratedServer();
			server.addScheduledTask(() -> {
				WorldServer world = server.worldServerForDimension(0);
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						world.setBlockState(ceiling.add(dx, 0, dz), Blocks.stone.getDefaultState());
					}
				}
			});
		});
		this.context.waitFor("the ceiling to reach the client",
				client -> client.theWorld.getBlockState(ceiling).getBlock() == Blocks.stone);
	}

	private void checkCooldownRemoved(final String situation) {
		int jumps = this.context.countJumps(OBSERVED_TICKS, situation);
		check(jumps > MAX_VANILLA_JUMPS, "expected more than " + MAX_VANILLA_JUMPS + " jumps " + situation + ", got " + jumps);
	}

	private void checkVanillaCooldown(final String situation) {
		int jumps = this.context.countJumps(OBSERVED_TICKS, situation);
		check(jumps <= MAX_VANILLA_JUMPS, "expected at most " + MAX_VANILLA_JUMPS + " jumps " + situation + ", got " + jumps);
	}

	/** Changes the mod's configuration on the client thread. */
	private void configure(final Consumer<NoJumpDelayConfig> change) {
		this.context.runOnClient(client -> change.accept(NoJumpDelay.config()));
	}

	/** The mod's own main toggle. */
	private boolean isEnabled() {
		return this.context.computeOnClient(client -> NoJumpDelay.config().enabled());
	}

	/** The toggle on the mod's OneConfig card. */
	private boolean oneConfigEnabled() {
		return this.context.computeOnClient(client -> {
			EditableSettings settings = OneConfigBridge.settings().orElseThrow(() -> new AssertionError("OneConfig is not available"));
			return settings.enabled();
		});
	}

	private Scene scene() {
		return this.context.computeOnClient(client -> NoJumpDelay.controller().scene());
	}

	private static NoJumpDelayConfig loadSavedConfig() {
		return NoJumpDelayConfig.load(NoJumpDelayConfig.pathIn(Loader.instance().getConfigDir()));
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
