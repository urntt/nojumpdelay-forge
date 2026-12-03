package com.urntt.nojumpdelay.config;

/**
 * The values the mod reads. Implemented by the mod's own configuration, by the OneConfig integration, and by the
 * constant {@link NoJumpDelayValues} sets.
 */
public interface NoJumpDelaySettings {
	/** The main toggle: whether the jump cooldown is removed wherever the scene rules allow it. */
	boolean enabled();

	/**
	 * Where the feature may be active and what a reset restores, or {@code null} if it may be active everywhere and
	 * nothing is reset: OneConfig has no such rules, because its profiles take their place.
	 */
	SceneRules sceneRules();
}
