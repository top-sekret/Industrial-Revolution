package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos

class NikoliteOreBlock(settings: Properties) : Block(settings) {
    override fun spawnAfterBreak(
        state: BlockState,
        level: ServerLevel,
        pos: BlockPos,
        tool: ItemStack,
        dropExperience: Boolean
    ) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience)
        if (dropExperience) {
            val silkTouch = level.registryAccess().lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .flatMap { it.get(Enchantments.SILK_TOUCH) }
                .orElse(null)
            if (silkTouch == null || EnchantmentHelper.getItemEnchantmentLevel(silkTouch, tool) == 0) {
                val i = 1 + level.random.nextInt(5)
                popExperience(level, pos, i)
            }
        }
    }
}