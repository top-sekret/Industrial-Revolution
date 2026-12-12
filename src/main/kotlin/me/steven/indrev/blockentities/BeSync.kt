package me.steven.indrev.blockentities

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.Vec3

/**
 * Sends this BE's update packet to players tracking its position.
 *
 * 26.2: `chunkSource.blockChanged` only queues a section re-bake and the chunk map ships
 * `ClientboundBlockEntityDataPacket` lazily on its own broadcast pass, which is too slow for
 * data-driven rendering (pipe connections, tank fluid). Sending directly keeps clients in sync.
 *
 * Ordering caveat: right after a block placement the client may not have created the BE yet
 * (the block-update packet is still in flight), in which case the packet is dropped and the
 * client waits for the slow chunk broadcast. [syncNearby] therefore also schedules a resend on
 * the next server tick via [BeSyncResend].
 */
fun BlockEntity.sendUpdatePacketNearby(level: ServerLevel) {
    val packet = getUpdatePacket() ?: return
    val center = Vec3.atCenterOf(blockPos)
    for (player in level.players()) {
        if (player.position().distanceToSqr(center) <= 64.0 * 64.0) {
            player.connection.send(packet)
        }
    }
}

/** Next-tick resend queue for [sendUpdatePacketNearby], registered once in common init. */
object BeSyncResend {
    private val pending = ArrayList<BlockEntity>()

    fun schedule(be: BlockEntity) {
        pending.add(be)
    }

    fun register() {
        ServerTickEvents.END_SERVER_TICK.register { _ ->
            if (pending.isEmpty()) return@register
            val snapshot = pending.toTypedArray()
            pending.clear()
            for (be in snapshot) {
                val level = be.level
                if (!be.isRemoved && level is ServerLevel) {
                    be.sendUpdatePacketNearby(level)
                }
            }
        }
    }
}

fun BlockEntity.syncNearby(level: ServerLevel) {
    level.chunkSource.blockChanged(blockPos)
    sendUpdatePacketNearby(level)
    BeSyncResend.schedule(this)
}