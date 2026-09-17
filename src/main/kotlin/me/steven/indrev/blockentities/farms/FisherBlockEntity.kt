package me.steven.indrev.blockentities.farms

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.components.EnhancerComponent
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.inventories.inventory
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.toVec3d
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.FishingRodItem
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.server.level.ServerLevel
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.world.item.ItemStack
import net.minecraft.resources.ResourceKey
import net.minecraft.core.registries.Registries
import java.util.Optional
import net.minecraft.core.Direction

class FisherBlockEntity(tier: Tier, pos: BlockPos, state: BlockState)
    : MachineBlockEntity<BasicMachineConfig>(tier, MachineRegistry.FISHER_REGISTRY, pos, state) {

    init {
        this.enhancerComponent = EnhancerComponent(intArrayOf(6, 7, 8, 9), Enhancer.DEFAULT, this::getMaxCount)
        this.inventoryComponent = inventory(this) {
            input {
                slot = 1
                filter { (_, item), _ -> item is FishingRodItem }
            }
            output { slots = intArrayOf(2, 3, 4, 5) }
        }
    }

    private var cooldown = config.processSpeed
    
    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = 0

    override fun machineTick() {
        if (!canUse(getEnergyCost())) return
        val rodStack = inventoryComponent!!.inventory.getItem(1)
        if (rodStack.isEmpty || rodStack.item !is FishingRodItem || !use(getEnergyCost())) return
        cooldown += getProcessingSpeed()
        if (cooldown < config.processSpeed) return
        cooldown = 0.0
        Direction.values().forEach { direction ->
            val pos = worldPosition.relative(direction)
            if (level?.isWaterAt(pos) == true) {
                val identifiers = getIdentifiers(tier)
                val id = identifiers[level!!.random!!.nextInt(identifiers.size)]
                val lootTable = (level as ServerLevel).server.reloadableRegistries()
                    .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id))
                val ctx = LootContext.Builder(LootParams.Builder(level as ServerLevel)
                    .withParameter(LootContextParams.ORIGIN, pos.toVec3d())
                    .withParameter(LootContextParams.TOOL, rodStack)
                    .create(LootContextParamSets.FISHING))
                    .create(Optional.empty())
                lootTable.getRandomItems(ctx) { stack: ItemStack -> inventoryComponent?.inventory?.output(stack) }
                rodStack?.apply {
                    if (maxDamage > 0) {
                        damageValue++
                        if (damageValue >= maxDamage) shrink(1)
                    }
                }
            }
        }
    }

    override fun getEnergyCost(): Long {
        val speedEnhancers = (enhancerComponent!!.getCount(Enhancer.SPEED) * 2).coerceAtLeast(1)
        return config.energyCost * speedEnhancers
    }

    private fun getIdentifiers(tier: Tier) = when (tier) {
        Tier.MK2 -> arrayOf(FISH_IDENTIFIER)
        Tier.MK3 -> arrayOf(FISH_IDENTIFIER, FISH_IDENTIFIER, JUNK_IDENTIFIER, JUNK_IDENTIFIER, TREASURE_IDENTIFIER)
        else -> arrayOf(FISH_IDENTIFIER, FISH_IDENTIFIER, FISH_IDENTIFIER, TREASURE_IDENTIFIER)
    }

    fun getMaxCount(enhancer: Enhancer): Int {
        return when (enhancer) {
            Enhancer.SPEED, Enhancer.BUFFER -> 4
            else -> 1
        }
    }

    companion object {
        private val FISH_IDENTIFIER = Identifier.parse("gameplay/fishing/fish")
        private val JUNK_IDENTIFIER = Identifier.parse("gameplay/fishing/junk")
        private val TREASURE_IDENTIFIER = Identifier.parse("gameplay/fishing/treasure")
    }
}