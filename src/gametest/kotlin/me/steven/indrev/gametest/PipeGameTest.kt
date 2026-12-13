package me.steven.indrev.gametest

import me.steven.indrev.blockentities.storage.TankBlockEntity
import me.steven.indrev.networks.EndpointData
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.fluidNetworkState
import me.steven.indrev.utils.itemNetworkState
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.Container
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.Fluids
import kotlin.math.sqrt

/**
 * Item/fluid pipe networks: servo endpoint transfer with strict conservation (nothing duplicated
 * or voided across source+destinations), deterministic NEAREST_FIRST/ROUND_ROBIN target choice,
 * and a binned z-test for the RANDOM mode's 50/50 split between equidistant destinations.
 *
 * Network semantics (see ItemNetwork/FluidNetwork): the servo endpoint lives on the PIPE position,
 * keyed by the direction pointing back at its container; OUTPUT = that container feeds the network,
 * default INPUT/null containers receive. Transfers run once per 20 ticks per network, MK1 caps:
 * 32 items / 1 bucket per pass. "ROUND_ROBIN" actually balances toward the least-filled container
 * (sorted by content amount), so its exact outcome is predictable too.
 */
class PipeGameTest : MachineTestBase() {

    override fun test() {
        testItemConservation()
        testFluidConservation()
        testNearestFirst()
        testRoundRobin()
        testRandomDistribution()
    }

    // ---------- conservation ----------

