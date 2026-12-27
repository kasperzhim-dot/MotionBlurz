package dev.motionblurz;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** All settings. Saved to config/motionblurz.json. Percent values are whole numbers. */
public class Config {
	public enum Style { SMOOTH, TRAIL }

	public boolean enabled = true;
	public Style style = Style.SMOOTH;

	// both styles
	public int strength = 100;
	public boolean fpsIndependent = true;
	public boolean blurInMenus = false;
	public boolean offWithShaders = true;

	// smooth style
	public int turnBlur = 100;
	public int moveBlur = 60;
	public int speedBlur = 25;
	public int quality = 24;
	public int maxLength = 15;
	public int sharpCenter = 8;
	public int softness = 60;
	public int deadzone = 1;
	public boolean dithering = true;
	public boolean thirdPerson = true;

	// trail style
	public int trailAmount = 45;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	public static Config get() {
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("motionblurz.json");
	}

	public static void load() {
		try {
			if (Files.exists(file())) {
				Config loaded = GSON.fromJson(Files.readString(file()), Config.class);
				if (loaded != null) {
					instance = loaded.clamp();
				}
			}
		} catch (IOException | RuntimeException e) {
			LoggerFactory.getLogger(MotionBlurz.ID).warn("Couldn't read the config, using defaults", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(file(), GSON.toJson(instance));
		} catch (IOException e) {
			LoggerFactory.getLogger(MotionBlurz.ID).warn("Couldn't save the config", e);
		}
	}

	private Config clamp() {
		if (style == null) style = Style.SMOOTH;
		strength = Math.clamp(strength, 0, 200);
		turnBlur = Math.clamp(turnBlur, 0, 100);
		moveBlur = Math.clamp(moveBlur, 0, 100);
		speedBlur = Math.clamp(speedBlur, 0, 100);
		quality = Math.clamp(quality, 4, 48);
		maxLength = Math.clamp(maxLength, 2, 30);
		sharpCenter = Math.clamp(sharpCenter, 0, 50);
		softness = Math.clamp(softness, 0, 100);
		deadzone = Math.clamp(deadzone, 0, 20);
		trailAmount = Math.clamp(trailAmount, 0, 90);
		return this;
	}

	public enum Preset {
		//      style         str turn move speed qual len sharp soft trail
		SUBTLE(Style.SMOOTH,   60,  80,  30,   0,  16,  8,  12,  70, 45),
		SMOOTH(Style.SMOOTH,  100, 100,  60,  25,  24, 15,   8,  60, 45),
		CINEMATIC(Style.SMOOTH, 160, 100, 100, 50,  40, 25,   0,  80, 45),
		PVP(Style.SMOOTH,      70, 100,   0,   0,  20, 10,  22,  50, 45);

		private final Style style;
		private final int[] v;

		Preset(Style style, int... v) {
			this.style = style;
			this.v = v;
		}

		public void apply(Config c) {
			c.style = style;
			c.strength = v[0];
			c.turnBlur = v[1];
			c.moveBlur = v[2];
			c.speedBlur = v[3];
			c.quality = v[4];
			c.maxLength = v[5];
			c.sharpCenter = v[6];
			c.softness = v[7];
			c.trailAmount = v[8];
		}
	}

	public static void reset() {
		instance = new Config();
	}
}
