package me.steven.indrev.mixin.client;

import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler;
import me.steven.indrev.packets.client.GuiPropertySyncPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinMinecraftClient {
    @Inject(method = "setScreen", at = @At("RETURN"))
    private void indrev_requestProperties(Screen screen, CallbackInfo ci) {
        if (screen instanceof MenuAccess<?> provider) {
            AbstractContainerMenu handler = provider.getMenu();
            if (handler instanceof IRGuiScreenHandler) {
                FriendlyByteBuf buf = PacketByteBufs.create();
                buf.writeInt(handler.containerId);
                ClientPlayNetworking.send(GuiPropertySyncPacket.INSTANCE.getC2S_REQUEST_PROPERTIES(), buf);
            }
        }
    }
}
