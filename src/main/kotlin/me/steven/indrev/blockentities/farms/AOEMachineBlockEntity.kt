package me.steven.indrev.blockentities.farms

import io.netty.buffer.Unpooled
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.config.IConfig
import me.steven.indrev.packets.common.UpdateAOEMachineRangePacket
import me.steven.indrev.registry.MachineRegistry
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB

abstract class AOEMachineBlockEntity<T : IConfig>(tier: Tier, registry: MachineRegistry, pos: BlockPos, state: BlockState) : MachineBlockEntity<T>(tier, registry, pos, state) {
    override val syncToWorld: Boolean = true

    var renderWorkingArea = false
    abstract var range: Int
    open fun getWorkingArea(): AABB {
        val box = AABB(worldPosition)
        return box.inflate(range.toDouble(), 0.0, range.toDouble()).expandTowards(0.0, range.toDouble() * 2, 0.0)
    }

    override fun toTag(tag: CompoundTag) {
        tag.putInt("range", range)
        super.toTag(tag)
    }

    override fun toClientTag(tag: CompoundTag) {
        tag.putInt("range", range)
    }

    override fun fromTag(tag: CompoundTag) {
        super.fromTag(tag)
        range = tag.getIntOr("range", 0)
    }

    override fun fromClientTag(tag: CompoundTag) {
        range = tag.getIntOr("range", 0)
    }

    companion object {
        fun sendValueUpdatePacket(value: Int, ctx: ContainerLevelAccess) {
            if (value > 0) {
                ctx.execute { _, pos ->
                    ClientPlayNetworking.send(UpdateAOEMachineRangePacket.Payload(value, pos))
                }
            }
        }


    }
}