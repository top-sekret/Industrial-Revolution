package me.steven.indrev.gui

import me.steven.indrev.utils.literal
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerPlayer
import net.minecraft.network.chat.Component
import net.minecraft.core.BlockPos

open class IRScreenHandlerFactory(
    private val handlerFactory: (Int, Inventory, ContainerLevelAccess) -> AbstractContainerMenu,
    private val pos: BlockPos
) : ExtendedScreenHandlerFactory {
    override fun createMenu(syncId: Int, inv: Inventory?, player: Player?): AbstractContainerMenu {
        return handlerFactory(syncId, inv!!, ContainerLevelAccess.create(inv.player.level(), pos))
    }

    override fun writeScreenOpeningData(player: ServerPlayer, buf: FriendlyByteBuf) {
        buf.writeBlockPos(pos)
    }

    override fun getDisplayName(): Component? = literal("test")

}