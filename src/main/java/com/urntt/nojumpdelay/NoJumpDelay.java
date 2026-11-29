package com.urntt.nojumpdelay;

import com.urntt.nojumpdelay.config.NoJumpDelayConfig;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.lwjgl.input.Keyboard;

/**
 * The mod's entry point. Name and description come from {@code mcmod.info} and the version from
 * {@code version.properties}, both filled in by the build.
 */
@Mod(
		modid = NoJumpDelay.MOD_ID,
		useMetadata = true,
		clientSideOnly = true,
		acceptedMinecraftVersions = "[1.8.9]",
		// Client-only: joining servers must not depend on whether they have this mod.
		acceptableRemoteVersions = "*",
		guiFactory = "com.urntt.nojumpdelay.config.NoJumpDelayGuiFactory")
public final class NoJumpDelay {
	public static final String MOD_ID = "nojumpdelay";
	public static final String KEY_CATEGORY = "key.category.nojumpdelay.general";
	public static final String TOGGLE_KEY_NAME = "key.nojumpdelay.toggle";
	public static final String OPEN_SETTINGS_KEY_NAME = "key.nojumpdelay.open_settings";

	/** Translation key of the feature's name, shared by the toggle message and the configuration screen. */
	public static final String FEATURE_NAME_KEY = "options.nojumpdelay.enabled";
	/** Action bar message shown when the toggle key is pressed on a server the multiplayer rules rule out. */
	public static final String BLOCKED_MESSAGE_KEY = "message.nojumpdelay.blocked";

	private static NoJumpDelayConfig config;
	private static JumpDelayController controller;

	@Mod.EventHandler
	public void preInit(final FMLPreInitializationEvent event) {
		config = NoJumpDelayConfig.load(NoJumpDelayConfig.pathIn(event.getModConfigurationDirectory()));
		controller = new JumpDelayController(config);
	}

	@Mod.EventHandler
	public void init(final FMLInitializationEvent event) {
		KeyBinding toggleKey = new KeyBinding(TOGGLE_KEY_NAME, Keyboard.KEY_NONE, KEY_CATEGORY);
		KeyBinding openSettingsKey = new KeyBinding(OPEN_SETTINGS_KEY_NAME, Keyboard.KEY_NONE, KEY_CATEGORY);
		ClientRegistry.registerKeyBinding(toggleKey);
		ClientRegistry.registerKeyBinding(openSettingsKey);

		MinecraftForge.EVENT_BUS.register(new ClientEventHandler(controller, toggleKey, openSettingsKey));
	}

	public static NoJumpDelayConfig config() {
		return config;
	}

	public static JumpDelayController controller() {
		return controller;
	}
}
