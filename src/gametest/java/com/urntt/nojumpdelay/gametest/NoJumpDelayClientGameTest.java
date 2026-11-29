package com.urntt.nojumpdelay.gametest;

import com.urntt.nojumpdelay.NoJumpDelay;
import com.urntt.nojumpdelay.Scene;
import com.urntt.nojumpdelay.config.MultiplayerMode;
import com.urntt.nojumpdelay.config.NoJumpDelayConfig;
import com.urntt.nojumpdelay.config.NoJumpDelayConfigScreen;
import com.urntt.nojumpdelay.config.ServerListScreen;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.function.Consumer;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.Loader;
import org.lwjgl.input.Keyboard;

/**
 * Checks the defaults, the feature, the toggle key, the settings key and screens, and the reset on world exit in
 * singleplayer worlds. The multiplayer rules are covered by the unit tests.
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

	private final ClientGameTestContext context;

	NoJumpDelayClientGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	void run() {
		// Xvfb windows may never get focus; keep the game from pausing itself.
		this.context.runOnClient(client -> client.gameSettings.pauseOnLostFocus = false);
		this.checkDefaults();

		KeyBinding toggleKey = this.context.bindKey(NoJumpDelay.TOGGLE_KEY_NAME, Keyboard.KEY_J);
		KeyBinding openSettingsKey = this.context.bindKey(NoJumpDelay.OPEN_SETTINGS_KEY_NAME, Keyboard.KEY_K);

		this.joinWorld();
		this.placeLowCeiling();

		this.checkCooldownRemoved("in singleplayer with the mod enabled");

		this.context.pressKey(toggleKey);
		check(!this.isEnabled(), "toggle key should disable the feature");
		check(!loadSavedConfig().isEnabled(), "disabled state should be saved to the config file");
		this.context.takeScreenshot("nojumpdelay-toggled-off");

		this.checkVanillaCooldown("in singleplayer with the mod disabled");

		this.context.pressKey(toggleKey);
		check(this.isEnabled(), "toggle key should enable the feature again");
		check(loadSavedConfig().isEnabled(), "enabled state should be saved to the config file");
		this.context.takeScreenshot("nojumpdelay-toggled-on");

		this.checkSettingsScreens(openSettingsKey);

		// Leave this world disabled to check the reset on world exit below.
		this.configure(config -> config.setResetOnWorldExit(true));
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

		this.configure(config -> config.setEnabled(true));
		this.context.unbindKey(toggleKey);
		this.context.unbindKey(openSettingsKey);
	}

	/** The runClientGameTest task deletes the run directory first, so this sees a fresh installation. */
	private void checkDefaults() {
		check(new File(Loader.instance().getConfigDir(), NoJumpDelay.MOD_ID + ".json").isFile(),
				"the config file should be created on startup");
		NoJumpDelayConfig config = NoJumpDelay.config();
		check(config.isEnabled(), "the feature should be enabled by default");
		check(config.singleplayerDefault() && config.multiplayerDefault(), "both defaults should be on");
		check(!config.resetOnWorldExit() && !config.resetOnGameExit(), "the reset rules should be off by default");
		check(config.multiplayerMode() == MultiplayerMode.DISABLED, "multiplayer should be disabled by default");
		check(config.servers().isEmpty(), "the server list should be empty by default");
		check(this.scene().kind() == Scene.Kind.NONE, "the title screen should not count as a world");
	}

	private void joinWorld() {
		this.context.createWorld();
		this.context.waitFor("the controller to see the joined world", client -> NoJumpDelay.controller().scene().kind() != Scene.Kind.NONE);
		Scene scene = this.scene();
		ClientGameTestContext.LOGGER.info("Joined {}", scene);
		check(scene.kind() == Scene.Kind.SINGLEPLAYER, "a world hosted by this client should count as singleplayer");
	}

	private void leaveWorld() {
		this.context.leaveWorld();
		this.context.waitFor("the controller to see the disconnect", client -> NoJumpDelay.controller().scene().kind() == Scene.Kind.NONE);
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

	/**
	 * Opens the settings with the key binding, then takes screenshots of both settings screens in English and in
	 * Simplified Chinese.
	 */
	private void checkSettingsScreens(final KeyBinding openSettingsKey) {
		this.context.pressKey(openSettingsKey);
		this.context.waitFor("the settings screen", client -> client.currentScreen instanceof NoJumpDelayConfigScreen);
		this.context.setScreen(() -> null);

		this.configure(config -> {
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			config.setServers(Arrays.asList("mc.example.com", "192.168.1.5"));
		});
		this.takeSettingsScreenshots("en_us");
		this.context.switchLanguage("zh_CN");
		check(!I18n.format("options.nojumpdelay.title").equals("options.nojumpdelay.title"),
				"the Simplified Chinese translation should be loaded");
		this.takeSettingsScreenshots("zh_cn");
		this.context.switchLanguage("en_US");

		this.configure(config -> {
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(Collections.<String>emptyList());
		});
	}

	private void takeSettingsScreenshots(final String language) {
		this.context.setScreen(() -> new NoJumpDelayConfigScreen(null));
		// Keep the cursor away from the widgets so no tooltip covers them.
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("nojumpdelay-config-screen-" + language);
		// The first option button sits in the second row of the list, which starts 32 pixels from the top.
		this.context.moveCursor(this.context.computeOnClient(client -> client.currentScreen.width / 2), 32 + 4 + 25 + 10);
		this.context.takeScreenshot("nojumpdelay-config-screen-tooltip-" + language);
		this.context.moveCursor(0, 0);
		this.context.setGuiScale(FULL_LIST_GUI_SCALE);
		this.context.takeScreenshot("nojumpdelay-config-screen-full-" + language);
		this.context.setGuiScale(AUTO_GUI_SCALE);

		this.context.setScreen(() -> new ServerListScreen(new NoJumpDelayConfigScreen(null), NoJumpDelay.config()));
		this.context.takeScreenshot("nojumpdelay-server-list-" + language);
		this.context.setScreen(() -> null);
	}

	/** Changes the mod's configuration on the client thread. */
	private void configure(final Consumer<NoJumpDelayConfig> change) {
		this.context.runOnClient(client -> change.accept(NoJumpDelay.config()));
	}

	private boolean isEnabled() {
		return this.context.computeOnClient(client -> NoJumpDelay.config().isEnabled());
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
