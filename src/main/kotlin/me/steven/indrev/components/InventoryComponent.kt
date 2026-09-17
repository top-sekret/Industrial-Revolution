package me.steven.indrev.components

import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.inventories.IRInventory
import net.minecraft.core.component.DataComponents
import net.minecraft.core.RegistryAccess
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NbtOps
import net.minecraft.world.item.ItemStack

class InventoryComponent(val syncable: MachineBlockEntity<*>, supplier: InventoryComponent.() -> IRInventory) {
    val inventory: IRInventory = supplier()

    init {
        inventory.component = this
    }

    val itemConfig: SideConfiguration = SideConfiguration(ConfigurationType.ITEM)

    fun readNbt(tag: CompoundTag?) {
        if (tag == null) return
        val tagList = tag.get("Inventory") as? ListTag ?: ListTag()
        val ops = RegistryAccess.EMPTY.createSerializationContext(NbtOps.INSTANCE)
        for (i in 0 until tagList.size) {
            val stackTag = tagList.getCompoundOrEmpty(i)
            val slot = stackTag.getIntOr("Slot", 0)
            inventory.setItem(slot, ItemStack.CODEC.parse(ops, stackTag).getOrThrow())
        }
        itemConfig.readNbt(tag)
    }

    fun writeNbt(tag: CompoundTag): CompoundTag {
        val ops = RegistryAccess.EMPTY.createSerializationContext(NbtOps.INSTANCE)
        val tagList = ListTag()
        for (i in 0 until inventory.containerSize) {
            val stackTag = ItemStack.CODEC.encodeStart(ops, inventory.getItem(i)).getOrThrow() as CompoundTag
            stackTag.putInt("Slot", i)
            tagList.add(stackTag)
        }
        tag.put("Inventory", tagList)
        itemConfig.writeNbt(tag)
        return tag
    }
}
