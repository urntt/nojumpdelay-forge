package com.urntt.nojumpdelay.config;

import com.urntt.nojumpdelay.NoJumpDelay;
import com.urntt.nojumpdelay.Texts;
import com.urntt.nojumpdelay.compat.OneConfigBridge;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;

/**
 * The configuration screen, built from vanilla widgets and laid out like vanilla's video settings: a scrolling list
 * of buttons under section headers, one full-width button or two half-width buttons per row. The mode button comes
 * first. The settings below it can only be edited in custom mode; otherwise they are greyed out and show the values
 * that currently apply. OneConfig mode has no defaults, reset rules, or multiplayer rules, so their sections are left
 * out there. Every change is saved immediately.
 */
public final class NoJumpDelayConfigScreen extends GuiScreen {
	private static final int DONE_BUTTON_ID = 200;
	private static final int ROW_WIDTH = 310;
	private static final int HALF_WIDTH = 150;
	/** Horizontal distance from the left edge of one half-width button to the next, which leaves a 10-pixel gap. */
	private static final int HALF_STEP = ROW_WIDTH - HALF_WIDTH;
	private static final int ROW_HEIGHT = 25;
	private static final int BUTTON_HEIGHT = 20;
	private static final int LIST_TOP = 32;
	private static final int LIST_BOTTOM_MARGIN = 32;
	private static final int TITLE_Y = 15;
	private static final int TOOLTIP_WIDTH = 220;
	private static final int WHITE = 0xFFFFFF;

