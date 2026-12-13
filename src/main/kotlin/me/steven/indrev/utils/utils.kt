package me.steven.indrev.utils

import com.google.gson.JsonElement
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.gui.widgets.machines.TANK_BOTTOM
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner
import net.minecraft.core.BlockPos
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import org.joml.Matrix4f
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt
import net.minecraft.world.item.component.Compostable
import net.minecraft.world.item.component.CookingFuel
import java.util.Optional

import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.Container
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.RecipeInput
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.InteractionResult
import net.minecraft.network.chat.MutableComponent
import net.minecraft.util.FormattedCharSequence
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.ChunkPos
import net.minecraft.core.Direction
import net.minecraft.core.Registry
import org.joml.Vector2i


val EMPTY_INT_ARRAY = intArrayOf()

fun identifier(id: String) = Identifier.fromNamespaceAndPath(IndustrialRevolution.MOD_ID, id)

fun blockSpriteId(id: String) = identifier(id)

// 26.2's ItemStack.is takes a Predicate<Holder<Item>>; these keep the old call style working
fun ItemStack.isItem(item: Item): Boolean = this.item == item

fun ItemStack.isItem(tag: TagKey<Item>): Boolean = this.item.builtInRegistryHolder().`is`(tag)

fun Identifier.block(block: Block): Identifier {
    Registry.register(BuiltInRegistries.BLOCK, this, block)
    return this
}

fun Identifier.fluid(fluid: Fluid): Identifier {
    Registry.register(BuiltInRegistries.FLUID, this, fluid)
    return this
}

fun Identifier.item(item: Item): Identifier {
    Registry.register(BuiltInRegistries.ITEM, this, item)
    if (!hide(this)) {
        CreativeModeTabEvents.modifyOutputEvent(IndustrialRevolution.MOD_GROUP_KEY).register { output ->
            output.accept(item)
        }
    }
    return this
}

fun Identifier.blockEntityType(entityType: BlockEntityType<*>): Identifier {
    Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, this, entityType)
    return this
}

// 26.2: Item/Block constructors require the registry id to be set on their Properties up front,
// so every construction site must pass the (future) registry path here.
fun itemSettings(id: String): Item.Properties = Item.Properties().setId(ResourceKey.create(Registries.ITEM, identifier(id)))

fun BlockBehaviour.Properties.withId(id: String): BlockBehaviour.Properties = setId(ResourceKey.create(Registries.BLOCK, identifier(id)))

fun <T : AbstractContainerMenu> Identifier.registerScreenHandler(
    f: (Int, Inventory, ContainerLevelAccess) -> T
): ExtendedMenuType<T, BlockPos> =
    ExtendedMenuType(
        { syncId, inv, pos -> f(syncId, inv, ContainerLevelAccess.create(inv.player.level(), pos)) },
        BlockPos.STREAM_CODEC
    ).also { Registry.register(BuiltInRegistries.MENU, this, it) }

fun <T : AbstractContainerMenu, D : Any> Identifier.registerExtendedScreenHandler(
    codec: StreamCodec<RegistryFriendlyByteBuf, D>,
    f: (Int, Inventory, D) -> T
): ExtendedMenuType<T, D> =
    ExtendedMenuType(
        { syncId, inv, data -> f(syncId, inv, data) },
        codec
    ).also { Registry.register(BuiltInRegistries.MENU, this, it) }

fun sidedSuccess(clientSide: Boolean): InteractionResult = if (clientSide) InteractionResult.SUCCESS else InteractionResult.CONSUME


fun ChunkPos.toNbt() = CompoundTag().also {
    it.putInt("x", x)
    it.putInt("z", z)
}

fun getChunkPos(nbt: CompoundTag) = ChunkPos(nbt.getInt("x").orElse(0), nbt.getInt("z").orElse(0))

