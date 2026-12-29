package com.example.beautymod.mixin;

import com.example.beautymod.Settings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void beautymod$sky(CallbackInfoReturnable<Vec3> cir) {
        int c = Settings.get("sky", -1);
        if (c >= 0) cir.setReturnValue(Vec3.fromRGB24(c));
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void beautymod$clouds(CallbackInfoReturnable<Vec3> cir) {
        int c = Settings.get("cloud", -1);
        if (c >= 0) cir.setReturnValue(Vec3.fromRGB24(c));
    }
}
