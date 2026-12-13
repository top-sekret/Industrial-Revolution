package me.steven.indrev.blockentities.farms

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.EnhancerComponent
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.inventories.inventory
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.map
import me.steven.indrev.utils.toVec3d
import net.minecraft.world.level.block.AirBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BonemealSource
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.CocoaBlock
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.NetherWartBlock
import net.minecraft.world.level.block.StemBlock
import net.minecraft.world.level.block.SweetBerryBushBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.BoneMealItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.core.Direction

class FarmerBlockEntity(tier: Tier, pos: BlockPos, state: BlockState)
    : AOEMachineBlockEntity<BasicMachineConfig>(tier, MachineRegistry.FARMER_REGISTRY, pos, state) {

    init {
        this.enhancerComponent = EnhancerComponent(intArrayOf(14, 15, 16, 17), Enhancer.DEFAULT, this::getMaxCount)
        this.inventoryComponent = inventory(this) {
            input { slots = intArrayOf(1, 2, 3, 4) }
            output { slots = intArrayOf(5, 6, 7, 8, 9, 10, 11, 12, 13) }
        }
    }

    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = 0

    override var range: Int = 5

    var cooldown = 0.0
    private var nextBlocks = emptyList<BlockPos>().iterator()

    override fun machineTick() {
        cooldown += getProcessingSpeed()
        if (cooldown < config.processSpeed) return
        val world = level as ServerLevel
        val energyCost = config.energyCost
        if (!canUse(energyCost)) return
        if (nextBlocks.hasNext()) {
            while (nextBlocks.hasNext()) {
                val pos = nextBlocks.next()
                val state = world.getBlockState(pos)
                if (state.block != Blocks.SUGAR_CANE)
                    tryHarvest(state, pos, world)
                else {
                    for (i in 5 downTo 1) {
                        val posToHarvest = pos.above(i)
                        val toHarvest = world.getBlockState(posToHarvest)
                        if (toHarvest.block == Blocks.SUGAR_CANE) {
                            tryHarvest(state, posToHarvest, world)
                        }
                    }
                }
            }
        } else {
            nextBlocks = getWorkingArea().map(::BlockPos).iterator()
        }
        cooldown = 0.0
    }

    private fun tryHarvest(state: BlockState, pos: BlockPos, world: ServerLevel): Boolean {
        val block = state.block

        val inventory = inventoryComponent?.inventory
        val performedAction = inventory?.inputSlots?.any { slot ->
            val stack = inventory.getItem(slot)
            val item = stack.item
            val isCropBlock = block is CropBlock || block is StemBlock || block is SweetBerryBushBlock || block is CocoaBlock || block is NetherWartBlock
            when {
                item is BoneMealItem && isCropBlock && (block as? BonemealableBlock)?.isValidBonemealTarget(world, pos, state, BonemealSource.INTERACTION) == true && block.isBonemealSuccess(world, world.random, pos, state, BonemealSource.INTERACTION) -> {
                    stack.shrink(1)
                    block.performBonemeal(world, world.random, pos, state, BonemealSource.INTERACTION)
                    world.levelEvent(2005, pos, 0)
                    true
                }
                canHarvest(slot, state, block, item) -> {
                    if ((block is CropBlock || block is SweetBerryBushBlock) && stack.count > 1) {
                        world.setBlockAndUpdate(pos, block.defaultBlockState())
                        stack.shrink(1)
                    } else {
                        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())
                    }
                    val droppedStacks = state.getDrops(
                        LootParams.Builder(world)
                            .withParameter(LootContextParams.ORIGIN, pos.toVec3d())
                            .withParameter(LootContextParams.BLOCK_STATE, state)
                            .withParameter(LootContextParams.TOOL, ItemStack.EMPTY))

                    droppedStacks.forEach { inventory.output(it) }
                    true
                }
                block is AirBlock && canPlant(item) && stack.count > 1 -> {
                    var cropState = (item as BlockItem).block.defaultBlockState()

                    if (item.block is CocoaBlock) {
                        arrayOf(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST).firstOrNull {
                            cropState = cropState.setValue(CocoaBlock.FACING, it)
                            cropState.canSurvive(world, pos)
                        } ?: return@any false
                    }

                    if (cropState.canSurvive(world, pos) && world.isEmptyBlock(pos)) {
                        world.setBlockAndUpdate(pos, cropState)
                        stack.count--
                        true
                    } else false
                }
                else -> false
            }
        } ?: false
        if (performedAction)
            use(getEnergyCost())
        return performedAction
    }

    override fun getEnergyCost(): Long {
        val speedEnhancers = (enhancerComponent!!.getCount(Enhancer.SPEED) * 2).coerceAtLeast(1)
        return config.energyCost * speedEnhancers
    }

    private fun canPlant(item: Item) =
        item is BlockItem && (
                item.block is CropBlock
                        || item.block is StemBlock
                        || item.block == Blocks.SUGAR_CANE
                        || item.block is SweetBerryBushBlock
                        || item.block is CocoaBlock
                        || item.block is NetherWartBlock
                )

    private fun canHarvest(slot: Int, state: BlockState, block: Block, item: Item): Boolean =
        (((block is CropBlock && block.isMaxAge(state))
                || (block is SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) == 2))
                && (item is BlockItem && item.block == block || slot == 4))
                || block is StemBlock
                || block == Blocks.SUGAR_CANE
                || (block is CocoaBlock && state.getValue(CocoaBlock.AGE) == 2)
                || (block is NetherWartBlock && state.getValue(NetherWartBlock.AGE) == 3)

    override fun getWorkingArea(): AABB = AABB(worldPosition).inflate(range.toDouble(), 0.0, range.toDouble())

    fun getMaxCount(enhancer: Enhancer): Int {
        return when (enhancer) {
            Enhancer.SPEED -> return 1
            Enhancer.BUFFER -> 4
            else -> 1
        }
    }
}