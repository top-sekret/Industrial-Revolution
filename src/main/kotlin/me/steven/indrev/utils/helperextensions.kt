package me.steven.indrev.utils

import me.steven.indrev.api.IREntityExtension
import me.steven.indrev.inventories.IRInventory
import net.minecraft.world.entity.Entity
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.food.FoodProperties
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.entity.ai.behavior.ShufflingList
import net.minecraft.core.BlockPos
import net.minecraft.core.Vec3i
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraft.util.thread.BlockableEventLoop
import net.minecraft.world.level.Level
import org.joml.Vector3f
import java.util.concurrent.CompletableFuture

fun Level.isLoaded(pos: BlockPos): Boolean {
    return chunkSource.hasChunk(pos.x shr 4, pos.z shr 4)
}

fun <E> ShufflingList<E>.pickRandom(): E {
    return this.shuffle().entries.first().data
}

fun FoodProperties.hasNegativeEffects(): Boolean {
    return effects.any { it.first.effect.category == MobEffectCategory.HARMFUL }
}

inline fun Entity.redirectDrops(inv: IRInventory, run: () -> Unit) {
    this as IREntityExtension
    this.machineInv = inv
    run()
    this.machineInv = null
}

fun BlockPos.toVec3d() = Vec3(x.toDouble(), y.toDouble(), z.toDouble())

fun <V> BlockableEventLoop<*>.submitAndGet(task: () -> V): V {
    return (if (!this.isSameThread)
        CompletableFuture.supplyAsync(task, this)
    else
        CompletableFuture.completedFuture(task())).get()
}

inline fun AABB.any(f: (Int, Int, Int) -> Boolean): Boolean {
    for (x in minX.toInt()..maxX.toInt())
        for (y in minY.toInt()..maxY.toInt())
            for (z in minZ.toInt()..maxZ.toInt())
                if (f(x, y, z)) return true
    return false
}

inline fun AABB.forEach(f: (Int, Int, Int) -> Unit) {
    for (x in minX.toInt() until maxX.toInt())
        for (y in minY.toInt() until maxY.toInt())
            for (z in minZ.toInt() until maxZ.toInt())
                f(x, y, z)
}

inline fun <T> AABB.map(f: (Int, Int, Int) -> T): MutableList<T> {
    val list = ArrayList<T>((xsize * ysize * zsize).toInt())
    for (x in minX.toInt() until maxX.toInt())
        for (y in minY.toInt() until maxY.toInt())
            for (z in minZ.toInt() until maxZ.toInt())
                list.add(f(x, y, z))
    return list
}

operator fun AABB.contains(pos: BlockPos): Boolean {
    return contains(pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble())
}

inline fun AABB.firstOrNull(f: (Int, Int, Int) -> Boolean): BlockPos? {
    for (x in minX.toInt()..maxX.toInt())
        for (y in minY.toInt()..maxY.toInt())
            for (z in minZ.toInt()..maxZ.toInt())
                if (f(x, y, z)) return BlockPos(x, y, z)
    return null
}

operator fun Vec3i.component1() = x
operator fun Vec3i.component2() = y
operator fun Vec3i.component3() = z

operator fun Vec3.component1() = this.x
operator fun Vec3.component2() = this.y
operator fun Vec3.component3() = this.z

operator fun Vector3f.component1() = this.x
operator fun Vector3f.component2() = this.y
operator fun Vector3f.component3() = this.z

operator fun ItemStack.component1(): ItemStack = this
operator fun ItemStack.component2(): Item = item

fun <T> Collection<T>.asMutableList(): MutableList<T> {
    return this as? MutableList<T> ?: ArrayList(this)
}
