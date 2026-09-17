package me.steven.indrev.items.misc

import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import me.steven.indrev.networks.EndpointData
import me.steven.indrev.networks.ServoNetworkState
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.*
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import net.minecraft.world.Containers
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.level.Level

class IRServoItem(settings: Properties, val type: EndpointData.Type) : Item(settings) {

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: net.minecraft.world.item.component.TooltipDisplay,
        builder: java.util.function.Consumer<Component>,
        flag: TooltipFlag
    ) {
        val lines = mutableListOf<Component>()
        lines.add(translatable("$descriptionId.tooltip"))
        lines.add(EMPTY)
        val modeString = getMode(stack).toString().lowercase()
        lines.add(translatable("item.indrev.servo.mode")
            .append(translatable("item.indrev.servo.mode.$modeString").withStyle(ChatFormatting.BLUE)))
        lines.add(translatable("item.indrev.servo.mode.$modeString.tooltip").withStyle(ChatFormatting.DARK_GRAY))
        lines.forEach { builder.accept(it) }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        if (level.isClientSide) return InteractionResult.PASS
        val stack = player.getItemInHand(hand) ?: return InteractionResult.FAIL
        val newMode = getMode(stack).next()
        stack.set(me.steven.indrev.components.IRDataComponents.SERVO_MODE, newMode.toString())
        player.sendOverlayMessage(translatable("item.indrev.servo.mode")
            .append(translatable("item.indrev.servo.mode.${newMode.toString().lowercase()}").withStyle(ChatFormatting.BLUE)))
        return InteractionResult.CONSUME
    }

    override fun useOn(context: UseOnContext): InteractionResult {
        val world = context.level
        if (world.isClientSide) return InteractionResult.CONSUME
        val hand = context.hand
        val stack = context.itemInHand
        val hit = context.clickLocation
        val pos = context.clickedPos

        val state = world.getBlockState(pos)
        val block = state.block
        if (block !is BasePipeBlock) return InteractionResult.PASS

        if (world is ServerLevel && hand == InteractionHand.MAIN_HAND) {
            val dir = BasePipeBlock.getSideFromHit(hit, pos!!)
            val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return InteractionResult.PASS
            if (dir != null && blockEntity.connections[dir]!!.isConnected()) {
                val network = block.type.getNetworkState(world) as? ServoNetworkState?
                network?.also { networkState ->
                    if (networkState.networksByPos.get(pos.asLong())?.containers?.containsKey(pos.relative(dir)) == true) {
                        val (x, y, z) = hit
                        if (networkState.hasServo(pos, dir)) {
                            when (networkState.getEndpointData(pos, dir)?.type) {
                                EndpointData.Type.OUTPUT ->
                                    Containers.dropItemStack(world, x, y, z, ItemStack(IRItemRegistry.SERVO_OUTPUT))
                                EndpointData.Type.RETRIEVER ->
                                    Containers.dropItemStack(world, x, y, z, ItemStack(IRItemRegistry.SERVO_RETRIEVER))
                                else -> {}
                            }
                        }
                        val data = networkState.getEndpointData(pos, dir, true) ?: return@also context.player!!.sendOverlayMessage(literal("Failed to put servo"))
                        data.type = type
                        data.mode = getMode(stack)
                        networkState.version++
                        stack.shrink(1)

                        networkState.setDirty()
                        return InteractionResult.SUCCESS
                    }
                }
            }
        }
        return InteractionResult.PASS
    }

    companion object {
        fun getMode(itemStack: ItemStack): EndpointData.Mode {
            val m = itemStack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.SERVO_MODE, "")
            if (m.isNullOrEmpty()) return EndpointData.Mode.NEAREST_FIRST
            return EndpointData.Mode.valueOf(m.uppercase())
        }
    }
}