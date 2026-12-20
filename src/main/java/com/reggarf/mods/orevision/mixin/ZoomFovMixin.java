package com.reggarf.mods.orevision.mixin;

import com.reggarf.mods.orevision.client.ZoomController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if >=26.1 {
/*import net.minecraft.client.Camera;

@Mixin(Camera.class)
public abstract class ZoomFovMixin {

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void orevision$applyZoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
        double factor = ZoomController.fovFactor();
        if (factor < 0.999) {
            cir.setReturnValue((float) (cir.getReturnValueF() * factor));
        }
    }
}
*///?} else {
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
public abstract class ZoomFovMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void orevision$applyZoom(Camera camera, float partialTicks, boolean useFOVSetting, CallbackInfoReturnable<Double> cir) {
        if (!useFOVSetting) return;
        double factor = ZoomController.fovFactor();
        if (factor < 0.999) {
            cir.setReturnValue(cir.getReturnValueD() * factor);
        }
    }
}
//?}
