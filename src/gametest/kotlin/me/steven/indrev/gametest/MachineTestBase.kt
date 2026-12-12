package me.steven.indrev.gametest

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blockentities.farms.AOEMachineBlockEntity
import me.steven.indrev.blockentities.crafters.CraftingMachineBlockEntity
import me.steven.indrev.recipes.machines.IRFluidRecipe
import me.steven.indrev.recipes.machines.IRRecipe
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.getRecipes
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.phys.AABB
import org.apache.commons.lang3.function.FailableConsumer
import org.apache.commons.lang3.function.FailableFunction

/**
 * Base for the machine gametests: boots a singleplayer world once per test class and exposes
 * thread-safe helpers for server-side manipulation (the test thread is neither the client nor
 * the server thread - everything touching levels/BEs goes through compute/onServer/waitFor).
 */
abstract class MachineTestBase : FabricClientGameTest {

    protected lateinit var context: ClientGameTestContext
    protected lateinit var server: TestServerContext
    protected lateinit var connection: TestServerConnection
    protected lateinit var level: ServerLevel
    protected lateinit var spawn: BlockPos
    private var cursor = 0

    override fun runTest(context: ClientGameTestContext) {
        this.context = context
        val name = this::class.java.simpleName
        val startNanos = System.nanoTime()
        IndustrialRevolution.LOGGER.info("[gametest] $name: starting")
        var failure: Throwable? = null
        try {
            context.worldBuilder().setUseConsistentSettings(true).create().use { singleplayer ->
                singleplayer.connection.waitForChunksDownload()
                this.connection = singleplayer.connection
                this.server = singleplayer.server
                // getServerLevel()/serverPlayer() must be read from the server thread
                val resolved = compute { Pair(connection.serverLevel, connection.serverPlayer.blockPosition()) }
                this.level = resolved.first
                this.spawn = resolved.second
                test()
            }
        } catch (t: Throwable) {
            failure = t
            throw t
        } finally {
            val ms = (System.nanoTime() - startNanos) / 1_000_000
            if (failure == null) {
                IndustrialRevolution.LOGGER.info("[gametest] $name: stopped OK after {} ms", ms)
            } else {
                IndustrialRevolution.LOGGER.info("[gametest] $name: stopped with FAILURE after {} ms: {}", ms, failure.toString())
            }
        }
    }

    protected abstract fun test()

    // ---------- threading ----------

    protected fun onServer(action: () -> Unit) {
        server.runOnServer(FailableConsumer<MinecraftServer, RuntimeException> { action() })
    }

    protected fun <T> compute(action: () -> T): T =
        server.computeOnServer(FailableFunction<MinecraftServer, T, RuntimeException> { action() })

    protected fun command(cmd: String) = server.runCommand(cmd)

    /** Ticks the server until [predicate] holds; fails the test with [message] on timeout. */
    protected fun waitFor(message: String, timeoutTicks: Int = 600, predicate: () -> Boolean) {
        try {
            server.waitFor({ predicate() }, timeoutTicks)
        } catch (e: AssertionError) {
            throw AssertionError("Timed out after $timeoutTicks server ticks waiting for: $message", e)
        }
    }

    /** Advances exactly [ticks] server ticks (used for negative assertions). */
    protected fun waitServerTicks(ticks: Int) {
        try {
            server.waitFor({ false }, ticks)
        } catch (_: AssertionError) {
            // expected: the predicate never holds
        }
    }

    // ---------- placement ----------

    /** Next free floating position around spawn; machines never need ground support. */
    protected fun nextPos(): BlockPos {
        val i = cursor++
        return spawn.offset(3 + (i % 4) * 3, 2, 3 + (i / 4) * 3)
    }

    protected fun placeMachine(registry: MachineRegistry, tier: Tier? = null, pos: BlockPos = nextPos()): MachineBlockEntity<*> =
        compute {
            val t = tier ?: registry.tiers.first()
            level.setBlock(pos, registry.block(t).defaultBlockState(), Block.UPDATE_ALL)
            level.getBlockEntity(pos) as? MachineBlockEntity<*>
                ?: error("no MachineBlockEntity at $pos after placing ${registry.block(t)}")
        }

    protected fun placeMachineWithState(registry: MachineRegistry, tier: Tier, pos: BlockPos, state: net.minecraft.world.level.block.state.BlockState): MachineBlockEntity<*> =
        compute {
            level.setBlock(pos, state, Block.UPDATE_ALL)
            level.getBlockEntity(pos) as? MachineBlockEntity<*>
                ?: error("no MachineBlockEntity at $pos after placing $state")
        }

    /**
     * Re-powers [be] every [ticksPerRound] until [done] holds - for machines whose energy
     * capacity is smaller than the total cost of a full operation (e.g. data card writer).
     */
    protected fun powerLoop(be: MachineBlockEntity<*>, rounds: Int, ticksPerRound: Int, done: () -> Boolean): Boolean {
        repeat(rounds) {
            if (done()) return true
            power(be)
            waitServerTicks(ticksPerRound)
        }
        return done()
    }

