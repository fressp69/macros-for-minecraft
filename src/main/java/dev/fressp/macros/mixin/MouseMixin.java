package dev.fressp.macros.mixin;
import dev.fressp.macros.MacrosClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MouseHandler.class)
public abstract class MouseMixin {
    @Inject(method="onButton", at=@At("HEAD"), cancellable=true)
    private void macros$input(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (MacrosClient.INSTANCE != null && MacrosClient.INSTANCE.input(true, info.button(), action)) ci.cancel();
    }
}
