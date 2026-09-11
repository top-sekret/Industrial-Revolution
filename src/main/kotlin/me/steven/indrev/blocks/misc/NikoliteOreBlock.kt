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
        state: BlockState?,
        world: ServerLevel,
        pos: BlockPos?,
        tool: ItemStack?,
        dropExperience: Boolean
    ) {
        super.spawnAfterBreak(state, world, pos, tool, dropExperience)
        if (dropExperience && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) {
            val i = 1 + world.random.nextInt(5)
            popExperience(world, pos, i)
        }
    }
}