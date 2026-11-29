package com.urntt.nojumpdelay.config;

import com.urntt.nojumpdelay.NoJumpDelay;
import com.urntt.nojumpdelay.Texts;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;

/**
 * Configuration screen built from vanilla widgets, laid out like vanilla's video settings: a scrolling list of
 * full-width buttons under section headers. Every change is saved immediately.
 */
public final class NoJumpDelayConfigScreen extends GuiScreen {
	private static final String TITLE_KEY = "options.nojumpdelay.title";
	private static final int DONE_BUTTON_ID = 200;
	private static final int ROW_WIDTH = 310;
	private static final int ROW_HEIGHT = 25;
	private static final int BUTTON_HEIGHT = 20;
	private static final int LIST_TOP = 32;
	private static final int LIST_BOTTOM_MARGIN = 32;
	private static final int TITLE_Y = 15;
	private static final int TOOLTIP_WIDTH = 200;
	private static final int WHITE = 0xFFFFFF;

	private final GuiScreen parent;
	private OptionList optionList;

	/**
	 * Creates the screen. Forge's mod list calls this constructor reflectively.
	 *
	 * @param parent the screen to return to, or {@code null} to return to the game
	 */
	public NoJumpDelayConfigScreen(final GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		NoJumpDelayConfig config = NoJumpDelay.config();
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(DONE_BUTTON_ID, this.width / 2 - 100, this.height - 27, I18n.format("gui.done")));

		List<Entry> entries = new ArrayList<>();
		entries.add(new HeaderEntry("options.nojumpdelay.section.current"));
		entries.add(new BooleanEntry(NoJumpDelay.FEATURE_NAME_KEY, config::isEnabled, config::setEnabled));

		entries.add(new HeaderEntry("options.nojumpdelay.section.defaults"));
		entries.add(new BooleanEntry("options.nojumpdelay.singleplayer_default", config::singleplayerDefault,
				config::setSingleplayerDefault));
		entries.add(new BooleanEntry("options.nojumpdelay.multiplayer_default", config::multiplayerDefault,
				config::setMultiplayerDefault));

		entries.add(new HeaderEntry("options.nojumpdelay.section.reset"));
		entries.add(new BooleanEntry("options.nojumpdelay.reset_on_world_exit", config::resetOnWorldExit,
				config::setResetOnWorldExit));
		entries.add(new BooleanEntry("options.nojumpdelay.reset_on_game_exit", config::resetOnGameExit,
				config::setResetOnGameExit));

		entries.add(new HeaderEntry("options.nojumpdelay.section.multiplayer"));
		entries.add(new MultiplayerModeEntry(config));
		entries.add(new ActionEntry("options.nojumpdelay.edit_servers",
				() -> this.mc.displayGuiScreen(new ServerListScreen(this, config))));

		this.optionList = new OptionList(entries);
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		this.optionList.handleMouseInput();
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.optionList.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	protected void mouseReleased(final int mouseX, final int mouseY, final int state) {
		super.mouseReleased(mouseX, mouseY, state);
		this.optionList.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		if (button.enabled && button.id == DONE_BUTTON_ID) {
			this.close();
		}
	}

	@Override
	protected void keyTyped(final char typedChar, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.close();
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		this.drawDefaultBackground();
		this.optionList.drawScreen(mouseX, mouseY, partialTicks);
		this.drawCenteredString(this.fontRendererObj, I18n.format(TITLE_KEY), this.width / 2, TITLE_Y, WHITE);
		super.drawScreen(mouseX, mouseY, partialTicks);

		String tooltipKey = this.hoveredTooltipKey(mouseX, mouseY);
		if (tooltipKey != null) {
			this.drawHoveringText(this.fontRendererObj.listFormattedStringToWidth(I18n.format(tooltipKey), TOOLTIP_WIDTH),
					mouseX, mouseY);
		}
	}

	private void close() {
		this.mc.displayGuiScreen(this.parent);
	}

	/** Returns the tooltip of the button under the mouse, or {@code null} if there is none. */
	private String hoveredTooltipKey(final int mouseX, final int mouseY) {
		if (!this.optionList.isMouseYWithinSlotBounds(mouseY)) {
			return null;
		}
		int index = this.optionList.getSlotIndexFromScreenCoords(mouseX, mouseY);
		return index >= 0 ? this.optionList.getListEntry(index).hoveredTooltipKey() : null;
	}

	private final class OptionList extends GuiListExtended {
		private final List<Entry> entries;

		private OptionList(final List<Entry> entries) {
			super(NoJumpDelayConfigScreen.this.mc, NoJumpDelayConfigScreen.this.width, NoJumpDelayConfigScreen.this.height,
					LIST_TOP, NoJumpDelayConfigScreen.this.height - LIST_BOTTOM_MARGIN, ROW_HEIGHT);
			this.entries = entries;
		}

