package dev.fressp.macros.testmixin;
import dev.fressp.macros.ClientIntegrationTest;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Minecraft.class)
public class AttackObservationMixin {
    @Inject(method="startAttack",at=@At("HEAD"))
    private void observe(CallbackInfoReturnable<Boolean> ci) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.player!=null) ClientIntegrationTest.clickSlots.add(mc.player.getInventory().getSelectedSlot());
    }
}
