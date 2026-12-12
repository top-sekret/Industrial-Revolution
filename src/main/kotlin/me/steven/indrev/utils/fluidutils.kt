package me.steven.indrev.utils

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import me.steven.indrev.fluids.BaseFluid
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes
import net.fabricmc.fabric.api.transfer.v1.storage.Storage
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.client.Minecraft
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.Tag
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.item.ItemStack
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.Component
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import java.util.*
import java.util.function.LongFunction


//these are just for reference, they're not used much

// NBT (de)serialization for FluidVariant via its codec (the old toNbt/fromNbt API was removed in transfer v8)
fun FluidVariant.toNbt(): CompoundTag = FluidVariant.CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow() as CompoundTag

fun fluidVariantFromNbt(nbt: Tag): FluidVariant = FluidVariant.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow()

fun ItemVariant.toNbt(): CompoundTag = ItemVariant.CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow() as CompoundTag

fun itemVariantFromNbt(nbt: Tag): ItemVariant = ItemVariant.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow()

val bucket = 81000L

val bottle = bucket / 3 // 27000 droplets

val half_bucket = bucket / 2 // 40500 droplets

val block = bucket
val ingot = block / 9 // 9000 droplets
val nugget = ingot / 9 // 1000 droplets
val scrap = ingot / 4 // 250 droplets

val mb = bucket / 1000

fun LiquidBlock.drainFluid(world: Level, pos: BlockPos, state: BlockState): Fluid {
    return if (state.getValue(LiquidBlock.LEVEL) as Int == 0) {
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), 11)
        fluid
    } else {
        Fluids.EMPTY
    }
}

//TODO fuck weakhashmaps
val fluidApiCache = WeakHashMap<Level, Long2ObjectOpenHashMap<BlockApiCache<Storage<FluidVariant>, Direction?>>>()

fun fluidStorageOf(world: ServerLevel, blockPos: BlockPos, direction: Direction): Storage<FluidVariant>? {
    return fluidApiCache
        .computeIfAbsent(world) { Long2ObjectOpenHashMap() }
        .computeIfAbsent(blockPos.asLong(), Long2ObjectFunction { BlockApiCache.create(FluidStorage.SIDED, world, blockPos) })
        .find(direction)
}


fun fluidStorageOf(world: Level, blockPos: BlockPos, direction: Direction): Storage<FluidVariant>? {
    if (world is ServerLevel)
        return fluidStorageOf(world, blockPos, direction)
    else return FluidStorage.SIDED.find(world, blockPos, direction)
}

fun fluidStorageOf(itemStack: ItemStack?): Storage<FluidVariant>? {
    return if (itemStack == null || itemStack.isEmpty) null
    else FluidStorage.ITEM.find(itemStack, ContainerItemContext.withConstant(itemStack))
}

typealias IRFluidAmount = ResourceAmount<FluidVariant>

fun IRFluidAmount.toPacket(buf: RegistryFriendlyByteBuf) {
    FluidVariant.PACKET_CODEC.encode(buf, resource)
    buf.writeLong(amount)
}

/*fun IRFluidAmount.renderGuiRect(x0: Double, y0: Double, x1: Double, y1: Double) {
    FluidKeys.get(resource.fluid).withAmount(FluidAmount.BUCKET).renderGuiRect(x0, y0, x1, y1)
}*/

fun fromPacket(buf: RegistryFriendlyByteBuf): IRFluidAmount {
    val res = FluidVariant.PACKET_CODEC.decode(buf)
    val amt = buf.readLong()
    return amt of res
}

infix fun Long.of(variant: FluidVariant) = IRFluidAmount(variant, this)

fun getTooltip(variant: FluidVariant, amount: Long, capacity: Long): List<Component> {
    val tooltips = mutableListOf<Component>()
    val id = BuiltInRegistries.BLOCK.getKey(variant.fluid.defaultFluidState().createLegacyBlock().block)
    val color = (variant.fluid as? BaseFluid)?.color ?: -1

    tooltips.add(translatable("block.${id.namespace}.${id.path}").setStyle(Style.EMPTY.withColor(color)))

    val asMb = amount / 81
    val accurate = amount / 81.0
    val prefix = when {
        accurate > asMb -> ">"
        accurate < asMb -> "<"
        else -> ""
    }
    if (capacity > 0)
        tooltips.add(translatable("$prefix$asMb / ${capacity / 81} mB"))
    else
        tooltips.add(translatable("$prefix$asMb mB"))

    if (Minecraft.getInstance().hasShiftDown()) {
        if (capacity > 0)
            tooltips.add(translatable("$amount / $capacity droplets"))
        else
            tooltips.add(translatable("$amount droplets"))
    }
    
    return tooltips
}

