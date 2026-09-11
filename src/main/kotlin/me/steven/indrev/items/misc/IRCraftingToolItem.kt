package me.steven.indrev.items.misc

import me.steven.indrev.FabricRecipeRemainder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.TransientCraftingContainer
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.RandomSource

class IRCraftingToolItem(settings: Properties) : Item(settings), FabricRecipeRemainder {
    override fun getRemainder(stack: ItemStack?, craftingInventory: CraftingContainer?, playerEntity: Player?): ItemStack? {
        return if (stack != null && stack.isDamageableItem) {
            val stackCopy = stack.copy().also { it.hurt(1, RandomSource.create(), playerEntity as? ServerPlayer) }
            if (stackCopy.damageValue >= stackCopy.maxDamage) ItemStack.EMPTY
            else stackCopy
        } else stack
    }
}