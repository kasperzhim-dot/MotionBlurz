package dev.motionblurz;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public class ConfigScreen extends Screen {
	private static final int WIDTH = 150;
	private static final int ROW = 21;

	private final @Nullable Screen parent;
	private int slot;

	public ConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("screen.motionblurz.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		Config c = Config.get();
		int left = this.width / 2 - 155;

		// preset row
		int i = 0;
		for (Config.Preset preset : Config.Preset.values()) {
			addRenderableWidget(Button.builder(text("preset." + preset.name().toLowerCase(java.util.Locale.ROOT)), b -> {
				preset.apply(Config.get());
				rebuildWidgets();
			}).bounds(left + i++ * 78, 24, 76, 20).build());
		}

		slot = 0;
		toggle("enabled", () -> c.enabled, () -> c.enabled = !c.enabled);
		add(Button.builder(label("style", text("style." + c.style.name().toLowerCase(java.util.Locale.ROOT))), b -> {
			c.style = c.style == Config.Style.SMOOTH ? Config.Style.TRAIL : Config.Style.SMOOTH;
			rebuildWidgets();
		}).bounds(0, 0, WIDTH, 20).build(), "style");

		if (c.style == Config.Style.SMOOTH) {
			slider("strength", 0, 200, c.strength, "%", v -> c.strength = v);
			slider("quality", 4, 48, c.quality, "", v -> c.quality = v);
			slider("turnBlur", 0, 100, c.turnBlur, "%", v -> c.turnBlur = v);
			slider("moveBlur", 0, 100, c.moveBlur, "%", v -> c.moveBlur = v);
			slider("speedBlur", 0, 100, c.speedBlur, "%", v -> c.speedBlur = v);
			slider("maxLength", 2, 30, c.maxLength, "%", v -> c.maxLength = v);
			slider("sharpCenter", 0, 50, c.sharpCenter, "%", v -> c.sharpCenter = v);
			slider("softness", 0, 100, c.softness, "%", v -> c.softness = v);
			slider("deadzone", 0, 20, c.deadzone, " px", v -> c.deadzone = v);
			toggle("dithering", () -> c.dithering, () -> c.dithering = !c.dithering);
			toggle("thirdPerson", () -> c.thirdPerson, () -> c.thirdPerson = !c.thirdPerson);
		} else {
			slider("trailAmount", 0, 90, c.trailAmount, "%", v -> c.trailAmount = v);
		}
		toggle("fpsIndependent", () -> c.fpsIndependent, () -> c.fpsIndependent = !c.fpsIndependent);
		toggle("blurInMenus", () -> c.blurInMenus, () -> c.blurInMenus = !c.blurInMenus);
		toggle("offWithShaders", () -> c.offWithShaders, () -> c.offWithShaders = !c.offWithShaders);

		int bottom = Math.min(this.height - 23, 48 + 8 * ROW + 2);
		addRenderableWidget(Button.builder(text("reset"), b -> {
			Config.reset();
			rebuildWidgets();
		}).bounds(left, bottom, WIDTH, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(left + 160, bottom, WIDTH, 20).build());
	}

	private void add(net.minecraft.client.gui.components.AbstractWidget widget, String key) {
		widget.setX(this.width / 2 - 155 + (slot % 2) * 160);
		widget.setY(48 + (slot / 2) * ROW);
		widget.setTooltip(Tooltip.create(text(key + ".tooltip")));
		addRenderableWidget(widget);
		slot++;
	}

	private void toggle(String key, BooleanSupplier value, Runnable flip) {
		add(Button.builder(label(key, onOff(value.getAsBoolean())), b -> {
			flip.run();
			b.setMessage(label(key, onOff(value.getAsBoolean())));
		}).bounds(0, 0, WIDTH, 20).build(), key);
	}

	private void slider(String key, int min, int max, int current, String unit, IntConsumer setter) {
		add(new IntSlider(key, min, max, current, unit, setter), key);
	}

	private static Component text(String key) {
		return Component.translatable("option.motionblurz." + key);
	}

	private static Component label(String key, Component value) {
		return Component.translatable("option.motionblurz.label", text(key), value);
	}

	private static Component onOff(boolean on) {
		return on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, this.title, this.width / 2, 9, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		Config.save();
		this.minecraft.gui.setScreen(parent);
	}

	private static class IntSlider extends AbstractSliderButton {
		private final String key;
		private final int min;
		private final int max;
		private final String unit;
		private final IntConsumer setter;

		IntSlider(String key, int min, int max, int current, String unit, IntConsumer setter) {
			super(0, 0, WIDTH, 20, Component.empty(), (current - min) / (double) (max - min));
			this.key = key;
			this.min = min;
			this.max = max;
			this.unit = unit;
			this.setter = setter;
			updateMessage();
		}

		private int current() {
			return (int) Math.round(min + value * (max - min));
		}

		@Override
		protected void updateMessage() {
			// the constructor calls this once its fields are set
			setMessage(label(key, Component.literal(current() + unit)));
		}

		@Override
		protected void applyValue() {
			setter.accept(current());
		}
	}
}
