package com.example.client.mixin;

import com.example.client.LimxUsers;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public class TabNameMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true,
        require = 0)
    private void limx$mark(PlayerInfo player,
            CallbackInfoReturnable<Component> info) {
        if (LimxUsers.marked(player.getProfile().name())) {
            info.setReturnValue(LimxUsers.withMark(info.getReturnValue()));
        }
    }
}
