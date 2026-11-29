package com.urntt.nojumpdelay;

import com.urntt.nojumpdelay.config.NoJumpDelayConfig;

/**
 * Decides whether the jump cooldown is removed right now, from the configuration and the current {@link Scene}.
 * It is the only place that combines the toggle state, the defaults, the reset rules, and the multiplayer rules.
 */
public final class JumpDelayController {
	/** Outcome of {@link #toggle()}. */
	public enum ToggleResult {
		ENABLED,
		DISABLED,
		/** The current server is not allowed, so the toggle state was left unchanged. */
		BLOCKED
	}

	private final NoJumpDelayConfig config;
	private Scene scene = Scene.NONE;
	private boolean allowedWorldJoinedSinceStart = false;

	public JumpDelayController(final NoJumpDelayConfig config) {
		this.config = config;
	}

	public Scene scene() {
		return this.scene;
	}

	/**
	 * Called when the player joins a world. On an allowed scene, restores the scene's default state if a reset rule
	 * applies: always with "reset on world exit", and for the first allowed world since the game started with
	 * "reset on game exit". Applying the reset on join instead of on exit lets it pick the next scene's default and
	 * also works after a crash.
	 */
	public void onJoin(final Scene scene) {
		this.scene = scene;
		if (!this.isAllowed()) {
			return;
		}

		boolean firstWorld = !this.allowedWorldJoinedSinceStart;
		this.allowedWorldJoinedSinceStart = true;
		if (this.config.resetOnWorldExit() || (this.config.resetOnGameExit() && firstWorld)) {
			this.config.setEnabled(this.defaultFor(scene));
		}
	}

	public void onDisconnect() {
		this.scene = Scene.NONE;
	}

	/**
	 * Returns whether the local player's jump cooldown should be removed now.
	 */
	public boolean isActive() {
		return this.config.isEnabled() && this.isAllowed();
	}

	/**
	 * Returns whether the multiplayer rules allow the feature in the current scene.
	 */
	public boolean isAllowed() {
		switch (this.scene.kind()) {
			case SINGLEPLAYER:
				return true;
			case MULTIPLAYER:
				switch (this.config.multiplayerMode()) {
					case WHITELIST:
						return this.isListed(this.scene.address());
					case BLACKLIST:
						return !this.isListed(this.scene.address());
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
	 * Flips and saves the toggle state, unless the current server is not allowed.
	 */
	public ToggleResult toggle() {
		if (this.scene.kind() == Scene.Kind.MULTIPLAYER && !this.isAllowed()) {
			return ToggleResult.BLOCKED;
		}
		boolean enabled = !this.config.isEnabled();
		this.config.setEnabled(enabled);
		return enabled ? ToggleResult.ENABLED : ToggleResult.DISABLED;
	}

	private boolean defaultFor(final Scene scene) {
		return scene.kind() == Scene.Kind.SINGLEPLAYER ? this.config.singleplayerDefault() : this.config.multiplayerDefault();
	}

	private boolean isListed(final String address) {
		if (address == null) {
			return false;
		}
		for (String entry : this.config.servers()) {
			if (ServerAddresses.matches(entry, address)) {
				return true;
			}
		}
		return false;
	}
}
