package com.example.client.mixin;

import com.example.client.LimxUsers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true,
        require = 0)
    private void limx$mark(CallbackInfoReturnable<Component> info) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide()
                && LimxUsers.marked(player.getGameProfile().name())) {
            info.setReturnValue(LimxUsers.withMark(info.getReturnValue()));
        }
    }
}
