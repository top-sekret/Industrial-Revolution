package me.steven.indrev.blockentities.laser

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.blocks.machine.LaserBlock
import me.steven.indrev.config.MachineConfig
import me.steven.indrev.recipes.machines.LaserRecipe
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.component3
import me.steven.indrev.utils.toVec3d
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.entity.Entity
import net.minecraft.world.item.ItemStack
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundSource
import net.minecraft.sounds.SoundEvents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level
import net.minecraft.world.level.Explosion
import org.joml.Vector3f

class LaserBlockEntity(pos: BlockPos, state: BlockState) : MachineBlockEntity<MachineConfig>(Tier.MK4, MachineRegistry.LASER_EMITTER_REGISTRY, pos, state) {

    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = 0

    private var ticksUntilExplode = 100

    private var recipe: LaserRecipe? = null

    override fun machineTick() {
        if (!blockState.getValue(LaserBlock.POWERED)) {
            ticksUntilExplode = 100
            return
        }
        val facing = blockState.getValue(FacingMachineBlock.FACING)
        val containerPos = worldPosition.relative(facing, 4)

        val container = level?.getBlockEntity(containerPos) as? CapsuleBlockEntity

        if (container == null) {
            ticksUntilExplode--
            if (ticksUntilExplode < 0) explode()
            return
        } else {
            ticksUntilExplode = 100
            BlockPos.betweenClosed(worldPosition.relative(facing), worldPosition.relative(facing, 3)).forEach {
                level?.destroyBlock(it, true)
            }
        }

        val stack = container.inventory[0]
        if (recipe == null) {
            recipe = LaserRecipe.TYPE.getMatchingRecipe(level as ServerLevel, stack)
                .firstOrNull { it.matches(stack, emptyList()) }
        } else if (ItemStack.isSameItem(recipe!!.outputs.first().stack, stack)) {
            return
        }

        if (recipe?.matches(stack, emptyList()) != true) {
            level?.destroyBlock(containerPos, false)
            recipe = null
            return
        }

        if (!use(config.energyCost)) {
            level?.setBlockAndUpdate(worldPosition, blockState.setValue(LaserBlock.POWERED, false))
            return
        }

        val (x, y, z) = scale(facing.vec3f(), 3.0f)
        val damageArea = AABB(worldPosition).expandTowards(x.toDouble(), y.toDouble(), z.toDouble()).let {
            when {
                facing.axis.isVertical ->
                    it.contract(0.3, 0.0, 0.3)
                facing.axis == Direction.Axis.X ->
                    it.contract(0.0, 0.3, 0.3)
                else ->
                    it.contract(0.3, 0.3, 0.0)
            }
        }
        level?.getEntitiesOfClass(Entity::class.java, damageArea) { true }?.forEach {
            it.igniteForTicks(1000)
         //   it.damage(LaserBlock.LASER_DAMAGE_SOURCE, 2f)
        }

        val progress = stack.components.getOrDefault(IRDataComponents.LASER_PROGRESS, 0.0)
        if (progress >= recipe!!.ticks) {
            container.inventory[0] = recipe!!.craft(null as RandomSource?).first()
            container.setChanged()
            container.sync()
            level?.updateNeighborsAt(containerPos, container.blockState.block, null)
        } else
            stack.set(IRDataComponents.LASER_PROGRESS, progress + config.energyCost)
    }

    @Environment(EnvType.CLIENT)
    override fun machineClientTick() {
        if (blockState.getValue(LaserBlock.POWERED)) {
            if (!isEmittingLaser()) {
                if (level!!.random.nextDouble() > 0.7) {
                    spawnParticles(level!!, worldPosition, isFire = true)
                    level!!.playLocalSound(
                        worldPosition.x.toDouble() + 0.5,
                        worldPosition.y.toDouble() + 0.5,
                        worldPosition.z.toDouble() + 0.5,
                        SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.BLOCKS,
                        0.6f,
                        0.8f,
                        false
                    )
                }
                return
            }
            spawnParticles(level!!, worldPosition, 0.4)
        }
    }

    private fun spawnParticles(world: Level, pos: BlockPos, width: Double = 0.5625, isFire: Boolean = false) {
        val random = world.random
        val facing = blockState.getValue(FacingMachineBlock.FACING)
        repeat(6) {
            val axis = facing.axis
            val x = if (axis != Direction.Axis.X) 0.7 - random.nextDouble() * width else 0.0
            val y = if (axis != Direction.Axis.Y) 0.7 - random.nextDouble() * width else 0.0
            val z = if (axis != Direction.Axis.Z) 0.7 - random.nextDouble() * width else 0.0
            val source = Vec3(pos.x + x, pos.y + y, pos.z + z).let {
                val (x, y, z) = facing.step()
                if (x > 0 || y > 0 || z > 0)
                    it.add(Vec3(facing.step()))
                else it
            }
            val velocity = pos.relative(facing, 4).toVec3d().add(x, y, z).subtract(source).normalize().scale(0.18)
            world.addParticle(
                if (isFire) ParticleTypes.SMOKE else IndustrialRevolution.LASER_PARTICLE,
                true,
                true,
                source.x,
                source.y,
                source.z,
                if (isFire) 0.0 else velocity.x,
                if (isFire) 0.05 else velocity.y,
                if (isFire) 0.0 else velocity.z
            )
        }
    }

    fun isEmittingLaser(): Boolean {
        val facing = blockState.getValue(FacingMachineBlock.FACING)
        val containerPos = worldPosition.relative(facing, 4)
        return blockState.getValue(LaserBlock.POWERED) && level?.getBlockEntity(containerPos) as? CapsuleBlockEntity != null
    }

    private fun explode() {
        level?.explode(
            null,
            worldPosition.x.toDouble(), worldPosition.y.toDouble(), worldPosition.z.toDouble(),
            3f,
            true,
            Level.ExplosionInteraction.BLOCK
        )
    }

    companion object {
        private fun Direction.vec3f() = Vector3f(stepX.toFloat(), stepY.toFloat(), stepZ.toFloat())

        private fun scale(v: Vector3f, scale: Float): Vector3f {
            return Vector3f(v.x * scale, v.y * scale, v.z * scale)
        }
    }
}