package dev.fressp.macros.mixin;
import dev.fressp.macros.MacrosClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Inject(method="keyPress", at=@At("HEAD"), cancellable=true)
    private void macros$input(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (MacrosClient.INSTANCE != null && MacrosClient.INSTANCE.input(false, event.key(), action)) ci.cancel();
    }
}