    private fun testItemConservation() {
        val a = anchor(16)
        placeChest(a)
        placePipe(a.east(), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        placePipe(a.east(2), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        val b = a.east(3)
        placeChest(b)
        servo(a.east(), a, EndpointData.Mode.NEAREST_FIRST)

        fillChest(a, Items.COBBLESTONE, 64)
        waitFor("64 cobblestone reach the destination chest", 400) { countItems(b, Items.COBBLESTONE) == 64L }
        val inA = countItems(a, Items.COBBLESTONE)
        val inB = countItems(b, Items.COBBLESTONE)
        check(inA == 0L && inB == 64L) { "item conservation violated: source=$inA dest=$inB total=${inA + inB} expected 64" }
        log("items: 64/64 conserved chest->chest through pipes")
    }

    private fun testFluidConservation() {
        val a = anchor(28)
        placeTank(a)
        placePipe(a.east(), IRBlockRegistry.FLUID_PIPE_MK1.defaultBlockState())
        val b = a.east(2)
        placeTank(b)
        servo(a.east(), a, EndpointData.Mode.NEAREST_FIRST, fluid = true)

        val lava = FluidVariant.of(Fluids.LAVA)
        insertTank(a, lava, bucket)
        try {
            waitFor("one bucket of lava reach the destination tank", 400) { tankFluid(b).second == bucket }
        } catch (e: AssertionError) {
            throw AssertionError("fluid transfer stalled; ${dumpFluidNetwork(a)}", e)
        }
        val (srcVariant, srcAmount) = tankFluid(a)
        val (dstVariant, dstAmount) = tankFluid(b)
        check(srcAmount == 0L && dstVariant == lava && dstAmount == bucket) {
            "fluid conservation violated: source=${srcVariant.desc(srcAmount)} dest=${dstVariant.desc(dstAmount)} expected source empty, dest $bucket lava droplets"
        }
        log("fluids: $bucket/$bucket droplets conserved tank->tank through pipes")
    }

    // ---------- deterministic target choice ----------

    private fun testNearestFirst() {
        val a = anchor(40)
        placeChest(a)
        // three-pipe run east; near chest branches off pipe 1 (dist 1), far chest caps the run (dist 3)
        placePipe(a.east(), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        placePipe(a.east(2), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        placePipe(a.east(3), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        val near = a.east().north()
        placeChest(near)
        val far = a.east(4)
        placeChest(far)
        servo(a.east(), a, EndpointData.Mode.NEAREST_FIRST)

        fillChest(a, Items.COBBLESTONE, 64)
        waitFor("all 64 items reach the NEAR chest (NEAREST_FIRST)", 400) { countItems(near, Items.COBBLESTONE) == 64L }
        check(countItems(a, Items.COBBLESTONE) == 0L) { "source not drained" }
        waitServerTicks(45) // two more transfer cycles: NEAREST must keep starving the far chest
        val farCount = countItems(far, Items.COBBLESTONE)
        check(farCount == 0L) { "NEAREST_FIRST sent $farCount items to the far chest instead of draining the near one first" }
        log("nearest: 64/64 to the near chest, far chest untouched")
    }

    private fun testRoundRobin() {
        val a = anchor(52)
        placeChest(a)
        val p = a.east()
        placePipe(p, IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        val seeded = p.north()
        placeChest(seeded)
        val dest = p.east()
        placeChest(dest)
        servo(p, a, EndpointData.Mode.ROUND_ROBIN)

        // ROUND_ROBIN balances toward the least-filled container: passes alternate
        // empty(32) -> seeded(32) -> empty(32) -> seeded(4), so 10+100 items end 46/64.
        fillChest(seeded, Items.COBBLESTONE, 10)
        fillChest(a, Items.COBBLESTONE, 100)
        waitFor("source chest drained (ROUND_ROBIN)", 400) { countItems(a, Items.COBBLESTONE) == 0L }
        val inSeeded = countItems(seeded, Items.COBBLESTONE)
        val inDest = countItems(dest, Items.COBBLESTONE)
        check(inSeeded == 46L && inDest == 64L) {
            "ROUND_ROBIN imbalance expected 46/64, got $inSeeded/$inDest (total ${inSeeded + inDest}, conservation ${if (inSeeded + inDest == 110L) "ok" else "BROKEN"})"
        }
        log("round-robin: least-filled-first balancing exact (46/64, total conserved)")
    }

    // ---------- stochastic target choice ----------

    private fun testRandomDistribution() {
        val a = anchor(64)
        placeChest(a)
        val p = a.east()
        placePipe(p, IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        val north = p.north(2)
        placePipe(p.north(), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        placeChest(north)
        val south = p.south(2)
        placePipe(p.south(), IRBlockRegistry.ITEM_PIPE_MK1.defaultBlockState())
        placeChest(south)
        servo(p, a, EndpointData.Mode.RANDOM)

        // Equidistant destinations (dist 2 each): RANDOM must split ~50/50. Each iteration seeds
        // exactly 32 items = one transfer pass = one Bernoulli trial (the whole pass goes to the
        // shuffled-first target), so the item-level binomial sigma is exact.
        val iterations = 40
        var toNorth = 0
        repeat(iterations) {
            clearChest(north)
            clearChest(south)
            fillChest(a, Items.COBBLESTONE, 32)
            waitFor("RANDOM pass $it drains the source", 300) { countItems(a, Items.COBBLESTONE) == 0L }
            val n = countItems(north, Items.COBBLESTONE)
            val s = countItems(south, Items.COBBLESTONE)
            check(n + s == 32L) { "RANDOM pass $it violated conservation: north=$n south=$s" }
            if (n == 32L) toNorth++
        }
        val expected = iterations / 2.0
        val sigma = sqrt(iterations * 0.25)
        val z = (toNorth - expected) / sigma
        val (lo, hi) = wilson(toNorth, iterations)
        log("random: $toNorth/$iterations north z=$z wilson95=[$lo, $hi]")
        check(kotlin.math.abs(z) <= 3.0) {
            "RANDOM servo mode deviates from 50/50: $toNorth/$iterations north (expected $expected, z=$z)"
        }
    }

    // ---------- helpers ----------

    private fun anchor(z: Int): BlockPos = spawn.offset(0, 2, z)

    private fun log(message: String) =
        me.steven.indrev.IndustrialRevolution.LOGGER.info("[gametest] PipeGameTest: $message")

    private fun placeChest(pos: BlockPos) = compute {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL)
        level.getBlockEntity(pos) as? Container ?: error("no chest block entity at $pos")
    }

    private fun placeTank(pos: BlockPos) = compute {
        level.setBlock(pos, IRBlockRegistry.TANK_BLOCK.defaultBlockState(), Block.UPDATE_ALL)
        level.getBlockEntity(pos) as? TankBlockEntity ?: error("no TankBlockEntity at $pos")
    }

    private fun placePipe(pos: BlockPos, state: BlockState) =
        compute { level.setBlock(pos, state, Block.UPDATE_ALL) }

    /** Mark the pipe face touching [containerPos] as an OUTPUT servo feeding the network. */
    private fun servo(pipePos: BlockPos, containerPos: BlockPos, mode: EndpointData.Mode, fluid: Boolean = false) = compute {
        val dir = Direction.entries.first { pipePos.relative(it) == containerPos }
        val state = if (fluid) level.fluidNetworkState else level.itemNetworkState
        state.getEndpointData(pipePos, dir, true)!!
            .apply { type = EndpointData.Type.OUTPUT; this.mode = mode }
    }

    private fun fillChest(pos: BlockPos, item: Item, count: Int) = compute {
        val chest = level.getBlockEntity(pos) as Container
        var left = count
        for (slot in 0 until chest.containerSize) {
            if (left <= 0) break
            val put = minOf(left, item.defaultMaxStackSize)
            chest.setItem(slot, ItemStack(item, put))
            left -= put
        }
        check(left == 0) { "cannot fit $count $item into the chest at $pos" }
    }

    private fun clearChest(pos: BlockPos) = compute {
        val chest = level.getBlockEntity(pos) as Container
        for (slot in 0 until chest.containerSize) chest.setItem(slot, ItemStack.EMPTY)
    }

    private fun countItems(pos: BlockPos, item: Item): Long = compute {
        val chest = level.getBlockEntity(pos) as Container
        (0 until chest.containerSize).sumOf { slot ->
            val stack = chest.getItem(slot)
            if (stack.`is`(item)) stack.count.toLong() else 0L
        }
    }

    private fun dumpFluidNetwork(source: BlockPos): String = compute {
        val pipe = source.east()
        val state = level.fluidNetworkState
        val net = state.networksByPos[pipe.asLong()]
        val netInfo = if (net == null) "NO fluid network at $pipe" else
            "network(pipes=${net.pipes.map { it.toString() }}, containers=${net.containers.keys.map { it.toString() }})"
        val ep = state.getEndpointData(pipe, Direction.WEST)
        val pipeBE = level.getBlockEntity(pipe)
        "src=${tankFluid(source).second} dst=${tankFluid(source.east(2)).second} $netInfo endpoint(pipe@WEST)=${ep?.type}/${ep?.mode} pipeBE=$pipeBE"
    }

    private fun insertTank(pos: BlockPos, fluid: FluidVariant, amount: Long) = compute {
        val tank = (level.getBlockEntity(pos) as TankBlockEntity).fluidComponent[0]
        val inserted = tank.insert(fluid, amount, true)
        check(inserted == amount) { "tank insert at $pos placed $inserted/$amount" }
    }

    private fun tankFluid(pos: BlockPos): Pair<FluidVariant, Long> = compute {
        val tank = (level.getBlockEntity(pos) as TankBlockEntity).fluidComponent[0]
        tank.variant to tank.amount
    }

    private fun FluidVariant.desc(amount: Long) = "${if (isBlank) "blank" else "fluid"}x$amount"

    /** 95% Wilson score interval for k/n (same as StochasticRecipeGameTest). */
    private fun wilson(k: Int, n: Int): Pair<Double, Double> {
        val z = 1.96
        val phat = k.toDouble() / n
        val denom = 1 + z * z / n
        val center = (phat + z * z / (2 * n)) / denom
        val spread = z * sqrt(phat * (1 - phat) / n + z * z / (4.0 * n * n)) / denom
        return (center - spread) to (center + spread)
    }
}