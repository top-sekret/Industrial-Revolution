package me.steven.indrev.packets.client

import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.sounds.SoundSource
import net.minecraft.core.Registry

object MiningRigSpawnBlockParticlesPacket {

    val BLOCK_BREAK_PACKET = identifier("miner_drill_block_particle") 

     fun register() {
        ClientPlayNetworking.registerGlobalReceiver(BLOCK_BREAK_PACKET) { client, _, buf, _ ->
            val pos = buf.readBlockPos().below()
            val blockRawId = buf.readInt()
            val block = BuiltInRegistries.BLOCK.byId(blockRawId)
            client.execute {
                Minecraft.getInstance().particleEngine.destroy(pos, block.defaultBlockState())
                val blockSoundGroup = block.getSoundType(block.defaultBlockState())
                (client.player!!.level() as ClientLevel).playSound(
                    null,
                    pos,
                    blockSoundGroup.breakSound,
                    SoundSource.BLOCKS,
                    (blockSoundGroup.getVolume() + 1.0f) / 4.0f,
                    blockSoundGroup.getPitch() * 0.8f
                )
            }
        }
    }
}