fun renderInGui(ctx: GuiGraphicsExtractor, resource: FluidVariant, amt: Long, max: Long, x: Int, y: Int, width: Int, height: Int) {
    if (max <= 0 || amt <= 0) return
    val sprite = Minecraft.getInstance().modelManager.fluidStateModelSet.get(resource.fluid.defaultFluidState()).stillMaterial().sprite()
    val color = 0xFF000000.toInt() or (((resource.fluid as? BaseFluid)?.color ?: -1) and 0xFFFFFF)

    // draw the bottom `levelHeight` pixels of the 16x16 fluid sprite, anchored at the bottom of the rect
    val levelHeight = ((amt / max.toFloat()) * height).toInt().coerceIn(0, height)
    if (levelHeight <= 0) return
    ctx.blit(
        RenderPipelines.GUI_TEXTURED,
        sprite.atlasLocation(),
        x, y + height - levelHeight,
        0f, (16f - levelHeight),
        width, levelHeight,
        width, levelHeight,
        16, 16,
        color
    )
}

const val FULL_LIGHT = 0x00F000F0

// Original code from https://github.com/AztechMC/Modern-Industrialization/blob/f38dc066be9e249ac604a1d188786b9d4abf5c54/src/main/java/aztech/modern_industrialization/util/RenderHelper.java#L126
fun drawFluidInTank(
    ms: PoseStack,
    collector: SubmitNodeCollector,
    fluid: FluidVariant,
    fill: Float,
    // 26.2: caller-resolved tint (FluidVariantRendering.getColor - biome aware in-world).
    // BaseFluid.color no longer exists; -1 falls back to white.
    color: Int = -1
) {
    val width = 1.8f / 16f
    var fill = fill
    val sprite = Minecraft.getInstance().modelManager.fluidStateModelSet.get(fluid.fluid.defaultFluidState()).stillMaterial().sprite()
    val tint = if (color == -1) 0xFFFFFF else color
    val r = ((tint shr 16) and 0xFF) / 255f
    val g = ((tint shr 8) and 0xFF) / 255f
    val b = (tint and 0xFF) / 255f

    // Make sure fill is within [TANK_W, 1 - TANK_W]
    fill = width + (1 - 2 * width) * Math.min(1f, Math.max(fill, 0f))
    // Top and bottom positions of the fluid inside the tank
    var topHeight = fill
    var bottomHeight: Float = width
    // Render gas from top to bottom
    if (FluidVariantAttributes.isLighterThanAir(fluid)) {
        topHeight = 1 - width
        bottomHeight = 1 - fill
    }

    // 26.2: getU/getV take normalized [0,1] fractions; 16f (full sprite) becomes 1f.
    val u0 = sprite.getU(0f)
    val u1 = sprite.getU(1f)
    val v0 = sprite.getV(0f)
    val v1 = sprite.getV(1f)
    collector.submitCustomGeometry(ms, RenderTypes.entityTranslucent(sprite.atlasLocation()), { pose, buffer ->
        fun vertex(x: Float, y: Float, z: Float, u: Float, v: Float) {
            // 26.2: the entity vertex format requires a normal; omitting it throws "Missing elements in vertex".
            buffer.addVertex(pose, x, y, z).setColor(r, g, b, 1f).setUv(u, v).setLight(FULL_LIGHT).setOverlay(OverlayTexture.NO_OVERLAY).setNormal(0f, 1f, 0f)
        }

        // side faces
        vertex(width, topHeight, width, u0, v0)
        vertex(1 - width, topHeight, width, u1, v0)
        vertex(1 - width, bottomHeight, width, u1, v1)
        vertex(width, bottomHeight, width, u0, v1)

        vertex(1 - width, topHeight, 1 - width, u0, v0)
        vertex(width, topHeight, 1 - width, u1, v0)
        vertex(width, bottomHeight, 1 - width, u1, v1)
        vertex(1 - width, bottomHeight, 1 - width, u0, v1)

        vertex(width, topHeight, 1 - width, u0, v0)
        vertex(width, topHeight, width, u1, v0)
        vertex(width, bottomHeight, width, u1, v1)
        vertex(width, bottomHeight, 1 - width, u0, v1)

        vertex(1 - width, topHeight, width, u0, v0)
        vertex(1 - width, topHeight, 1 - width, u1, v0)
        vertex(1 - width, bottomHeight, 1 - width, u1, v1)
        vertex(1 - width, bottomHeight, width, u0, v1)

        // top cap (CCW seen from above: +Z then +X edges -> normal +Y; the previous order
        // wound it -Y and the cap was backface-culled, leaving the fluid top dark/see-through)
        vertex(width, topHeight, width, u0, v0)
        vertex(width, topHeight, 1 - width, u1, v0)
        vertex(1 - width, topHeight, 1 - width, u1, v1)
        vertex(1 - width, topHeight, width, u0, v1)

        // bottom cap (CCW seen from below: +X then +Z edges -> normal -Y)
        vertex(width, bottomHeight, width, u0, v0)
        vertex(1 - width, bottomHeight, width, u1, v0)
        vertex(1 - width, bottomHeight, 1 - width, u1, v1)
        vertex(width, bottomHeight, 1 - width, u0, v1)
    })
}
