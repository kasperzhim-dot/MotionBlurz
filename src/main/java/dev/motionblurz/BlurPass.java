package dev.motionblurz;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import dev.motionblurz.mixin.PostChainAccessor;
import dev.motionblurz.mixin.PostPassAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

import java.util.Map;

/** Runs the post effects and fills their settings in every frame. */
public final class BlurPass {
	public static RenderTarget target;
	public static GraphicsResourceAllocator allocator;

	private static final Identifier SMOOTH = MotionBlurz.id("smooth");
	private static final Identifier TRAIL = MotionBlurz.id("trail");
	private static final int SMOOTH_SIZE = new Std140SizeCalculator()
			.putMat4f().putMat4f().putMat4f().putVec4().putVec4().putVec4().putVec4().get();
	private static final int TRAIL_SIZE = new Std140SizeCalculator().putVec4().get();

	private static GpuBuffer smoothBuffer;
	private static GpuBuffer trailBuffer;
	private static int trailWidth, trailHeight;

	static void smooth(Config c, Matrix4f toLast, Matrix4f toLastTurnOnly, Matrix4f toWorld,
			@Nullable AABB body, float shutter, float speedBlur) {
		PostChain chain = chain(SMOOTH);
		if (chain == null) {
			return;
		}
		Map<String, GpuBuffer> uniforms = uniforms(chain);
		if (uniforms.get("BlurConfig") != smoothBuffer) {
			smoothBuffer = buffer(uniforms, "BlurConfig", SMOOTH_SIZE);
		}
		try (MemoryStack stack = MemoryStack.stackPush()) {
			Std140Builder b = Std140Builder.onStack(stack, SMOOTH_SIZE)
					.putMat4f(toLast).putMat4f(toLastTurnOnly).putMat4f(toWorld);
			if (body == null) {
				b.putVec4(0, 0, 0, 0).putVec4(0, 0, 0, 0);
			} else {
				b.putVec4((float) body.minX, (float) body.minY, (float) body.minZ, 1)
						.putVec4((float) body.maxX, (float) body.maxY, (float) body.maxZ, 0);
			}
			b.putVec4(shutter * c.turnBlur / 100f, shutter * c.moveBlur / 100f, speedBlur, c.maxLength / 100f);
			b.putVec4(c.quality, c.softness / 100f, c.sharpCenter / 100f, c.deadzone + (c.dithering ? 0 : 1000));
			RenderSystem.getDevice().createCommandEncoder().writeToBuffer(smoothBuffer.slice(), b.get());
		}
		chain.process(target, allocator);
	}

	static void trail(float keep) {
		PostChain chain = chain(TRAIL);
		if (chain == null) {
			return;
		}
		Map<String, GpuBuffer> uniforms = uniforms(chain);
		// a new chain or a resized window has nothing valid to blend with yet
		if (uniforms.get("TrailConfig") != trailBuffer) {
			trailBuffer = buffer(uniforms, "TrailConfig", TRAIL_SIZE);
			keep = 0;
		}
		if (trailWidth != target.width || trailHeight != target.height) {
			trailWidth = target.width;
			trailHeight = target.height;
			keep = 0;
		}
		try (MemoryStack stack = MemoryStack.stackPush()) {
			Std140Builder b = Std140Builder.onStack(stack, TRAIL_SIZE).putVec4(keep, 0, 0, 0);
			RenderSystem.getDevice().createCommandEncoder().writeToBuffer(trailBuffer.slice(), b.get());
		}
		chain.process(target, allocator);
	}

	private static @Nullable PostChain chain(Identifier id) {
		return Minecraft.getInstance().getShaderManager().getPostChain(id, LevelTargetBundle.MAIN_TARGETS);
	}

	private static Map<String, GpuBuffer> uniforms(PostChain chain) {
		return ((PostPassAccessor) ((PostChainAccessor) chain).motionblurz$passes().getFirst()).motionblurz$uniforms();
	}

	/** Swaps the pass's read-only uniform buffer for one we can write to. */
	private static GpuBuffer buffer(Map<String, GpuBuffer> uniforms, String name, int size) {
		GpuBuffer created = RenderSystem.getDevice().createBuffer(() -> "MotionBlurz " + name,
				GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, size);
		GpuBuffer old = uniforms.put(name, created);
		if (old != null) {
			old.close();
		}
		return created;
	}
}
