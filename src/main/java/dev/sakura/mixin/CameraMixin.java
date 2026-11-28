package dev.sakura.mixin;

import dev.sakura.module.impl.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: divides the world FOV computed by Camera#calculateFov (private in 26.3). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void sakura$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
		double f = Zoom.factor();
		if (f > 1.0) cir.setReturnValue((float) (cir.getReturnValueF() / f));
	}
}
