package me.steven.indrev.networks.client

import me.steven.indrev.networks.client.node.ClientNodeInfo
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.network.FriendlyByteBuf

interface ClientNetworkInfo<T : ClientNodeInfo> {

    fun write(buf: FriendlyByteBuf)

    @Environment(EnvType.CLIENT)
    fun read(buf: FriendlyByteBuf)

    fun createNodes(): List<T>
}