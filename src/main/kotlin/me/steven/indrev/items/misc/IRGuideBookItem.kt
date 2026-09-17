package me.steven.indrev.items.misc

import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.level.Level
import vazkii.patchouli.api.PatchouliAPI

class IRGuideBookItem(settings: Properties) : Item(settings) {
    override fun use(world: Level, user: Player, hand: InteractionHand): InteractionResult {
        if (!world.isClientSide) {
            PatchouliAPI.get().openBookGUI(user as ServerPlayer, identifier("indrev"))
            return InteractionResult.SUCCESS
        }
        return InteractionResult.CONSUME
    }
}
