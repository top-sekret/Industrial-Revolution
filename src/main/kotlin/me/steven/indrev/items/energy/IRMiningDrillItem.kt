package me.steven.indrev.items.energy

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.gui.tooltip.energy.EnergyTooltipData
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.use
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PickaxeItem
import net.minecraft.tags.BlockTags
import net.minecraft.network.chat.Component
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import java.util.*

open class IRMiningDrillItem(
    toolMaterial: net.minecraft.world.item.Tier,
    private val tier: Tier,
    private val maxStored: Double,
    val baseMiningSpeed: Float,
    settings: Properties
) : PickaxeItem(toolMaterial, 0, 0F, settings.durability(-1)), IREnergyItem {


    override fun getDestroySpeed(stack: ItemStack, state: BlockState): Float {
        val canMine = state.`is`(SUPPORTED_MATERIALS)
        val hasEnergy = (energyOf(stack)?.amount ?: 0) > 0
        return when {
            canMine && hasEnergy -> baseMiningSpeed
            !hasEnergy -> 0F
            else -> super.getDestroySpeed(stack, state)
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity?, attacker: LivingEntity): Boolean {
        if (attacker !is Player) return false
        energyOf(attacker.inventory, attacker.inventory.selected)?.use(2) ?: return false
        return true
    }

    override fun mineBlock(
        stack: ItemStack,
        world: Level,
        state: BlockState,
        pos: BlockPos?,
        miner: LivingEntity
    ): Boolean {
        if (miner !is Player) return false
        energyOf(miner.inventory, miner.inventory.selected)?.use(1) ?: return false
        return true
    }

    override fun getBarColor(stack: ItemStack?): Int = getDurabilityBarColor(stack)

    override fun isBarVisible(stack: ItemStack?): Boolean = hasDurabilityBar(stack)

    override fun getBarWidth(stack: ItemStack?): Int = getDurabilityBarProgress(stack)

    override fun isEnchantable(stack: ItemStack?): Boolean = false

    override fun appendHoverText(
        stack: ItemStack,
        world: Level?,
        tooltip: MutableList<Component>?,
        context: TooltipFlag?
    ) {
    }

    override fun isValidRepairItem(stack: ItemStack?, ingredient: ItemStack?): Boolean = false

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        return Optional.of(EnergyTooltipData(handler.amount, handler.capacity))
    }

    companion object {
        val SUPPORTED_MATERIALS = BlockTags.MINEABLE_WITH_PICKAXE // TODO create custom tag with shovel, pickaxe and axe
    }
}