fun getFluidFromJson(json: JsonElement): Array<IRFluidAmount> {
    if (json.isJsonArray) {
        return json.asJsonArray.map { getFluidFromJson(it.asJsonObject).toList() }.flatten().toTypedArray()
    } else {
        val json = json.asJsonObject
        val fluidId = json.get("fluid").asString
        val fluidKey = FluidVariant.of(BuiltInRegistries.FLUID.get(Identifier.parse(fluidId)).orElseThrow().value())
        val fluidAmount = json.get("amount").asLong
        return arrayOf(fluidAmount of fluidKey)
    }
}

fun createREIFluidWidget(widgets: MutableList<Widget>, x: Int, y: Int, fluid: IRFluidAmount) {
    widgets.add(Widgets.createTexturedWidget(TANK_BOTTOM.image, x, y, 16, 52))
    widgets.add(Widgets.createDrawableWidget { ctx, mouseX, mouseY, _ ->
        renderInGui(ctx, fluid.resource, fluid.amount, fluid.amount, x + 1, y + 1 + 50, 14, 50)
        if (mouseX > x && mouseX < x + 16 && mouseY > y && mouseY < y + 52) {
            val information = mutableListOf<FormattedCharSequence>()
            information.addAll(getTooltip(fluid.resource, fluid.amount, -1).map { it.getVisualOrderText() })
            ctx.setTooltipForNextFrame(Minecraft.getInstance().font, information, { screenWidth, screenHeight, tx, ty, width, height -> Vector2i(mouseX, mouseY) }, mouseX, mouseY, true)
        }
    })
}

fun pack(dirs: Collection<Direction>): Byte {
    var i = 0
    dirs.forEach { dir -> i = i or (1 shl dir.get3DDataValue()) }
    return i.toByte()
}

fun unpack(byte: Byte): List<Direction> {
    val i = byte.toInt()
    return DIRECTIONS.filter { dir -> i and (1 shl dir.get3DDataValue()) != 0 }
}

private val DIRECTIONS = Direction.values()

val Fluid?.rawId: Int
    get() = BuiltInRegistries.FLUID.getId(this)

inline fun <T> transaction(block: (Transaction) -> T) = Transaction.openOuter().use(block)

@Suppress("UNCHECKED_CAST")
fun <T : Recipe<*>> RecipeManager.getRecipes(type: RecipeType<T>): Map<Identifier, T> =
    this.getRecipes()
        .map { it as RecipeHolder<T> }
        .filter { it.value().type == type }
        .associate { it.id().identifier() to it.value() }

fun translatable(text: String, vararg args: Any): MutableComponent = Component.translatable(text, *args)
fun literal(text: String): MutableComponent = Component.literal(text)

val EMPTY = literal("")

fun <T> MutableIterator<T>.sumOf(selector: (T) -> Long): Long {
    var sum = 0L
    this.forEachRemaining { sum += selector(it) }
    return sum
}

// 26.3: PoseStack.mulPose only accepts Matrix4fc/Transformation; Axis.rotationDegrees
// still returns a Quaternionf, so convert to a rotation matrix.
fun PoseStack.rotate(axis: Axis, degrees: Float) {
    mulPose(axis.rotationDegrees(degrees).get(Matrix4f()))
}

// 26.3: furnace fuel and compostability are per-stack components with context-resolvable
// loot number providers; literals resolve without a level, data-driven references need one.
fun ItemStack.cookingBurnTime(level: Level?): Int =
    resolveContextInt(level, DataComponents.COOKING_FUEL) { it.burnTime() }

fun ItemStack.compostLayers(level: Level?): Int =
    resolveContextInt(level, DataComponents.COMPOSTABLE) { it.layers() }

private fun <T : Any> ItemStack.resolveContextInt(
    level: Level?,
    component: DataComponentType<T>,
    extractor: (T) -> ResolvableInt
): Int {
    val resolvable = get(component)?.let(extractor) ?: return 0
    if (resolvable is ResolvableInt.Constant) return resolvable.value()
    val serverLevel = level as? ServerLevel ?: return 0
    val context = LootContext.Builder(LootParams.Builder(serverLevel)
        .create(LootContextParamSets.EMPTY)).create(Optional.empty())
    return ResolvableInt.getFromItem(this, component, extractor, context, 0)
}