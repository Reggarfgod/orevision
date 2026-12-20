package com.reggarf.mods.orevision.mixin;

import com.reggarf.mods.orevision.client.ZoomController;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerZoomMixin {

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void orevision$onZoomScroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        if (ZoomController.handleScroll(yOffset)) {
            ci.cancel();
        }
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void orevision$scaleZoomTurn(double movementTime, CallbackInfo ci) {
        double scale = ZoomController.sensitivityFactor();
        if (scale < 0.999) {
            this.accumulatedDX *= scale;
            this.accumulatedDY *= scale;
        }
    }
}
