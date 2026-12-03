package com.urntt.nojumpdelay.config;

import java.util.Objects;

/**
 * An immutable set of settings.
 */
public final class NoJumpDelayValues implements NoJumpDelaySettings {
	/** The defaults of the mod's own settings: the feature is off, and every server is ruled out. */
	public static final NoJumpDelayValues DEFAULTS = new NoJumpDelayValues(false, SceneRules.DEFAULTS);

	/**
	 * The defaults of the OneConfig settings: the feature is off until the player turns it on with the toggle on the
	 * mod's OneConfig card, and then applies in singleplayer and on every server.
	 */
	public static final NoJumpDelayValues ONECONFIG_DEFAULTS = new NoJumpDelayValues(false, null);

	/** Applied in disabled mode: the feature is off, and nothing would turn it on. */
	public static final NoJumpDelayValues DISABLED = new NoJumpDelayValues(false, SceneRules.DEFAULTS);

	private final boolean enabled;
	private final SceneRules sceneRules;

	/**
	 * @param enabled    the main toggle
	 * @param sceneRules where the feature may be active and what a reset restores, or {@code null} for everywhere and
	 *                   nothing
	 */
	public NoJumpDelayValues(final boolean enabled, final SceneRules sceneRules) {
		this.enabled = enabled;
		this.sceneRules = sceneRules;
	}

	/** Copies the current values of {@code settings}. */
	public static NoJumpDelayValues copyOf(final NoJumpDelaySettings settings) {
		return new NoJumpDelayValues(settings.enabled(), settings.sceneRules());
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public SceneRules sceneRules() {
		return this.sceneRules;
	}

	@Override
	public boolean equals(final Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof NoJumpDelayValues)) {
			return false;
		}
		NoJumpDelayValues values = (NoJumpDelayValues) other;
		return this.enabled == values.enabled && Objects.equals(this.sceneRules, values.sceneRules);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.enabled, this.sceneRules);
	}

	@Override
	public String toString() {
		return "NoJumpDelayValues[enabled=" + this.enabled + ", sceneRules=" + this.sceneRules + "]";
	}
}
