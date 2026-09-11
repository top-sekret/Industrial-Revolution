package me.steven.indrev.utils

import com.google.gson.JsonElement
import me.shedaniel.math.Point
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.gui.widgets.machines.TANK_BOTTOM
import net.fabricmc.fabric.api.item.v1.FabricItemSettings
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner
import net.minecraft.client.resources.model.Material
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.Container
import net.minecraft.world.item.Item
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.network.chat.MutableComponent
import net.minecraft.util.FormattedCharSequence
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.ChunkPos
import net.minecraft.core.Direction
import net.minecraft.core.Registry
import org.joml.Vector2i


val EMPTY_INT_ARRAY = intArrayOf()

fun identifier(id: String) = ResourceLocation(IndustrialRevolution.MOD_ID, id)

fun blockSpriteId(id: String) = Material(InventoryMenu.BLOCK_ATLAS, identifier(id))

fun ResourceLocation.block(block: Block): ResourceLocation {
    Registry.register(BuiltInRegistries.BLOCK, this, block)
    return this
}

fun ResourceLocation.fluid(fluid: Fluid): ResourceLocation {
    Registry.register(BuiltInRegistries.FLUID, this, fluid)
    return this
}

fun ResourceLocation.item(item: Item): ResourceLocation {
    Registry.register(BuiltInRegistries.ITEM, this, item)
    if (!hide(this)) {
        ItemGroupEvents.modifyEntriesEvent(IndustrialRevolution.MOD_GROUP_KEY).register { entries ->
            entries.accept(item)
        }
    }
    return this
}

fun ResourceLocation.blockEntityType(entityType: BlockEntityType<*>): ResourceLocation {
    Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, this, entityType)
    return this
}

fun itemSettings(): FabricItemSettings = FabricItemSettings()//.group(IndustrialRevolution.MOD_GROUP) //TODO

fun <T : AbstractContainerMenu> ResourceLocation.registerScreenHandler(
    f: (Int, Inventory, ContainerLevelAccess) -> T
): ExtendedScreenHandlerType<T> =
    ScreenHandlerRegistry.registerExtended(this) { syncId, inv, buf ->
        f(syncId, inv, ContainerLevelAccess.create(inv.player.level(), buf.readBlockPos()))
    } as ExtendedScreenHandlerType<T>


fun ChunkPos.toNbt() = CompoundTag().also {
    it.putInt("x", x)
    it.putInt("z", z)
}

fun getChunkPos(nbt: CompoundTag) = ChunkPos(nbt.getInt("x"), nbt.getInt("z"))

fun getFluidFromJson(json: JsonElement): Array<IRFluidAmount> {
    if (json.isJsonArray) {
        return json.asJsonArray.map { getFluidFromJson(it.asJsonObject).toList() }.flatten().toTypedArray()
    } else {
        val json = json.asJsonObject
        val fluidId = json.get("fluid").asString
        val fluidKey = FluidVariant.of(BuiltInRegistries.FLUID.get(ResourceLocation(fluidId)))
        val fluidAmount = json.get("amount").asLong
        return arrayOf(fluidAmount of fluidKey)
    }
}

fun createREIFluidWidget(widgets: MutableList<Widget>, startPoint: Point, fluid: IRFluidAmount) {
    widgets.add(Widgets.createTexturedWidget(TANK_BOTTOM.image, startPoint.x, startPoint.y, 0f, 0f, 16, 52, 16, 52))
    widgets.add(Widgets.createDrawableWidget { ctx, mouseX, mouseY, _ ->
        val matrices = ctx.pose()
        renderInGui(matrices, fluid.resource, fluid.amount, fluid.amount, startPoint.x + 1, startPoint.y + 1+50, 14, 50)
        if (mouseX > startPoint.x && mouseX < startPoint.x + 16 && mouseY > startPoint.y && mouseY < startPoint.y + 52) {
            val information = mutableListOf<FormattedCharSequence>()
            information.addAll(getTooltip(fluid.resource, fluid.amount, -1).map { it.getVisualOrderText() })
            Minecraft.getInstance().screen?.setTooltipForNextRenderPass(information, { screenWidth, screenHeight, x, y, width, height -> Vector2i(mouseX, mouseY) }, true)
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
fun <T : Recipe<Container>> RecipeManager.getRecipes(type: RecipeType<T>) = byType(type) as Map<ResourceLocation, T>

fun translatable(text: String, vararg args: Any): MutableComponent = Component.translatable(text, *args)
fun literal(text: String): MutableComponent = Component.literal(text)

val EMPTY = literal("")

fun <T> MutableIterator<T>.sumOf(selector: (T) -> Long): Long {
    var sum = 0L
    this.forEachRemaining { sum += selector(it) }
    return sum
}