	private final GuiScreen parent;
	private final NoJumpDelayConfig config = NoJumpDelay.config();
	/** The buttons in the list by the translation key of their caption. */
	private final Map<String, GuiButton> buttons = new LinkedHashMap<>();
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
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(DONE_BUTTON_ID, this.width / 2 - 100, this.height - 27, I18n.format("gui.done")));
		this.buttons.clear();

		ConfigMode mode = this.config.effectiveMode();
		boolean editable = mode == ConfigMode.CUSTOM;
		NoJumpDelaySettings shown = this.config.effective();

		List<Entry> entries = new ArrayList<>();
		entries.add(this.row(new ModeOption(mode)));
		if (mode == ConfigMode.ONECONFIG) {
			entries.add(this.row(new ActionOption(SettingKeys.OPEN_ONECONFIG, Collections.<String>emptyList(), true,
					OneConfigBridge::openOneConfig)));
		}

		entries.add(new HeaderEntry(SettingKeys.SECTION_CURRENT));
		entries.add(this.row(new BooleanOption(SettingKeys.ENABLED, shown.enabled(), editable, this.config::setEnabled)));

		SceneRules rules = shown.sceneRules();
		if (rules != null) {
			this.addSceneRules(entries, rules, editable);
		}
		this.optionList = new OptionList(entries);
	}

	/** Adds the defaults, the reset rules, and the multiplayer rules, which OneConfig mode does not have. */
	private void addSceneRules(final List<Entry> entries, final SceneRules rules, final boolean editable) {
		entries.add(new HeaderEntry(SettingKeys.SECTION_DEFAULTS));
		entries.add(this.row(
				new BooleanOption(SettingKeys.SINGLEPLAYER_DEFAULT, rules.singleplayerDefault(), editable,
						this.config::setSingleplayerDefault),
				new BooleanOption(SettingKeys.MULTIPLAYER_DEFAULT, rules.multiplayerDefault(), editable,
						this.config::setMultiplayerDefault)));

		entries.add(new HeaderEntry(SettingKeys.SECTION_RESET));
		entries.add(this.row(
				new BooleanOption(SettingKeys.RESET_ON_WORLD_EXIT, rules.resetOnWorldExit(), editable,
						this.config::setResetOnWorldExit),
				new BooleanOption(SettingKeys.RESET_ON_GAME_EXIT, rules.resetOnGameExit(), editable,
						this.config::setResetOnGameExit)));

		entries.add(new HeaderEntry(SettingKeys.SECTION_MULTIPLAYER));
		entries.add(this.row(
				new MultiplayerModeOption(rules.multiplayerMode(), editable),
				new ActionOption(SettingKeys.EDIT_SERVERS,
						Collections.singletonList(SettingKeys.EDIT_SERVERS + SettingKeys.DESCRIPTION), editable,
						() -> this.mc.displayGuiScreen(new ServerListScreen(this, this.config)))));
	}

	private RowEntry row(final Option... options) {
		for (Option option : options) {
			option.button.width = options.length == 1 ? ROW_WIDTH : HALF_WIDTH;
			this.buttons.put(option.key, option.button);
		}
		return new RowEntry(Arrays.asList(options));
	}

	/** The buttons in the list by the translation key of their caption, so the game test can inspect them. */
	Map<String, GuiButton> buttons() {
		return Collections.unmodifiableMap(this.buttons);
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
		this.drawCenteredString(this.fontRendererObj, I18n.format(SettingKeys.TITLE), this.width / 2, TITLE_Y, WHITE);
		super.drawScreen(mouseX, mouseY, partialTicks);

		List<String> tooltip = this.hoveredTooltip(mouseX, mouseY);
		if (!tooltip.isEmpty()) {
			this.drawHoveringText(tooltip, mouseX, mouseY);
		}
	}

	private void close() {
		this.mc.displayGuiScreen(this.parent);
	}

	/** Returns the wrapped tooltip lines of the button under the mouse, or an empty list if there are none. */
	private List<String> hoveredTooltip(final int mouseX, final int mouseY) {
		if (!this.optionList.isMouseYWithinSlotBounds(mouseY)) {
			return Collections.emptyList();
		}
		int index = this.optionList.getSlotIndexFromScreenCoords(mouseX, mouseY);
		if (index < 0) {
			return Collections.emptyList();
		}
		List<String> paragraphs = this.optionList.getListEntry(index).hoveredTooltip();
		List<String> lines = new ArrayList<>();
		for (String paragraph : paragraphs) {
			if (!lines.isEmpty()) {
				lines.add("");
			}
			lines.addAll(this.fontRendererObj.listFormattedStringToWidth(I18n.format(paragraph), TOOLTIP_WIDTH));
		}
		return lines;
	}

	/** Translation keys of the paragraphs that describe a multiplayer mode, followed by the anti-cheat warning. */
	private static List<String> withWarning(final String descriptionKey) {
		return Arrays.asList(descriptionKey, SettingKeys.MULTIPLAYER_WARNING);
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
		/** Translation keys of the tooltip paragraphs for the mouse position last drawn; empty for none. */
		List<String> hoveredTooltip() {
			return Collections.emptyList();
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

	/** A row of one full-width or two half-width buttons. */
	private final class RowEntry extends Entry {
		private final List<Option> options;

		private RowEntry(final List<Option> options) {
			this.options = options;
		}

		@Override
		List<String> hoveredTooltip() {
			for (Option option : this.options) {
				if (option.button.isMouseOver()) {
					return option.tooltip();
				}
			}
			return Collections.emptyList();
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			int left = NoJumpDelayConfigScreen.this.width / 2 - ROW_WIDTH / 2;
			for (int i = 0; i < this.options.size(); i++) {
				GuiButton button = this.options.get(i).button;
				button.xPosition = left + i * HALF_STEP;
				button.yPosition = y;
				button.displayString = this.options.get(i).label();
				button.drawButton(NoJumpDelayConfigScreen.this.mc, mouseX, mouseY);
			}
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			for (Option option : this.options) {
				// A disabled button never reports a press.
				if (mouseButton == 0 && option.button.mousePressed(NoJumpDelayConfigScreen.this.mc, mouseX, mouseY)) {
					option.button.playPressSound(NoJumpDelayConfigScreen.this.mc.getSoundHandler());
					option.press();
					return true;
				}
			}
			return false;
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
			for (Option option : this.options) {
				option.button.mouseReleased(x, y);
			}
		}
	}

	/** A button in the list, identified by the translation key of its caption. */
	private abstract static class Option {
		final String key;
		final GuiButton button = new GuiButton(0, 0, 0, ROW_WIDTH, BUTTON_HEIGHT, "");

		Option(final String key, final boolean enabled) {
			this.key = key;
			this.button.enabled = enabled;
		}

		/** The button's current text. */
		abstract String label();

		/** Translation keys of the tooltip's paragraphs. */
		abstract List<String> tooltip();

		abstract void press();
	}

	/** An on/off setting whose tooltip is the translation of {@code key + ".description"}. */
	private static final class BooleanOption extends Option {
		private final Consumer<Boolean> setter;
		private boolean value;

		BooleanOption(final String key, final boolean value, final boolean enabled, final Consumer<Boolean> setter) {
			super(key, enabled);
			this.value = value;
			this.setter = setter;
		}

		@Override
		String label() {
			return Texts.optionStatus(this.key, this.value);
		}

		@Override
		List<String> tooltip() {
			return Collections.singletonList(this.key + SettingKeys.DESCRIPTION);
		}

		@Override
		void press() {
			this.value = !this.value;
			this.setter.accept(this.value);
		}
	}

	/** A button that runs an action. */
	private static final class ActionOption extends Option {
		private final List<String> tooltip;
		private final Runnable action;

		ActionOption(final String key, final List<String> tooltip, final boolean enabled, final Runnable action) {
			super(key, enabled);
			this.tooltip = tooltip;
			this.action = action;
		}

		@Override
		String label() {
			return I18n.format(this.key);
		}

		@Override
		List<String> tooltip() {
			return this.tooltip;
		}

		@Override
		void press() {
			this.action.run();
		}
	}

	/** Cycles through the multiplayer modes; the tooltip describes the selected one and warns about anti-cheat. */
	private final class MultiplayerModeOption extends Option {
		private MultiplayerMode value;

		MultiplayerModeOption(final MultiplayerMode value, final boolean enabled) {
			super(SettingKeys.MULTIPLAYER_MODE, enabled);
			this.value = value;
		}

		@Override
		String label() {
			return Texts.labelled(this.key, I18n.format(this.value.labelKey()));
		}

		@Override
		List<String> tooltip() {
			return withWarning(this.value.descriptionKey());
		}

		@Override
		void press() {
			this.value = this.value.next();
			NoJumpDelayConfigScreen.this.config.setMultiplayerMode(this.value);
		}
	}

	/**
	 * Cycles through the configuration modes that are offered: OneConfig only while it is installed. Choosing a mode
	 * stores it and lays the screen out again, because the settings below change their values and whether they can be
	 * edited.
	 */
	private final class ModeOption extends Option {
		private final ConfigMode value;

		ModeOption(final ConfigMode value) {
			super(SettingKeys.MODE, true);
			this.value = value;
		}

		@Override
		String label() {
			return Texts.labelled(this.key, I18n.format(this.value.labelKey()));
		}

		@Override
		List<String> tooltip() {
			NoJumpDelayConfig config = NoJumpDelayConfigScreen.this.config;
			if (config.storedMode() == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable()) {
				return Collections.singletonList(SettingKeys.ONECONFIG_MISSING);
			}
			// OneConfig mode has no multiplayer rules, so it warns like the multiplayer mode does.
			return this.value == ConfigMode.ONECONFIG
					? withWarning(this.value.descriptionKey())
					: Collections.singletonList(this.value.descriptionKey());
		}

		@Override
		void press() {
			List<ConfigMode> offered = OneConfigBridge.isAvailable()
					? Arrays.asList(ConfigMode.values())
					: Arrays.asList(ConfigMode.DISABLED, ConfigMode.CUSTOM);
			ConfigMode next = offered.get((offered.indexOf(this.value) + 1) % offered.size());
			NoJumpDelayConfigScreen.this.config.setMode(next);
			NoJumpDelayConfigScreen.this.mc.displayGuiScreen(new NoJumpDelayConfigScreen(NoJumpDelayConfigScreen.this.parent));
		}
	}
}
