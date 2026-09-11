package me.steven.indrev.items.misc

import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.utils.energyOf
import net.minecraft.world.item.Item
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.server.level.ServerLevel
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting

class IREnergyReaderItem(settings: Properties) : Item(settings) {
    override fun useOn(context: UseOnContext?): InteractionResult {
        if (context?.level?.isClientSide == true) return InteractionResult.SUCCESS
        val blockPos = context?.clickedPos
        val blockEntity = context?.level?.getBlockEntity(blockPos)
        val machineIo = energyOf(context!!.level as ServerLevel, blockPos!!, context.clickedFace)
        if (machineIo != null) {
            val energy = machineIo.amount
            val text = translatable("item.indrev.energy_reader.use")
                .withStyle(ChatFormatting.BLUE)
                .append(literal(" $energy LF").withStyle(ChatFormatting.WHITE))
            if (blockEntity is MachineBlockEntity<*>) {
                val energyCost =
                    when {
                        blockEntity !is LazuliFluxContainerBlockEntity && blockEntity.config is BasicMachineConfig ->
                            blockEntity.getEnergyCost()
                        else -> -1
                    }
                if (energyCost > 0) {
                    val energyCostText = translatable(
                        "item.indrev.energy_reader.use1",
                        literal(energyCost.toString()).withStyle(ChatFormatting.WHITE)
                    ).withStyle(ChatFormatting.BLUE)
                    text
                        .append(literal(" | ").withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD))
                        .append(energyCostText)
                }
            }
            context.player?.displayClientMessage(text, true)
        }
        return InteractionResult.FAIL
    }
}