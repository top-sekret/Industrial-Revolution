package me.steven.indrev.components.multiblock

import net.minecraft.world.level.block.state.BlockState
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

open class MultiBlockComponent(
    val structureDecider: (BlockState, Level, BlockPos) -> StructureDefinition
) {
    var shouldRenderHologram = false
    var variant = 0
    private var ticks = 0
    private var cachedMatchers: MutableMap<String, MultiblockMatcher> = hashMapOf()

    open fun tick(world: Level, pos: BlockPos, blockState: BlockState) {
        ticks++
        if (ticks % 15 != 0) return
        getSelectedMatcher(world, pos, blockState).update(world, pos, blockState)
    }

    fun getSelectedMatcher(world: Level, pos: BlockPos, blockState: BlockState): MultiblockMatcher {
        val selected = structureDecider(blockState, world, pos)
        return cachedMatchers.computeIfAbsent(selected.identifier) { selected.toMatcher() }
    }

    fun isBuilt(world: Level, pos: BlockPos, blockState: BlockState, forceUpdate: Boolean = false): Boolean {
        if (forceUpdate) {
            getSelectedMatcher(world, pos, blockState).update(world, pos, blockState)
        }
        return getSelectedMatcher(world, pos, blockState).matches
    }

    fun toggleRender(isSneaking: Boolean) {
        if (!isSneaking)
            shouldRenderHologram = !shouldRenderHologram
        else
            variant++
    }

    fun readNbt(tag: CompoundTag?) {
        shouldRenderHologram = tag?.getBooleanOr("ShouldRenderHologram", false) ?: false
        variant = tag?.getIntOr("Variant", 0) ?: 0
    }

    fun writeNbt(tag: CompoundTag): CompoundTag {
        tag.putBoolean("ShouldRenderHologram", shouldRenderHologram)
        tag.putInt("Variant", variant)
        return tag
    }
}