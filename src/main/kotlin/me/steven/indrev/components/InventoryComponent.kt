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
            // 26.2's ItemStack codec rejects air/empty entries; skip them (old saves may contain them).
            val parsed = ItemStack.CODEC.parse(ops, stackTag)
            if (parsed.isError) continue
            inventory.setItem(slot, parsed.getOrThrow())
        }
        itemConfig.readNbt(tag)
    }

    fun writeNbt(tag: CompoundTag): CompoundTag {
        val ops = RegistryAccess.EMPTY.createSerializationContext(NbtOps.INSTANCE)
        val tagList = ListTag()
        for (i in 0 until inventory.containerSize) {
            // Only non-empty slots are written (vanilla convention); the ItemStack codec throws on air/empty.
            val stack = inventory.getItem(i)
            if (stack.isEmpty) continue
            val stackTag = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow() as CompoundTag
            stackTag.putInt("Slot", i)
            tagList.add(stackTag)
        }
        tag.put("Inventory", tagList)
        itemConfig.writeNbt(tag)
        return tag
    }
}
