package me.steven.indrev.gui

import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.MachineBlockEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerPlayer
import net.minecraft.core.BlockPos

class ScrewdriverScreenHandlerFactory(
    handlerFactory: (Int, Inventory, ContainerLevelAccess) -> AbstractContainerMenu,
    pos: BlockPos,
    val blockEntity: MachineBlockEntity<*>
) : IRScreenHandlerFactory(handlerFactory, pos) {
    override fun writeScreenOpeningData(player: ServerPlayer, buf: FriendlyByteBuf) {
        super.writeScreenOpeningData(player, buf)

        buf.writeBoolean(blockEntity.isConfigurable(ConfigurationType.ITEM))
        if (blockEntity.isConfigurable(ConfigurationType.ITEM)) {
            blockEntity.getCurrentConfiguration(ConfigurationType.ITEM).writeBuf(buf)
        }
        buf.writeBoolean(blockEntity.isConfigurable(ConfigurationType.FLUID))
        if (blockEntity.isConfigurable(ConfigurationType.FLUID)) {
            blockEntity.getCurrentConfiguration(ConfigurationType.FLUID).writeBuf(buf)
        }
        buf.writeBoolean(blockEntity.isConfigurable(ConfigurationType.ENERGY))
        if (blockEntity.isConfigurable(ConfigurationType.ENERGY)) {
            blockEntity.getCurrentConfiguration(ConfigurationType.ENERGY).writeBuf(buf)
        }
    }
}