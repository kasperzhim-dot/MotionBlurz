package dev.motionblurz.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.motionblurz.BlurPass;
import dev.motionblurz.MotionBlur;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Shadow @Final private RenderTarget mainRenderTarget;
	@Shadow @Final private CrossFrameResourcePool resourcePool;

	@Unique
	private final Matrix4f motionblurz$projection = new Matrix4f();

	// grab the world projection, including view bobbing
	@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
	private Matrix4f motionblurz$keepProjection(Matrix4f projection) {
		motionblurz$projection.set(projection);
		return projection;
	}

	// the world is drawn, the hand and HUD are not yet, so they stay sharp
	@Inject(method = "render3dHud", at = @At("HEAD"))
	private void motionblurz$blur(CameraRenderState camera, PlayerRenderState player, OptionsRenderState options, boolean consistentDepthRequired, CallbackInfo ci) {
		if (!camera.isPanoramicMode) {
			BlurPass.target = mainRenderTarget;
			BlurPass.allocator = resourcePool;
			MotionBlur.render(camera.pos, camera.viewRotationMatrix, motionblurz$projection, camera.cameraEntityPartialTicks);
		}
	}
}
