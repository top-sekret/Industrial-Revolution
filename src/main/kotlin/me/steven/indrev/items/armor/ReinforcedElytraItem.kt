package me.steven.indrev.items.armor

import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.isItem
import me.steven.indrev.utils.itemSettings
import net.minecraft.core.component.DataComponents
import net.minecraft.util.Unit
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.equipment.ArmorType

class ReinforcedElytraItem(id: String) : Item(
    itemSettings(id).durability(800)
        .humanoidArmor(IRArmorMaterial.STEEL_ELYTRA.material, ArmorType.CHESTPLATE)
        .component(DataComponents.GLIDER, Unit.INSTANCE)
) {

    companion object {
        fun canFallFly(itemStack: ItemStack): Boolean {
            return (itemStack.isItem(IRItemRegistry.REINFORCED_ELYTRA) && !itemStack.nextDamageWillBreak())
                    || (itemStack.isItem(IRItemRegistry.MODULAR_ARMOR_CHEST)
                    && ArmorModule.ELYTRA.getLevel(itemStack) > 0
                    && energyOf(itemStack)!!.amount > 0)
        }

        fun hasValidElytra(itemStack: ItemStack): Boolean {
            return (itemStack.isItem(IRItemRegistry.REINFORCED_ELYTRA))
                    || (itemStack.isItem(IRItemRegistry.MODULAR_ARMOR_CHEST)
                    && IRItemRegistry.MODULAR_ARMOR_CHEST.getInstalled(itemStack).contains(ArmorModule.ELYTRA))
        }
    }
}
