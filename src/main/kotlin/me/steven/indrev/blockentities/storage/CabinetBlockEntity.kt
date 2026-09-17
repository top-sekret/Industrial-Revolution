package me.steven.indrev.blockentities.storage

import me.steven.indrev.gui.screenhandlers.storage.CabinetScreenHandler
import me.steven.indrev.registry.IRBlockRegistry
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerPlayer
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.core.NonNullList
import net.minecraft.core.BlockPos

class CabinetBlockEntity(pos: BlockPos, state: BlockState) : RandomizableContainerBlockEntity(IRBlockRegistry.CABINET_BLOCK_ENTITY_TYPE, pos, state), ExtendedMenuProvider<BlockPos> {

    private var inventory: NonNullList<ItemStack> = NonNullList.withSize(27, ItemStack.EMPTY)

    override fun getContainerSize(): Int = 27

    override fun getDefaultName(): Component = translatable("block.indrev.cabinet")

    override fun createMenu(containerId: Int, inventory: Inventory): AbstractContainerMenu {
        return CabinetScreenHandler(containerId, inventory, ContainerLevelAccess.create(level!!, worldPosition))
    }

    override fun getItems(): NonNullList<ItemStack> = inventory

    override fun setItems(list: NonNullList<ItemStack>) {
        inventory = list
    }

    override fun getScreenOpeningData(player: ServerPlayer): BlockPos = worldPosition

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        inventory = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY)
        if (!tryLoadLootTable(input)) {
            ContainerHelper.loadAllItems(input, inventory)
        }
    }

    override fun saveAdditional(out: ValueOutput) {
        super.saveAdditional(out)
        if (!trySaveLootTable(out)) {
            ContainerHelper.saveAllItems(out, inventory)
        }
    }
}