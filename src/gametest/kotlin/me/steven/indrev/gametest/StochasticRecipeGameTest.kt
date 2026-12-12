package me.steven.indrev.gametest

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.recipes.machines.PulverizerRecipe
import me.steven.indrev.recipes.machines.SawmillRecipe
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.item.ItemStack
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Stochastic (chance-output) recipes: iterates the recipe 100 times and checks that the
 * observed chance-output frequency matches the recipe's declared probability within a
 * 3-sigma band (99.7% confidence); prints the observed rate and its 95% Wilson interval.
 *
 * Chance outputs are counted by total item amount, because a recipe may list the same item
 * deterministically and stochastically (sulfur: dust x2 always + dust x1 at 80%).
 */
class StochasticRecipeGameTest : MachineTestBase() {

    override fun test() {
        testSawmillSticks()
        testPulverizerSulfur()
    }

    private fun testSawmillSticks() = runStochastic(
        MachineRegistry.SAWMILL_REGISTRY, Tier.MK4,
        pick = { pickRecipe(SawmillRecipe.TYPE, preferStochastic = true) },
    )

    private fun testPulverizerSulfur() = runStochastic(
        MachineRegistry.PULVERIZER_REGISTRY, Tier.MK4,
        pick = { pickRecipe(PulverizerRecipe.TYPE, preferStochastic = true) },
    )

    private fun runStochastic(registry: MachineRegistry, tier: Tier, pick: () -> PickedRecipe) {
        val iterations = 100
        val be = placeMachine(registry, tier)
        power(be)
        val picked = pick()
        check(picked.stochastic.isNotEmpty()) { "recipe ${picked.id} has no chance outputs" }
        val outs = outputSlots(be)

        // per chance entry: hit when the output's total item amount reaches
        // deterministic same-item amount + chance amount (e.g. sulfur >= 3 of 2+1)
        val targets = picked.stochastic.map { (stack, chance) ->
            val base = picked.outputs.filter { it.`is`(stack.item) }.sumOf { it.count }
            Triple(stack.item, base + stack.count, chance)
        }
        val hits = IntArray(targets.size)

        repeat(iterations) { i ->
            compute {
                outs.forEach { s -> be.inventoryComponent!!.inventory.setItem(s, ItemStack.EMPTY) }
            }
            feedRecipe(be, picked)
            power(be)
            waitFor("iteration $i/$iterations of ${picked.id}", 600) {
                compute {
                    val inventory = be.inventoryComponent!!.inventory
                    val done = if (picked.outputs.isEmpty()) {
                        outs.any { !inventory.getItem(it).isEmpty }
                    } else {
                        picked.outputs.all { exp -> outs.any { s -> itemStackMatches(inventory.getItem(s), exp) } }
                    }
                    if (!done) be.energy = Long.MAX_VALUE
                    done
                }
            }
            compute {
                val inventory = be.inventoryComponent!!.inventory
                targets.forEachIndexed { t, (item, need, _) ->
                    val total = outs.sumOf { s -> val st = inventory.getItem(s); if (st.`is`(item)) st.count else 0 }
                    if (total >= need) hits[t]++
                }
            }
        }

        targets.forEachIndexed { t, (item, _, chance) ->
            val k = hits[t]
            val expected = iterations * chance
            val sigma = sqrt(iterations * chance * (1 - chance))
            val z = if (sigma > 0) (k - expected) / sigma else 0.0
            val (lo, hi) = wilson(k, iterations)
            println("[gametest] stochastic ${picked.id} $item: $k/$iterations observed=${k.toDouble() / iterations} expected=$chance z=$z wilson95=[$lo, $hi]")
            check(abs(z) <= 3.0) {
                "$item chance output deviates from p=$chance: $k/$iterations (expected $expected, z=$z)"
            }
        }
    }

    /** 95% Wilson score interval for k/n. */
    private fun wilson(k: Int, n: Int): Pair<Double, Double> {
        val z = 1.96
        val phat = k.toDouble() / n
        val denom = 1 + z * z / n
        val center = (phat + z * z / (2 * n)) / denom
        val spread = z * sqrt(phat * (1 - phat) / n + z * z / (4.0 * n * n)) / denom
        return (center - spread) to (center + spread)
    }
}