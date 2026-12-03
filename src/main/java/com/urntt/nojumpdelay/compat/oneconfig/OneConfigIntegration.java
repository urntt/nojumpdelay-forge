package com.urntt.nojumpdelay.compat.oneconfig;

import cc.polyfrost.oneconfig.gui.OneConfigGui;
import cc.polyfrost.oneconfig.gui.pages.ModsPage;
import cc.polyfrost.oneconfig.utils.gui.GuiUtils;
import com.urntt.nojumpdelay.compat.OneConfigBridge;

/**
 * Registers the mod's settings with OneConfig. The mod only calls this when OneConfig is installed, so this package
 * is the only place that may reference OneConfig classes.
 */
public final class OneConfigIntegration {
	private OneConfigIntegration() {
	}

	public static void register() {
		final NoJumpDelayOneConfig config = new NoJumpDelayOneConfig();
		// The setting is the toggle on the mod's card, so open the mod list, where the card is, rather than the mod's
		// own page, which has no options. OneConfig's screen extends classes the build does not compile against, so
		// pass it as the Object it accepts.
		OneConfigBridge.register(() -> config, () -> GuiUtils.displayScreen((Object) new OneConfigGui(new ModsPage())));
	}
}
