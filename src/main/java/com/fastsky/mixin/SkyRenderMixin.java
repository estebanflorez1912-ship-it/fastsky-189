package com.fastsky.mixin;

import com.fastsky.FastSkyBootstrap;
import java.io.InputStream;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class SkyRenderMixin {
    private InputStream fastsky$open(String path) {
        try {
            Minecraft mc = (Minecraft) (Object) this;
            String clean = path.startsWith("assets/minecraft/")
                ? path.substring("assets/minecraft/".length())
                : path;
            Object resource = mc.getResourceManager().getResource(new Identifier(clean));
            if (resource == null) {
                return null;
            }
            for (Method m : resource.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && InputStream.class.isAssignableFrom(m.getReturnType())) {
                    m.setAccessible(true);
                    return (InputStream) m.invoke(resource);
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    @Inject(method = "runGameLoop", at = @At("RETURN"), require = 0)
    private void fastsky$afterLoop(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.world != null) {
            int key = System.identityHashCode(mc.getResourceManager());
            FastSkyBootstrap.ensureLoaded(key, this::fastsky$open);
            int timeOfDay = (int) (mc.world.getTimeOfDay() % 24000L);
            FastSkyBootstrap.draw(timeOfDay, 0f);
        }
    }
}
