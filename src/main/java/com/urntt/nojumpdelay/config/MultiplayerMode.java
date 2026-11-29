package com.urntt.nojumpdelay.config;

import com.google.gson.annotations.SerializedName;

/**
 * Decides on which multiplayer servers the feature may be active. Servers it rules out keep the vanilla jump
 * cooldown regardless of the toggle state.
 */
public enum MultiplayerMode {
	/** The feature is never active in multiplayer. */
	@SerializedName("disabled")
	DISABLED("disabled"),
	/** The feature may be active only on servers in the server list. */
	@SerializedName("whitelist")
	WHITELIST("whitelist"),
	/** The feature may be active on every server except those in the server list. */
	@SerializedName("blacklist")
	BLACKLIST("blacklist");

	private final String name;

	MultiplayerMode(final String name) {
		this.name = name;
	}

	/** Translation key of the mode's name. */
	public String labelKey() {
		return "options.nojumpdelay.multiplayer_mode." + this.name;
	}

	/** Translation key of a sentence describing the mode. */
	public String descriptionKey() {
		return this.labelKey() + ".description";
	}

	/** The mode after this one, wrapping around, as cycled by the configuration screen. */
	public MultiplayerMode next() {
		MultiplayerMode[] modes = values();
		return modes[(this.ordinal() + 1) % modes.length];
	}
}
