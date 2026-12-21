package com.fastsky.mixin;

import com.fastsky.FastSkyBootstrap;
import java.io.InputStream;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class SkyRenderMixin {
    @Shadow
    private Minecraft minecraft;

    private InputStream fastsky$open(String path) {
        try {
            Object resource = this.minecraft.getResourceManager().getResource(new Identifier(path));
            if (resource == null) {
                return null;
            }
            for (Method m : resource.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && InputStream.class.isAssignableFrom(m.getReturnType())) {
                    return (InputStream) m.invoke(resource);
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    @Inject(method = "renderWorld(FJ)V", at = @At("RETURN"))
    private void fastsky$renderAfterWorld(float tickDelta, long limitTime, CallbackInfo ci) {
        if (this.minecraft != null && this.minecraft.world != null) {
            int key = System.identityHashCode(this.minecraft.getResourceManager());
            FastSkyBootstrap.ensureLoaded(key, this::fastsky$open);
            int timeOfDay = (int) (this.minecraft.world.getTimeOfDay() % 24000L);
            FastSkyBootstrap.draw(timeOfDay, tickDelta);
        }
    }
}
