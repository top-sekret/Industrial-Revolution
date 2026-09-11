package me.steven.indrev.networks.fluid

import me.steven.indrev.networks.Network
import me.steven.indrev.networks.ServoNetworkState
import net.minecraft.server.level.ServerLevel

class FluidNetworkState(world: ServerLevel) : ServoNetworkState<FluidNetwork>(Network.Type.FLUID, world)