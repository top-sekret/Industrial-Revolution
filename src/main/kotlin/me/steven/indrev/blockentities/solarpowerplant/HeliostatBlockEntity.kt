package me.steven.indrev.blockentities.solarpowerplant

import me.steven.indrev.blockentities.BaseBlockEntity
import me.steven.indrev.blocks.HeliostatBlock
import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

class HeliostatBlockEntity(pos: BlockPos, state: BlockState) : BaseBlockEntity(IRBlockRegistry.HELIOSTAT_BLOCK_ENTITY, pos, state) {

    var targetBlock: BlockPos = BlockPos.ZERO

    var pitch: Float = 0.0f
    var yaw: Float = 0.0f

    companion object {
        fun tick(world: Level, pos: BlockPos, state: BlockState, blockEntity: HeliostatBlockEntity) {
            //this doesn't work, i need another way to check if there's no obstruction
            //val hit = world!!.raycastBlock(pos.toVec3d().add(0.5, 1.5, 0.5), targetBlock.toVec3d().add(0.5, 0.5, 0.5), pos, cachedState.getOutlineShape(world, pos), cachedState)
            //if (hit !is BlockHitResult || hit.blockPos != targetBlock) return
            if (!world.canSeeSky(pos.above())) return
            val receiver = world.getBlockEntity(blockEntity.targetBlock) as? SolarReceiverBlockEntity ?: return
            val controller =
                world.getBlockEntity(receiver.controllerPos) as? SolarPowerPlantTowerBlockEntity ?: return
            controller.heliostats++
        }
    }

    override fun toTag(tag: CompoundTag) {
        tag.putLong("target", targetBlock.asLong())
    }
    
    override fun fromTag(tag: CompoundTag) {
        targetBlock = BlockPos.of(tag.getLong("target").orElse(0L))
        yaw = HeliostatBlock.getYaw(worldPosition, targetBlock)
        pitch = HeliostatBlock.getPitch(worldPosition, targetBlock)
    }
}