package com.urntt.nojumpdelay.compat.oneconfig;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;
import com.urntt.nojumpdelay.NoJumpDelay;
import com.urntt.nojumpdelay.config.EditableSettings;
import com.urntt.nojumpdelay.config.NoJumpDelayValues;
import com.urntt.nojumpdelay.config.SceneRules;

/**
 * The settings OneConfig manages in OneConfig mode: the main toggle, which is the toggle on the mod's OneConfig card
 * and off by default. There are no defaults, reset rules, or multiplayer rules; OneConfig's profiles take their place,
 * so once the toggle is on, the jump cooldown is removed in singleplayer and on every server.
 */
public final class NoJumpDelayOneConfig extends Config implements EditableSettings {
	/** OneConfig stores this file in each of its profiles; the name keeps it apart from the mod's own config file. */
	private static final String FILE_NAME = NoJumpDelay.MOD_ID + "-oneconfig.json";

	/** The mod icon, as named in {@code mcmod.info}, as a resource path for OneConfig's mod card. */
	private static final String ICON_PATH = "/assets/" + NoJumpDelay.MOD_ID + "/icon.png";

	public NoJumpDelayOneConfig() {
		// The card's toggle is OneConfig's own "enabled" field, so the mod's main toggle is that field.
		super(new Mod(NoJumpDelay.MOD_ID, ModType.UTIL_QOL, ICON_PATH), FILE_NAME,
				NoJumpDelayValues.ONECONFIG_DEFAULTS.enabled(), true);
		this.initialize();
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.enabled = enabled;
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public SceneRules sceneRules() {
		return NoJumpDelayValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
