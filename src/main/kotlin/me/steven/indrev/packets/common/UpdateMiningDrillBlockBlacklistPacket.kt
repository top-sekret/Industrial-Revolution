package me.steven.indrev.packets.common

import dev.draylar.magna.api.MagnaTool
import me.steven.indrev.tools.modular.DrillModule
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.world.item.ItemStack

object UpdateMiningDrillBlockBlacklistPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("update_drill_blacklist"))

    data class Payload(val mode: Int, val pos: BlockPos) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf ->
            buf.writeVarInt(p.mode)
            buf.writeBlockPos(p.pos)
        },
        { buf ->
            Payload(buf.readVarInt(), buf.readBlockPos())
        }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                when (payload.mode) {
                    Mode.SINGLE.ordinal -> {
                        val stack = player.mainHandItem
                        val positions = DrillModule.getBlacklistedPositions(stack).toMutableList()
                        if (positions.contains(payload.pos)) positions.remove(payload.pos)
                        else positions.add(payload.pos)
                        DrillModule.setBlacklistedPositions(stack, positions)
                    }
                    Mode.FLIP_Y.ordinal -> flip(player.mainHandItem) { Triple(it.x, -it.y, it.z) }
                    Mode.FLIP_X.ordinal -> flip(player.mainHandItem) { Triple(-it.x, it.y, it.z) }
                    Mode.ROT_X_90_CLOCKWISE.ordinal -> flip(player.mainHandItem) { Triple(it.y, -it.x, it.z) }
                    Mode.ROT_X_90_COUNTERCLOCKWISE.ordinal -> flip(player.mainHandItem) { Triple(-it.y, it.x, it.z) }
                    Mode.INVERT.ordinal -> invert(player.mainHandItem)
                    Mode.CLEAR.ordinal -> DrillModule.setBlacklistedPositions(player.mainHandItem, emptyList())
                }
            }
        }
    }

    private fun flip(stack: ItemStack, transform: (BlockPos) -> Triple<Int, Int, Int>) {
        val flipped = DrillModule.getBlacklistedPositions(stack).map { pos ->
            val (x, y, z) = transform(pos)
            BlockPos(x, y, z)
        }
        DrillModule.setBlacklistedPositions(stack, flipped)
    }

    private fun invert(stack: ItemStack) {
        val item = stack.item
        if (item is MagnaTool) {
            val inverted = mutableListOf<BlockPos>()
            val positions = DrillModule.getBlacklistedPositions(stack)
            val range = item.getRadius(stack)
            for (x in -range..range) {
                for (y in -range..range) {
                    val pos = BlockPos(x, -y, 0)
                    if (!positions.contains(pos))
                        inverted.add(pos)
                }
            }
            DrillModule.setBlacklistedPositions(stack, inverted)
        }
    }

    enum class Mode {
        SINGLE, FLIP_Y, FLIP_X, ROT_X_90_CLOCKWISE, ROT_X_90_COUNTERCLOCKWISE, INVERT, CLEAR
    }
}
