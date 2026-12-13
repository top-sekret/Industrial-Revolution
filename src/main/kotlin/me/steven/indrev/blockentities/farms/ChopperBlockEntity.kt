package me.steven.indrev.blockentities.farms

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.EnhancerComponent
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.inventories.inventory
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.*
import net.minecraft.world.level.block.AirBlock
import net.minecraft.world.level.block.BambooSaplingBlock
import net.minecraft.world.level.block.BambooStalkBlock
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.HugeMushroomBlock
import net.minecraft.world.level.block.LeavesBlock
import net.minecraft.world.level.block.BonemealSource
import net.minecraft.world.level.block.MushroomBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.BoneMealItem
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.resources.Identifier
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.tags.BlockTags
import net.minecraft.tags.ItemTags
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Containers
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.world.level.chunk.ChunkAccess

class ChopperBlockEntity(tier: Tier, pos: BlockPos, state: BlockState) : AOEMachineBlockEntity<BasicMachineConfig>(tier, MachineRegistry.CHOPPER_REGISTRY, pos, state) {

    companion object {
        val SAPLING_BLOCKS: TagKey<Block> = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("saplings"))
    }

    init {
        this.enhancerComponent = EnhancerComponent(intArrayOf(15, 16, 17, 18), Enhancer.DEFAULT, this::getMaxCount)
        this.inventoryComponent = inventory(this) {
            input {
                slots = intArrayOf(2, 3, 4, 5)
                //todo tool tags?
                2 filter { stack -> stack.isAxeLike() || stack.has(DataComponents.WEAPON) }
                3 filter { (_, item) -> item is BoneMealItem }
                4..5 filter { (stack, item), _ -> stack.`is`(ItemTags.SAPLINGS)
                        || (item is BlockItem && (item.block is MushroomBlock || item.block is BambooStalkBlock)) }
            }
            output { slots = intArrayOf(6, 7, 8, 9, 10, 11, 12, 13, 14) }
            coolerSlot = 1
        }
    }

    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = 0

    private var scheduledBlocks = mutableListOf<BlockPos>().iterator()
    private val scannedBlocks = mutableSetOf<BlockPos>()
    override var range = 5
    var cooldown = 0.0

    override fun machineTick() {
        if (level?.isClientSide == true) return
        val inventory = inventoryComponent?.inventory ?: return
        cooldown += getProcessingSpeed()
        if (cooldown < config.processSpeed || ticks % 15 != 0 || !canUse(getEnergyCost()))
            return
        val area = getWorkingArea()
        if (!scheduledBlocks.hasNext()) {
            // includes tree branches that goes outside the actual area
            val fullArea = area.inflate(4.0).contract(0.0, -4.0, 0.0)
            scheduledBlocks = fullArea.map(::BlockPos).iterator()
            scannedBlocks.clear()
        } else {
            var currentChunk: ChunkAccess? = null
            var performedActions = 0
            val axeStack = inventory.getItem(2)
            val brokenBlocks = hashMapOf<BlockPos, BlockState>()
            while (scheduledBlocks.hasNext() && cooldown >= config.processSpeed) {
                val pos = scheduledBlocks.next()
                if (!scannedBlocks.add(pos)) continue
                if (pos.x shr 4 != currentChunk?.pos?.x || pos.z shr 4 != currentChunk?.pos?.z) {
                    currentChunk = level?.getChunk(pos)
                }
                val blockState = currentChunk?.getBlockState(pos) ?: continue
                if (axeStack != null
                    && !axeStack.isEmpty
                    && tryChop(axeStack, pos, blockState, currentChunk)
                ) {
                    cooldown -= config.processSpeed
                    if (!use(getEnergyCost())) break
                    brokenBlocks[pos] = blockState
                    performedActions++
                }
                if (pos.y == this.worldPosition.y && pos in area) {
                    for (slot in 3..5) {
                        val stack = inventory.getItem(slot)
                        if (stack.isEmpty || !tryUse(blockState, stack, pos)) continue
                        cooldown -= config.processSpeed
                        if (!use(getEnergyCost())) break
                        brokenBlocks[pos] = blockState
                        performedActions++
                    }
                }
            }
            val serverLevel = level as? ServerLevel ?: return
            brokenBlocks.forEach { (blockPos, blockState) ->
                val droppedStacks = blockState.getDrops(
                    LootParams.Builder(serverLevel)
                        .withParameter(LootContextParams.ORIGIN, blockPos.toVec3d())
                        .withParameter(LootContextParams.BLOCK_STATE, blockState)
                        .withParameter(LootContextParams.TOOL, ItemStack.EMPTY))

                droppedStacks.forEach {
                    if (!inventory.output(it))
                        Containers.dropItemStack(serverLevel, blockPos.x.toDouble(), blockPos.y.toDouble(), blockPos.z.toDouble(), it)
                }
            }
            temperatureComponent?.tick(performedActions > 0)
            workingState = performedActions > 0
        }
        cooldown = 0.0
    }

    private fun tryChop(
        toolStack: ItemStack,
        blockPos: BlockPos,
        blockState: BlockState,
        chunk: ChunkAccess
    ): Boolean {
        fun damageTool(amount: Int): Boolean {
            return when {
                energyOf(toolStack) != null -> energyOf(toolStack)!!.use(amount.toLong())
                toolStack.isEmpty -> false
                toolStack.isDamageableItem -> {
                    toolStack.damageValue += amount
                    if (toolStack.damageValue >= toolStack.maxDamage)
                        toolStack.shrink(1)
                    true
                }
                else -> true
            }
        }
        val block = blockState.block
        when {
            toolStack.isAxeLike()
                    && (blockState.`is`(BlockTags.LOGS) || block is HugeMushroomBlock || block == Blocks.MUSHROOM_STEM) -> {
                if (!damageTool(1)) return false
                level?.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3)
            }
            block is LeavesBlock -> {
                level?.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3)
            }
            toolStack.has(DataComponents.WEAPON) && !toolStack.isAxeLike() && block is BambooStalkBlock && blockPos.y > worldPosition.y -> {
                val upPos = blockPos.above()
                val up = chunk.getBlockState(upPos)
                scannedBlocks.add(upPos)
                if (up.`is`(block))
                    tryChop(toolStack, upPos, blockState, chunk)
                if (!damageTool(2)) return false
                level?.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3)
            }
            else -> return false
        }
        return true
    }

    private fun tryUse(blockState: BlockState, itemStack: ItemStack, pos: BlockPos): Boolean {
        val lvl = level ?: return false
        val random = lvl.random
        val item = itemStack.item
        val block = blockState.block
        when {
            item is BoneMealItem && itemStack.count > 1
                    && (blockState.`is`(SAPLING_BLOCKS) || block is MushroomBlock || block is BambooStalkBlock || block is BambooSaplingBlock)
                    && block is BonemealableBlock
                    && block.isValidBonemealTarget(lvl, pos, blockState, BonemealSource.INTERACTION)
                    && block.isBonemealSuccess(lvl, random, pos, blockState, BonemealSource.INTERACTION) -> {
                block.performBonemeal(lvl as ServerLevel, random, pos, blockState, BonemealSource.INTERACTION)
                lvl.levelEvent(2005, pos, 0)
                itemStack.shrink(1)
            }
            block is AirBlock
                    && item is BlockItem
                    && (itemStack.`is`(ItemTags.SAPLINGS) || item.block is MushroomBlock || item.block is BambooStalkBlock)
                    && item.block.defaultBlockState().canSurvive(lvl, pos)
                    && itemStack.count > 1 -> {
                if (item.block is BambooStalkBlock)
                    level?.setBlock(pos, Blocks.BAMBOO_SAPLING.defaultBlockState(), 3)
                else
                    level?.setBlock(pos, item.block.defaultBlockState(), 3)
                itemStack.shrink(1)
            }
            else -> return false
        }
        return true
    }

    override fun getEnergyCost(): Long {
        val speedEnhancers = (enhancerComponent!!.getCount(Enhancer.SPEED) * 2).coerceAtLeast(1)
        return config.energyCost * speedEnhancers
    }

    override fun getWorkingArea(): AABB {
        val box = AABB(worldPosition)
        return box.inflate(range.toDouble(), 0.0, range.toDouble()).expandTowards(0.0, 40.0, 0.0)
    }
    
    fun getMaxCount(enhancer: Enhancer): Int {
        return when (enhancer) {
            Enhancer.SPEED -> return 12
            Enhancer.BUFFER -> 4
            else -> 1
        }
    }
}

/**
 * 26.3 removed the AxeItem class; axes are identified by the minecraft:axes item tag.
 * The mod's gamer axe ships in the fabric-namespaced axes tag, so accept it explicitly
 * to keep 26.2 class-check parity.
 */
private fun ItemStack.isAxeLike(): Boolean =
    `is`(ItemTags.AXES) || item is me.steven.indrev.items.energy.IRGamerAxeItem