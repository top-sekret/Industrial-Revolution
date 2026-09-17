package me.steven.indrev.networks

import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel

object NetworkEvents : ServerTickEvents.EndLevelTick, ServerBlockEntityEvents.Load, ServerLifecycleEvents.ServerStopping {
    override fun onEndTick(world: ServerLevel) {
        Network.Type.ENERGY.getNetworkState(world).tick(world)
        Network.Type.FLUID.getNetworkState(world).tick(world)
        Network.Type.ITEM.getNetworkState(world).tick(world)
    }

    override fun onServerStopping(server: MinecraftServer) {
        server.allLevels.forEach { world ->
            Network.Type.ENERGY.getNetworkState(world).setDirty()
        }
    }

    override fun onLoad(blockEntity: BlockEntity, world: ServerLevel) {
        if (blockEntity is BasePipeBlockEntity) {
            val networkState = blockEntity.pipeType.getNetworkState(world)
            networkState.queueUpdate(blockEntity.blockPos.asLong())
        }
    }
}