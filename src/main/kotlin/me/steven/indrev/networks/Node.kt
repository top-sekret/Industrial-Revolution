package me.steven.indrev.networks

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

data class Node(val origin: BlockPos, val target: BlockPos, val dist: Int, val direction: Direction) : Comparable<Node> {
    override fun compareTo(other: Node): Int {
        return when {
            this.dist > other.dist -> 1
            this.dist < other.dist -> -1
            else -> 0
        }
    }
}