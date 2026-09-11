package me.steven.indrev.items.armor

import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.itemSettings
import net.fabricmc.fabric.api.entity.event.v1.FabricElytraItem
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ElytraItem
import net.minecraft.world.item.ItemStack

class ReinforcedElytraItem : ArmorItem(IRArmorMaterial.STEEL_ELYTRA, Type.CHESTPLATE, itemSettings().durability(800)), FabricElytraItem {

    override fun useCustomElytra(entity: LivingEntity, chestStack: ItemStack, tickElytra: Boolean): Boolean {
        return canFallFly(chestStack) && super.useCustomElytra(entity, chestStack, tickElytra)
    }

    companion object {
        fun canFallFly(itemStack: ItemStack): Boolean {
            return (itemStack.`is`(IRItemRegistry.REINFORCED_ELYTRA) && ElytraItem.isFlyEnabled(itemStack))
                    || (itemStack.`is`(IRItemRegistry.MODULAR_ARMOR_CHEST)
                    && ArmorModule.ELYTRA.getLevel(itemStack) > 0
                    && energyOf(itemStack)!!.amount > 0)
        }

        fun hasValidElytra(itemStack: ItemStack): Boolean {
            return (itemStack.`is`(IRItemRegistry.REINFORCED_ELYTRA))
                    || (itemStack.`is`(IRItemRegistry.MODULAR_ARMOR_CHEST)
                    && IRItemRegistry.MODULAR_ARMOR_CHEST.getInstalled(itemStack).contains(ArmorModule.ELYTRA))
        }
    }
}