    protected fun setBlock(pos: BlockPos, state: net.minecraft.world.level.block.state.BlockState) =
        compute { level.setBlock(pos, state, Block.UPDATE_ALL) }

    /** Removes a machine after its subtest finished: lingering AOE machines (range 5) overlap
     *  the next position (spacing 3) and would steal mobs/drops from the following test. */
    protected fun retire(be: MachineBlockEntity<*>) =
        compute { level.setBlock(be.blockPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL) }

    // ---------- machine state ----------

    protected fun power(be: MachineBlockEntity<*>, amount: Long = Long.MAX_VALUE) = compute { be.energy = amount }

    protected fun energy(be: MachineBlockEntity<*>) = compute { be.energy }

    protected fun working(be: MachineBlockEntity<*>) = compute { be.workingState }

    protected fun give(be: MachineBlockEntity<*>, slot: Int, stack: ItemStack) =
        compute { be.inventoryComponent!!.inventory.setItem(slot, stack) }

    protected fun give(be: MachineBlockEntity<*>, slot: Int, item: Item, count: Int = 1) =
        give(be, slot, ItemStack(item, count))

    protected fun itemIn(be: MachineBlockEntity<*>, slot: Int): ItemStack =
        compute { be.inventoryComponent!!.inventory.getItem(slot) }

    protected fun inputSlots(be: MachineBlockEntity<*>) =
        compute { be.inventoryComponent!!.inventory.inputSlots.copyOf() }

    protected fun outputSlots(be: MachineBlockEntity<*>) =
        compute { be.inventoryComponent!!.inventory.outputSlots.copyOf() }

    protected fun insertFluid(be: MachineBlockEntity<*>, tank: Int, fluid: FluidVariant, amount: Long) = compute {
        be.fluidComponent!![tank].insert(fluid, amount, true)
    }

    protected fun tankAmount(be: MachineBlockEntity<*>, tank: Int) = compute { be.fluidComponent!![tank].amount }

    protected fun tankResource(be: MachineBlockEntity<*>, tank: Int) = compute { be.fluidComponent!![tank].resource }

    // ---------- recipes ----------

    /** A resolved recipe: concrete input stacks (in recipe.input order) + deterministic outputs. */
    protected class PickedRecipe(
        val id: Identifier,
        val recipe: IRRecipe,
        val inputs: List<ItemStack>,
        val fluidInputs: List<Pair<FluidVariant, Long>>,
        val outputs: List<ItemStack>,
        /** Chance (< 1.0) outputs as (stack, chance) pairs - for stochastic iteration tests. */
        val stochastic: List<Pair<ItemStack, Double>> = emptyList(),
    )

    /**
     * Picks the recipe of [type] that uses the most inputs. [needFluid]/[needItems] constrain
     * which input kinds the recipe must use (e.g. fluid infuser wants a recipe with both).
     * Ingredients resolve to their first concrete item. By default only recipes with at least
     * one deterministic (chance 1.0) output are considered; [preferStochastic] picks the
     * recipe with chance outputs instead (for iteration tests). When no candidate matches,
     * the filter is relaxed to all recipes of the type rather than failing. Only deterministic
     * outputs are returned in [PickedRecipe.outputs] for assertion; chance outputs land in
     * [PickedRecipe.stochastic]. Set [requireOutputs] false for fluid-output-only recipes.
     */
    protected fun pickRecipe(
        type: RecipeType<*>,
        needFluid: Boolean = false,
        needItems: Boolean = !needFluid,
        requireOutputs: Boolean = true,
        preferStochastic: Boolean = false,
    ): PickedRecipe = compute {
        val candidates = level.recipeAccess().getRecipes(type).entries
            .filter { it.value is IRRecipe }
            .map { (k, r) -> k to (r as IRRecipe) }
            .filter { (_, r) ->
                val hasFluid = (r as? IRFluidRecipe)?.fluidInput?.isNotEmpty() == true
                (!needFluid || hasFluid) && (!needItems || r.input.isNotEmpty())
            }
        val pool = when {
            preferStochastic -> candidates.filter { (_, r) -> r.outputs.any { it.chance < 1.0 } }
            requireOutputs -> candidates.filter { (_, r) -> r.outputs.any { it.chance >= 1.0 } }
            else -> candidates
        }.ifEmpty { candidates } // only nondeterministic recipes available: pick one anyway, callers iterate
        val best: Pair<Identifier, IRRecipe> = pool.maxWith(
            compareBy<Pair<Identifier, IRRecipe>> { it.second.input.size + ((it.second as? IRFluidRecipe)?.fluidInput?.size ?: 0) }
                .thenBy { if (it.second.outputs.any { o -> o.chance >= 1.0 }) 1 else 0 }
        ) ?: error("no recipe of type $type")
        val (key, recipes) = best
        val inputs = recipes.input.map { (ingredient, count) ->
            ItemStack(ingredient.items().findFirst().orElseThrow().value(), count)
        }
        val fluidInputs = (recipes as? IRFluidRecipe)?.fluidInput?.map { it.resource to it.amount } ?: emptyList()
        PickedRecipe(
            key, recipes, inputs, fluidInputs,
            outputs = recipes.outputs.filter { it.chance >= 1.0 }.map { it.stack.copy() },
            stochastic = recipes.outputs.filter { it.chance < 1.0 }.map { it.stack.copy() to it.chance },
        )
    }

