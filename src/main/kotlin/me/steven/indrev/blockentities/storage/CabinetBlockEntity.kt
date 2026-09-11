package me.steven.indrev.blockentities.storage

import me.steven.indrev.gui.screenhandlers.storage.CabinetScreenHandler
import me.steven.indrev.registry.IRBlockRegistry
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerPlayer
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.core.NonNullList
import net.minecraft.core.BlockPos

class CabinetBlockEntity(pos: BlockPos, state: BlockState) : RandomizableContainerBlockEntity(IRBlockRegistry.CABINET_BLOCK_ENTITY_TYPE, pos, state), ExtendedScreenHandlerFactory {

    private var inventory: NonNullList<ItemStack> = NonNullList.withSize(27, ItemStack.EMPTY)

    override fun getContainerSize(): Int = 27

    override fun getDefaultName(): Component = translatable("block.indrev.cabinet")

    override fun createMenu(syncId: Int, playerInventory: Inventory): AbstractContainerMenu {
        return CabinetScreenHandler(syncId, playerInventory, ContainerLevelAccess.create(level, worldPosition))
    }

    override fun getItems(): NonNullList<ItemStack> = inventory

    override fun setItems(list: NonNullList<ItemStack>) {
        inventory = list
    }

    override fun writeScreenOpeningData(player: ServerPlayer?, buf: FriendlyByteBuf) {
        buf.writeBlockPos(worldPosition)
    }

    override fun load(tag: CompoundTag?) {
        super.load(tag)
        inventory = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY)
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, inventory)
        }
    }

    override fun saveAdditional(tag: CompoundTag) {
        super.saveAdditional(tag)
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, inventory)
        }
    }
}