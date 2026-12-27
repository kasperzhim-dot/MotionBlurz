package dev.motionblurz;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Works out how the camera moved since the last frame and hands that to the shader. */
public final class MotionBlur {
	private static final float REFERENCE_FRAME = 1 / 60f;
	private static final float SPEED_BLUR_START = 9; // blocks per second, above sprint jumping
	private static final float SPEED_BLUR_FULL = 34;

	private static final Matrix4f viewProjection = new Matrix4f();
	private static final Matrix4f lastViewProjection = new Matrix4f();
	private static final Matrix4f toWorld = new Matrix4f();
	private static final Matrix4f toLast = new Matrix4f();
	private static final Matrix4f toLastTurnOnly = new Matrix4f();
	private static Vec3 lastPos = Vec3.ZERO;
	private static ClientLevel lastLevel;
	private static CameraType lastCameraType;
	private static long lastFrame;
	private static float speed;
	private static boolean hasHistory;

	public static void render(Vec3 pos, Matrix4f view, Matrix4f projection, float partialTick) {
		Config c = Config.get();
		Minecraft client = Minecraft.getInstance();
		if (!c.enabled || c.strength == 0 && c.style == Config.Style.SMOOTH
				|| !c.blurInMenus && client.gui.screen() != null
				|| c.offWithShaders && ShaderPacks.inUse()) {
			hasHistory = false;
			return;
		}

		CameraType cameraType = client.options.getCameraType();
		long now = System.nanoTime();
		float seconds = Math.max((now - lastFrame) / 1e9f, 0.0005f);
		Vec3 moved = pos.subtract(lastPos);
		viewProjection.set(projection).mul(view);

		// teleports, world changes, perspective switches and long stalls aren't motion
		boolean cut = !hasHistory || seconds > 0.25f || moved.lengthSqr() > 64
				|| client.level != lastLevel || cameraType != lastCameraType;
		speed = cut ? 0 : Mth.lerp(Math.min(1, seconds * 8), speed, (float) moved.length() / seconds);

		if (c.style == Config.Style.TRAIL) {
			float keep = c.trailAmount / 100f;
			if (c.fpsIndependent) {
				keep = (float) Math.pow(keep, seconds / REFERENCE_FRAME);
			}
			BlurPass.trail(cut ? 0 : keep);
		} else if (!cut && (c.thirdPerson || cameraType.isFirstPerson())) {
			toWorld.set(viewProjection).invert();
			toLast.set(lastViewProjection).translate((float) moved.x, (float) moved.y, (float) moved.z).mul(toWorld);
			toLastTurnOnly.set(lastViewProjection).mul(toWorld);
			float shutter = c.strength / 100f * (c.fpsIndependent ? Math.min(REFERENCE_FRAME / seconds, 4) : 1);
			BlurPass.smooth(c, toLast, toLastTurnOnly, toWorld, bodyBox(client, cameraType, pos, partialTick),
					shutter, speedBlur(c, view, moved));
		}

		lastViewProjection.set(viewProjection);
		lastPos = pos;
		lastLevel = client.level;
		lastCameraType = cameraType;
		lastFrame = now;
		hasHistory = true;
	}

	/** Zoom-like blur at the screen edges when moving fast forwards or backwards. */
	private static float speedBlur(Config c, Matrix4f view, Vec3 moved) {
		if (speed <= SPEED_BLUR_START || c.speedBlur == 0 || moved.lengthSqr() < 1e-8) {
			return 0;
		}
		Vec3 direction = moved.normalize();
		Vector3f behind = view.positiveZ(new Vector3f());
		float straight = behind.dot((float) direction.x, (float) direction.y, (float) direction.z);
		float amount = Math.min((speed - SPEED_BLUR_START) / (SPEED_BLUR_FULL - SPEED_BLUR_START), 1);
		return amount * straight * straight * c.speedBlur / 100f * 0.3f;
	}

	/** Box around your own character and mount (camera-relative), which must stay sharp. */
	private static @Nullable AABB bodyBox(Minecraft client, CameraType type, Vec3 camera, float partialTick) {
		Entity entity = client.getCameraEntity();
		if (entity == null || type.isFirstPerson() && !entity.isPassenger()) {
			return null;
		}
		AABB box = null;
		for (Entity e = type.isFirstPerson() ? entity.getVehicle() : entity; e != null; e = e.getVehicle()) {
			AABB next = e.getBoundingBox().move(e.getPosition(partialTick).subtract(e.position()).subtract(camera));
			box = box == null ? next : box.minmax(next);
		}
		if (box == null) {
			return null;
		}
		return new AABB(box.minX - 0.5, box.minY + 0.05, box.minZ - 0.5, box.maxX + 0.5, box.maxY + 0.4, box.maxZ + 0.5);
	}
}
