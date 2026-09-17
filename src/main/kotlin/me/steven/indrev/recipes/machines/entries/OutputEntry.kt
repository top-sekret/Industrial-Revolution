package me.steven.indrev.recipes.machines.entries

import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate

// 26.x: holds a lazy template — constructing an ItemStack during registry load fails
// ("Components not bound yet"); the stack is created on first access at runtime.
data class OutputEntry(val template: ItemStackTemplate, val chance: Double) {
    val stack: ItemStack get() = template.create()
}
