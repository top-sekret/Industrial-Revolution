package me.steven.indrev.packets.common

import dev.draylar.magna.api.MagnaTool
import me.steven.indrev.items.energy.IRMiningDrillItem
import me.steven.indrev.tools.modular.DrillModule
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.NbtUtils
import net.minecraft.nbt.ListTag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.core.BlockPos

object UpdateMiningDrillBlockBlacklistPacket {

    val UPDATE_BLACKLIST_PACKET = identifier("update_drill_blacklist")

    fun register() {
        ServerPlayNetworking.registerGlobalReceiver(UPDATE_BLACKLIST_PACKET) { server, player, _, buf, _ ->
            val mode = Mode.values()[buf.readInt()]
            mode.process(buf, server, player)
        }
    }

    enum class Mode(val process: (FriendlyByteBuf, MinecraftServer, ServerPlayer) -> Unit) {
        SINGLE({ buf, server, player ->
            val pos = buf.readBlockPos()
            server.execute {
                val stack = player.mainHandItem
                val nbt = stack.orCreateTag.getList("BlacklistedPositions", 10)

                val posNbt = NbtUtils.writeBlockPos(pos)

                if (nbt.contains(posNbt)) nbt.remove(posNbt)
                else nbt.add(posNbt)

                stack.tag!!.put("BlacklistedPositions", nbt)
            }
        }),
        FLIP_Y({ _, server, player ->
            server.execute {
                val stack = player.mainHandItem
                val flipped = DrillModule.getBlacklistedPositions(stack).map { BlockPos(it.x, -it.y, it.z) }
                update(stack, flipped)
            }
        }),
        FLIP_X({ _, server, player ->
            server.execute {
                val stack = player.mainHandItem
                val flipped = DrillModule.getBlacklistedPositions(stack).map { BlockPos(-it.x, it.y, it.z) }
                update(stack, flipped)
            }
        }),
        ROT_X_90_CLOCKWISE({ _, server, player ->
            server.execute {
                val stack = player.mainHandItem
                val flipped = DrillModule.getBlacklistedPositions(stack).map { BlockPos(it.y, -it.x, it.z) }
                update(stack, flipped)
            }
        }),
        ROT_X_90_COUNTERCLOCKWISE({ _, server, player ->
            server.execute {
                val stack = player.mainHandItem
                val flipped = DrillModule.getBlacklistedPositions(stack).map { BlockPos(-it.y, it.x, it.z) }
                update(stack, flipped)
            }
        }),
        INVERT({ _, server, player ->
            server.execute {
                val stack = player.mainHandItem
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
                    update(stack, inverted)
                }
            }
        }),
        CLEAR({ _, server, player ->
            server.execute {
                val stack = player.mainHandItem
                update(stack, emptyList())
            }
        });
    }

    private fun update(stack: ItemStack, blacklist: List<BlockPos>) {
        if (blacklist.isEmpty()) {
            stack.removeTagKey("BlacklistedPositions")
            return
        }

        val tagList = ListTag()
        blacklist.map { pos -> NbtUtils.writeBlockPos(pos) }.forEach { tagList.add(it) }

        stack.tag!!.put("BlacklistedPositions", tagList)
    }
}
