package com.urntt.nojumpdelay.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import net.minecraft.client.gui.GuiButton;

/**
 * Lets the client game test, which lives in another package, inspect the configuration screen's buttons and click
 * them the way the mouse does. Call it on the client thread, after the screen has been drawn at least once, so the
 * buttons have their positions.
 */
public final class ConfigScreenAccess {
	private ConfigScreenAccess() {
	}

	/** The buttons in the screen's list by the translation key of their caption. */
	public static Map<String, GuiButton> buttons(final NoJumpDelayConfigScreen screen) {
		return screen.buttons();
	}

	/** Presses and releases the left mouse button over the center of {@code button}. */
	public static void click(final NoJumpDelayConfigScreen screen, final GuiButton button) {
		int x = button.xPosition + button.width / 2;
		int y = button.yPosition + button.height / 2;
		try {
			screen.mouseClicked(x, y, 0);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		screen.mouseReleased(x, y, 0);
	}
}
