package me.steven.indrev.components

import me.steven.indrev.blockentities.BaseBlockEntity
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blockentities.crafters.CraftingMachineBlockEntity
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag

class TemperatureComponent(
    private val blockEntity: BaseBlockEntity,
    private val heatingSpeed: Double,
    val optimalRange: IntRange,
    val limit: Int
) {

    var cooling = true

    var temperature: Double = 25.0

    init {
        blockEntity.trackInt(MachineBlockEntity.TEMPERATURE_ID) { temperature.toInt() }
        blockEntity.trackInt(MachineBlockEntity.MAX_TEMPERATURE_ID) { limit }
    }

    private var ticks = 0

    fun readNbt(tag: CompoundTag?) {
        temperature = tag?.getDoubleOr("Temperature", 0.0) ?: 0.0
        cooling = tag?.getBooleanOr("Cooling", false) ?: false
    }

    fun writeNbt(tag: CompoundTag): CompoundTag {
        tag.putDouble("Temperature", temperature)
        tag.putBoolean("Cooling", cooling)
        return tag
    }

    fun isFullEfficiency(): Boolean {
        val machine = blockEntity as? MachineBlockEntity<*>
        val inventoryComponent = machine?.inventoryComponent

        return (!cooling || inventoryComponent?.inventory?.coolerStack?.isEmpty != true)
                && temperature.toInt() in optimalRange
    }

    fun tick(shouldHeatUp: Boolean) {
        ticks++
        val machine = blockEntity as? MachineBlockEntity<*>
        val random = blockEntity.level!!.random
        val inv = machine?.inventoryComponent?.inventory
        val (coolerStack, coolerItem) = inv?.coolerStack ?: ItemStack.EMPTY
        val isHeatingUp = shouldHeatUp || (machine != null && coolerItem == IRItemRegistry.HEAT_COIL && machine.use(16))

        if (cooling) {
            val modifier = (blockEntity as? CraftingMachineBlockEntity<*>)?.craftingComponents?.size ?: 0
            temperature -= heatingSpeed / if (isHeatingUp) 3 + modifier else 1

            if (coolerStack.isDamageableItem && ticks % 120 == 0)
                coolerStack.damageValue += 1
            if (coolerStack.damageValue >= coolerStack.maxDamage) {
                coolerStack.shrink(1)
            }

            if (temperature <= optimalRange.first + (2 * random.nextFloat() - 1) * 10) {
                cooling = false
            }
        } else if (isHeatingUp) {
            temperature += heatingSpeed
            val n = (optimalRange.last + optimalRange.first) / 2.0
            if (temperature >= n + (2 * random.nextFloat() - 1) * 15) {
                cooling = true
            }
        } else if (temperature > 35.0) {
            temperature -= heatingSpeed / 1.5
        } else if (ticks % 15 == 0) {
            temperature = (temperature + (2 * random.nextFloat() - 1) / 2).coerceIn(20.0, 35.0)
        }
    }
}