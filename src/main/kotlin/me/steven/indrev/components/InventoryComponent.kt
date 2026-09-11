package me.steven.indrev.components

import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.inventories.IRInventory
import net.minecraft.world.Container
import net.minecraft.world.ContainerListener
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag

class InventoryComponent(val syncable: MachineBlockEntity<*>, supplier: InventoryComponent.() -> IRInventory) : ContainerListener {
    val inventory: IRInventory = supplier()

    init {
        inventory.addListener(this)
        inventory.component = this
    }

    val itemConfig: SideConfiguration = SideConfiguration(ConfigurationType.ITEM)

    override fun containerChanged(sender: Container?) {
        syncable.markForUpdate()
    }

    fun readNbt(tag: CompoundTag?) {
        val tagList = tag?.get("Inventory") as ListTag? ?: ListTag()
        tagList.indices.forEach { i ->
            val stackTag = tagList.getCompound(i)
            val slot = stackTag.getInt("Slot")
            inventory.setItem(slot, ItemStack.of(stackTag))
        }
        itemConfig.readNbt(tag)
    }

    fun writeNbt(tag: CompoundTag): CompoundTag {
        val tagList = ListTag()
        for (i in 0 until inventory.getContainerSize()) {
            val stackTag = CompoundTag()
            stackTag.putInt("Slot", i)
            tagList.add(inventory.getItem(i).save(stackTag))
        }
        tag.put("Inventory", tagList)
        itemConfig.writeNbt(tag)
        return tag
    }

}