package me.steven.indrev.blockentities.miningrig

import com.google.common.base.Preconditions
import io.netty.buffer.Unpooled
import me.steven.indrev.api.OreDataCards
import me.steven.indrev.blocks.machine.DrillBlock
import me.steven.indrev.gui.screenhandlers.machines.MiningRigDrillScreenHandler
import me.steven.indrev.packets.client.MiningRigSpawnBlockParticlesPacket
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.component3
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.NonNullList
import net.minecraft.core.BlockPos
import net.minecraft.core.Registry
import net.minecraft.world.level.Level

class DrillBlockEntity(pos: BlockPos, state: BlockState) : RandomizableContainerBlockEntity(IRBlockRegistry.DRILL_BLOCK_ENTITY_TYPE, pos, state), ExtendedScreenHandlerFactory {
    var inventory: NonNullList<ItemStack> = NonNullList.withSize(1, ItemStack.EMPTY)

    var position: Double = 1.0

    var miningProgress: Double = 0.0

    fun setWorkingState(working: Boolean) {
        if (blockState.getValue(DrillBlock.WORKING) != working)
            level?.setBlockAndUpdate(worldPosition, blockState.setValue(DrillBlock.WORKING, working))
    }

    fun tickMining(miningRig: MiningRigBlockEntity, data: OreDataCards.Data) {
        setWorkingState(true)
        miningProgress += getSpeedMultiplier()

        if (miningProgress >= data.speed) {
            miningProgress = 0.0
            val item = data.pickRandom(level!!.random)
            val rng = if (data.rng == 1 && level!!.random.nextDouble() < 0.1) 2 else 1
            val count = ((5 * data.richness) + level!!.random.nextInt((OreDataCards.MAX_PER_CYCLE * data.richness).toInt().coerceAtLeast(1))).toInt() * rng
            var stack = ItemStack(item, count)

            if (data.rng == 1 && level!!.random.nextDouble() > 0.9) {
                stack.count *= 2
            } else if (data.rng == -1 && level!!.random.nextDouble() > 0.9) {
                stack = ItemStack.EMPTY
            }

            miningRig.output(stack)

            data.used++
            miningRig.lastMinedItem = ItemStack(item)
            miningRig.sync()

            val drillStack = inventory[0]
            drillStack.hurt(1, level!!.random, null)
            if (drillStack.damageValue >= drillStack.maxDamage) {
                inventory[0] = ItemStack.EMPTY
            }

            if (item is BlockItem)
                sendBlockBreakPacket(item.block)
        }
    }

    private fun sendBlockBreakPacket(block: Block) {
        val (x, y, z) = worldPosition
        val players = (level as ServerLevel).server.playerList.players
        for (i in players.indices) {
            val serverPlayerEntity = players[i]
            if (serverPlayerEntity.level().dimension() === level!!.dimension()) {
                val xOffset = x - serverPlayerEntity.x
                val yOffset = y - serverPlayerEntity.y
                val zOffset = z - serverPlayerEntity.z
                if (xOffset * xOffset + yOffset * yOffset + zOffset * zOffset < 64 * 64) {
                    val buf = FriendlyByteBuf(Unpooled.buffer())
                    buf.writeBlockPos(worldPosition)
                    buf.writeInt(BuiltInRegistries.BLOCK.getId(block))
                    ServerPlayNetworking.send(serverPlayerEntity, MiningRigSpawnBlockParticlesPacket.BLOCK_BREAK_PACKET, buf)
                }
            }
        }
    }

    override fun getContainerSize(): Int = 1

    override fun getDefaultName(): Component = translatable("block.indrev.drill")

    override fun createMenu(syncId: Int, playerInventory: Inventory): AbstractContainerMenu {
        return MiningRigDrillScreenHandler(syncId, playerInventory, ContainerLevelAccess.create(level, worldPosition))
    }

    override fun getItems(): NonNullList<ItemStack> = inventory

    override fun setItems(list: NonNullList<ItemStack>) {
        inventory = list
    }

    override fun load(tag: CompoundTag) {
        super.load(tag)
        inventory = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY)
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, inventory)
        }
        position = tag.getDouble("Position")
        miningProgress = tag.getDouble("Mining")
    }

    override fun saveAdditional(tag: CompoundTag) {
        super.saveAdditional(tag)
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, inventory)
        }
        tag.putDouble("Position", position)
        tag.putDouble("Mining", miningProgress)
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun getUpdateTag(): CompoundTag {
        val nbt = super.getUpdateTag()
        saveAdditional(nbt)
        return nbt
    }


    fun sync() {
        Preconditions.checkNotNull(level) // Maintain distinct failure case from below
        check(level is ServerLevel) { "Cannot call sync() on the logical client! Did you check world.isClient first?" }
        (level as ServerLevel).chunkSource.blockChanged(getBlockPos())
    }

    override fun writeScreenOpeningData(player: ServerPlayer, buf: FriendlyByteBuf) {
        buf.writeBlockPos(worldPosition)
    }

    fun getSpeedMultiplier(): Double {
        val item = inventory[0].item
        return if (position > 0) 0.0 else when (item) {
            IRItemRegistry.STONE_DRILL_HEAD -> 1.0
            IRItemRegistry.IRON_DRILL_HEAD -> 2.0
            IRItemRegistry.DIAMOND_DRILL_HEAD -> 4.0
            IRItemRegistry.NETHERITE_DRILL_HEAD -> 8.0
            else -> 0.0
        }
    }

    companion object {

        fun isValidDrill(item: Item) =
            item == IRItemRegistry.STONE_DRILL_HEAD
                    || item == IRItemRegistry.IRON_DRILL_HEAD
                    || item == IRItemRegistry.DIAMOND_DRILL_HEAD
                    || item == IRItemRegistry.NETHERITE_DRILL_HEAD

        fun tick(world: Level, pos: BlockPos, state: BlockState, blockEntity: DrillBlockEntity) {

            if (blockEntity.inventory[0].isEmpty) {
                blockEntity.position = 1.0
                blockEntity.setChanged()
                blockEntity.sync()
            } else if (state.getValue(DrillBlock.WORKING)) {
                if (blockEntity.position > 0) blockEntity.position -= 0.01

                else return
                blockEntity.setChanged()
                blockEntity.sync()
            }
        }
    }
}