    /** Feeds a picked recipe into [be]: inputs into the input slots (in order), fluids into the first input tank. */
    protected fun feedRecipe(be: MachineBlockEntity<*>, picked: PickedRecipe) {
        val slots = inputSlots(be)
        check(slots.isNotEmpty() || picked.fluidInputs.isNotEmpty()) { "machine has no input slots for ${picked.id}" }
        picked.inputs.forEachIndexed { i, stack ->
            // copy: the machine shrinks the stored stack in place, so the picked template
            // must never be handed out by reference (iteration tests re-feed the same recipe)
            if (slots.isNotEmpty()) give(be, slots[i % slots.size], stack.copy())
        }
        picked.fluidInputs.forEach { (fluid, amount) ->
            val tank = compute { be.fluidComponent!!.inputTanks.first() }
            insertFluid(be, tank, fluid, amount)
        }
    }

    protected fun assertOutputs(be: MachineBlockEntity<*>, picked: PickedRecipe, timeoutTicks: Int = 2000) {
        val expected = picked.outputs
        val message = "recipe ${picked.id} outputs into slots ${outputSlots(be).toList()}"
        try {
            waitFor(message, timeoutTicks) {
                compute {
                    val outs = outputSlots(be)
                    val found = if (expected.isEmpty()) {
                        // fully nondeterministic recipe: any output counts
                        outs.any { !be.inventoryComponent!!.inventory.getItem(it).isEmpty }
                    } else {
                        expected.any { exp -> outs.any { slot -> itemStackMatches(be.inventoryComponent!!.inventory.getItem(slot), exp) } }
                    }
                    // keep the machine powered while waiting: some MK1 machines (e.g. compressor:
                    // 4E/tick over 400 ticks) cannot fit a full operation cost into their buffer
                    if (!found) be.energy = Long.MAX_VALUE
                    found
                }
            }
        } catch (e: AssertionError) {
            throw AssertionError("$message; machine state: ${dumpMachine(be)}", e)
        }
    }

    /** Human-readable snapshot of a machine for debugging failed assertions. */
    protected fun dumpMachine(be: MachineBlockEntity<*>): String = compute {
        val inv = be.inventoryComponent!!.inventory
        val slots = (0 until inv.containerSize).joinToString() { s ->
            val st = inv.getItem(s)
            if (st.isEmpty) "$s:-" else "$s=${st.count}x${BuiltInRegistries.ITEM.getKey(st.item)}"
        }
        val crafting = (be as? CraftingMachineBlockEntity<*>)?.let { c ->
            val comp = c.craftingComponents.first()
            " usedRecipes=${c.usedRecipes} process=${comp.processTime}/${comp.totalProcessTime} isCrafting=${comp.isCrafting}"
        } ?: ""
        "block=${level.getBlockState(be.blockPos).block} energy=${be.energy} working=${be.workingState} slots=[$slots]$crafting"
    }

    /** For non-recipe machines (farms): waits until any output slot holds any item. */
    protected fun assertAnyOutput(be: MachineBlockEntity<*>, timeoutTicks: Int = 600) {
        val slots = outputSlots(be)
        check(slots.isNotEmpty()) { "machine has no output slots" }
        try {
            waitFor("any output in slots ${slots.toList()}", timeoutTicks) {
                compute { slots.any { !be.inventoryComponent!!.inventory.getItem(it).isEmpty } }
            }
        } catch (e: AssertionError) {
            val aoe = if (be is AOEMachineBlockEntity<*>) {
                server.computeOnServer(FailableFunction<MinecraftServer, String, RuntimeException> { srv ->
                    val area = AABB(be.blockPos).inflate(16.0, 16.0, 16.0)
                    val animals = srv.getLevel(Level.OVERWORLD)?.getEntitiesOfClass(Animal::class.java, area) ?: emptyList()
                    " animalsNearby=${animals.size} at ${animals.map { "${BuiltInRegistries.ENTITY_TYPE.getKey(it.type)}@${it.blockPosition()}(alive=${it.isAlive},hp=${it.health})" }}"
                })
            } else ""
            throw AssertionError("${e.message}; ${dumpMachine(be)};$aoe", e)
        }
    }

    protected fun itemStackMatches(actual: ItemStack, expected: ItemStack): Boolean =
        !actual.isEmpty && actual.`is`(expected.item) && actual.count >= expected.count
}