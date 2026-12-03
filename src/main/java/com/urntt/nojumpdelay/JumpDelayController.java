package com.urntt.nojumpdelay;

import com.urntt.nojumpdelay.config.EditableSettings;
import com.urntt.nojumpdelay.config.NoJumpDelaySettings;
import com.urntt.nojumpdelay.config.SceneRules;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Decides whether the jump cooldown is removed right now, from the settings of the configuration mode and the current
 * {@link Scene}. It is the only place that combines the toggle state with the scene rules (defaults, reset rules, and
 * multiplayer rules). Settings without scene rules, which OneConfig's are, allow every scene and reset nothing.
 */
public final class JumpDelayController {
	/** Outcome of {@link #toggle()}. */
	public enum ToggleResult {
		ENABLED,
		DISABLED,
		/** The current server is not allowed, so the toggle state was left unchanged. */
		BLOCKED,
		/** Disabled mode is selected, so nothing was changed. */
		UNAVAILABLE
	}

	private final Supplier<NoJumpDelaySettings> settings;
	private final Supplier<Optional<EditableSettings>> editable;
	private Scene scene = Scene.NONE;
	private boolean allowedWorldJoinedSinceStart = false;

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle key and the reset rules change right now, or none if nothing may change
	 *                 them
	 */
	public JumpDelayController(final Supplier<NoJumpDelaySettings> settings,
			final Supplier<Optional<EditableSettings>> editable) {
		this.settings = settings;
		this.editable = editable;
	}

	public Scene scene() {
		return this.scene;
	}

	/**
	 * Called when the player joins a world. On an allowed scene, restores the scene's default state if a reset rule
	 * applies: always with "reset on world exit", and for the first allowed world since the game started with
	 * "reset on game exit". Applying the reset on join instead of on exit lets it pick the next scene's default and
	 * also works after a crash. Disabled mode and settings without scene rules change nothing.
	 */
	public void onJoin(final Scene scene) {
		this.scene = scene;
		if (!this.isAllowed()) {
			return;
		}

		boolean firstWorld = !this.allowedWorldJoinedSinceStart;
		this.allowedWorldJoinedSinceStart = true;
		Optional<EditableSettings> editable = this.editable.get();
		if (!editable.isPresent()) {
			return;
		}
		EditableSettings settings = editable.get();
		SceneRules rules = settings.sceneRules();
		if (rules != null && (rules.resetOnWorldExit() || (rules.resetOnGameExit() && firstWorld))) {
			settings.setEnabled(scene.kind() == Scene.Kind.SINGLEPLAYER
					? rules.singleplayerDefault()
					: rules.multiplayerDefault());
		}
	}

	public void onDisconnect() {
		this.scene = Scene.NONE;
	}

	/**
	 * Returns whether the local player's jump cooldown should be removed now.
	 */
	public boolean isActive() {
		NoJumpDelaySettings settings = this.settings.get();
		return settings.enabled() && this.isAllowed(settings);
	}

	/**
	 * Returns whether the multiplayer rules allow the feature in the current scene.
	 */
	public boolean isAllowed() {
		return this.isAllowed(this.settings.get());
	}

	private boolean isAllowed(final NoJumpDelaySettings settings) {
		switch (this.scene.kind()) {
			case SINGLEPLAYER:
				return true;
			case MULTIPLAYER:
				SceneRules rules = settings.sceneRules();
				if (rules == null) {
					return true;
				}
				switch (rules.multiplayerMode()) {
					case WHITELIST:
						return isListed(rules.servers(), this.scene.address());
					case BLACKLIST:
						return !isListed(rules.servers(), this.scene.address());
					case DISABLED:
					default:
						return false;
				}
			case NONE:
			default:
				return false;
		}
	}

	/**
	 * Flips and saves the toggle state in the settings of the configuration mode. Disabled mode changes nothing, and
	 * the state stays unchanged on a server the multiplayer rules rule out.
	 */
	public ToggleResult toggle() {
		Optional<EditableSettings> editable = this.editable.get();
		if (!editable.isPresent()) {
			return ToggleResult.UNAVAILABLE;
		}
		if (this.scene.kind() == Scene.Kind.MULTIPLAYER && !this.isAllowed()) {
			return ToggleResult.BLOCKED;
		}
		EditableSettings settings = editable.get();
		boolean enabled = !settings.enabled();
		settings.setEnabled(enabled);
		return enabled ? ToggleResult.ENABLED : ToggleResult.DISABLED;
	}

	private static boolean isListed(final List<String> servers, final String address) {
		if (address == null) {
			return false;
		}
		for (String entry : servers) {
			if (ServerAddresses.matches(entry, address)) {
				return true;
			}
		}
		return false;
	}
}
