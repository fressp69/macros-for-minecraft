package dev.fressp.macros.mixin;
import dev.fressp.macros.MacrosClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method="runTick", at=@At("HEAD"))
    private void macros$frame(boolean render, CallbackInfo ci) {
        if (MacrosClient.INSTANCE != null) MacrosClient.INSTANCE.frame();
    }
    @Inject(method="setScreen", at=@At("HEAD"))
    private void macros$screen(Screen screen, CallbackInfo ci) {
        if (screen != null && MacrosClient.INSTANCE != null) MacrosClient.INSTANCE.interrupt();
    }
    @Inject(method="setWindowActive", at=@At("HEAD"))
    private void macros$focus(boolean active, CallbackInfo ci) {
        if (!active && MacrosClient.INSTANCE != null) MacrosClient.INSTANCE.interrupt();
    }
}