		@Override
		public Entry getListEntry(final int index) {
			return this.entries.get(index);
		}

		@Override
		protected int getSize() {
			return this.entries.size();
		}

		@Override
		public int getListWidth() {
			return ROW_WIDTH;
		}

		@Override
		protected int getScrollBarX() {
			return this.width / 2 + ROW_WIDTH / 2 + 10;
		}
	}

	private abstract static class Entry implements GuiListExtended.IGuiListEntry {
		/** Translation key of the tooltip for the mouse position last drawn, or {@code null} for none. */
		String hoveredTooltipKey() {
			return null;
		}

		@Override
		public void setSelected(final int slotIndex, final int x, final int y) {
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			return false;
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
		}
	}

	private final class HeaderEntry extends Entry {
		private final String key;

		private HeaderEntry(final String key) {
			this.key = key;
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			String text = EnumChatFormatting.BOLD + I18n.format(this.key);
			int textY = y + (BUTTON_HEIGHT - NoJumpDelayConfigScreen.this.fontRendererObj.FONT_HEIGHT) / 2 + 1;
			NoJumpDelayConfigScreen.this.drawCenteredString(NoJumpDelayConfigScreen.this.fontRendererObj, text,
					NoJumpDelayConfigScreen.this.width / 2, textY, WHITE);
		}
	}

	/** A row holding one full-width button. */
	private abstract class ButtonEntry extends Entry {
		private final GuiButton button = new GuiButton(0, 0, 0, ROW_WIDTH, BUTTON_HEIGHT, "");

		/** The button's current text. */
		abstract String label();

		/** Translation key of the button's tooltip. */
		abstract String tooltipKey();

		abstract void onPress();

		@Override
		String hoveredTooltipKey() {
			return this.button.isMouseOver() ? this.tooltipKey() : null;
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			this.button.xPosition = NoJumpDelayConfigScreen.this.width / 2 - ROW_WIDTH / 2;
			this.button.yPosition = y;
			this.button.displayString = this.label();
			this.button.drawButton(NoJumpDelayConfigScreen.this.mc, mouseX, mouseY);
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			if (mouseButton == 0 && this.button.mousePressed(NoJumpDelayConfigScreen.this.mc, mouseX, mouseY)) {
				this.button.playPressSound(NoJumpDelayConfigScreen.this.mc.getSoundHandler());
				this.onPress();
				return true;
			}
			return false;
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
			this.button.mouseReleased(x, y);
		}
	}

	/** An on/off option whose tooltip is the translation of {@code captionKey + ".tooltip"}. */
	private final class BooleanEntry extends ButtonEntry {
		private final String captionKey;
		private final BooleanSupplier getter;
		private final Consumer<Boolean> setter;

		private BooleanEntry(final String captionKey, final BooleanSupplier getter, final Consumer<Boolean> setter) {
			this.captionKey = captionKey;
			this.getter = getter;
			this.setter = setter;
		}

		@Override
		String label() {
			return Texts.optionStatus(this.captionKey, this.getter.getAsBoolean());
		}

		@Override
		String tooltipKey() {
			return this.captionKey + ".tooltip";
		}

		@Override
		void onPress() {
			this.setter.accept(!this.getter.getAsBoolean());
		}
	}

	/** Cycles through the multiplayer modes; the tooltip describes the selected one. */
	private final class MultiplayerModeEntry extends ButtonEntry {
		private static final String CAPTION_KEY = "options.nojumpdelay.multiplayer_mode";

		private final NoJumpDelayConfig config;

		private MultiplayerModeEntry(final NoJumpDelayConfig config) {
			this.config = config;
		}

		@Override
		String label() {
			return Texts.labelled(CAPTION_KEY, I18n.format(this.config.multiplayerMode().labelKey()));
		}

		@Override
		String tooltipKey() {
			return this.config.multiplayerMode().descriptionKey();
		}

		@Override
		void onPress() {
			this.config.setMultiplayerMode(this.config.multiplayerMode().next());
		}
	}

	/** A button that runs an action; the tooltip is the translation of {@code key + ".tooltip"}. */
	private final class ActionEntry extends ButtonEntry {
		private final String key;
		private final Runnable action;

		private ActionEntry(final String key, final Runnable action) {
			this.key = key;
			this.action = action;
		}

		@Override
		String label() {
			return I18n.format(this.key);
		}

		@Override
		String tooltipKey() {
			return this.key + ".tooltip";
		}

		@Override
		void onPress() {
			this.action.run();
		}
	}
}
