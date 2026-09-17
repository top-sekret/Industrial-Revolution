package me.steven.indrev.items.energy

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.gui.tooltip.energy.EnergyTooltipData
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.use
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ToolMaterial
import net.minecraft.tags.BlockTags
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import java.util.*

open class IRMiningDrillItem(
    toolMaterial: ToolMaterial,
    private val tier: Tier,
    private val maxStored: Double,
    val baseMiningSpeed: Float,
    settings: Properties
) : Item(settings.pickaxe(toolMaterial, 0f, 0f).durability(-1)), IREnergyItem {


    override fun getDestroySpeed(stack: ItemStack, state: BlockState): Float {
        val canMine = state.`is`(SUPPORTED_MATERIALS)
        val hasEnergy = (energyOf(stack)?.amount ?: 0) > 0
        return when {
            canMine && hasEnergy -> baseMiningSpeed
            !hasEnergy -> 0F
            else -> 1F
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity) {
        if (attacker !is Player) return
        energyOf(attacker.inventory, attacker.inventory.selectedSlot)?.use(2)
    }

    override fun mineBlock(
        stack: ItemStack,
        world: Level,
        state: BlockState,
        pos: BlockPos,
        miner: LivingEntity
    ): Boolean {
        if (miner !is Player) return false
        energyOf(miner.inventory, miner.inventory.selectedSlot)?.use(1) ?: return false
        return true
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        return Optional.of(EnergyTooltipData(handler.amount, handler.capacity))
    }

    companion object {
        val SUPPORTED_MATERIALS = BlockTags.MINEABLE_WITH_PICKAXE // TODO create custom tag with shovel, pickaxe and axe
    }
}
