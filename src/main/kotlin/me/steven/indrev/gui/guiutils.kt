package me.steven.indrev.gui

import io.github.cottonmc.cotton.gui.SyncedGuiDescription
import io.github.cottonmc.cotton.gui.ValidatedSlot
import io.github.cottonmc.cotton.gui.client.BackgroundPainter
import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.*
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import io.github.cottonmc.cotton.gui.widget.icon.Icon
import io.netty.buffer.Unpooled
import me.steven.indrev.blockentities.BaseBlockEntity
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blockentities.crafters.CraftingMachineBlockEntity
import me.steven.indrev.blockentities.farms.AOEMachineBlockEntity
import me.steven.indrev.gui.widgets.machines.energyBar
import me.steven.indrev.gui.widgets.machines.temperatureBar
import me.steven.indrev.gui.widgets.misc.WText
import me.steven.indrev.gui.widgets.misc.WTooltipedItemSlot
import me.steven.indrev.items.upgrade.IREnhancerItem
import me.steven.indrev.packets.common.ToggleFactoryStackSplittingPacket
import me.steven.indrev.utils.UPGRADE_SLOT_PANEL_PAINTER
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.inventory.ContainerLevelAccess
import me.steven.indrev.utils.translatable
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

fun WGridPanel.add(w: WWidget, x: Double, y: Double, width: Double, height: Double) {
    this.add(w, x.toInt(), y.toInt(), width.toInt(), height.toInt())
    w.setLocation((x * 18).toInt(), (y * 18).toInt())
}

fun WGridPanel.add(w: WWidget, x: Double, y: Double) {
    this.add(w, x.toInt(), y.toInt())
    w.setLocation((x * 18).toInt(), (y * 18).toInt())
}

val SPLIT_ON_ICON = identifier("textures/gui/split_on.png")
val SPLIT_OFF_ICON = identifier("textures/gui/split_off.png")

fun SyncedGuiDescription.configure(
    titleId: String,
    ctx: ContainerLevelAccess,
    playerInventory: Inventory,
    blockInventory: Container,
    panel: WGridPanel = rootPanel as WGridPanel,
    invPos: Double = 4.0,
    widgetPos: Double = 0.15
) {
    panel.setSize(150, 120)
    panel.add(createPlayerInventoryPanel(), 0.0, invPos)
    val title = WText(translatable(titleId), HorizontalAlignment.CENTER, 0x404040)
    var titlePos = 4.7

    ctx.execute { world, blockPos ->
        val blockEntity = world.getBlockEntity(blockPos) as BaseBlockEntity

        val energyWidget = energyBar(blockEntity)
        panel.add(energyWidget, 0.1, widgetPos)

        if (blockEntity is MachineBlockEntity<*> && blockEntity.enhancerComponent != null) {
            addUpgradeSlots(blockEntity, blockInventory, world, panel)
        }

        if (blockEntity is MachineBlockEntity<*> && blockEntity.temperatureComponent != null) {
            titlePos += 0.5
            addTemperatureWidget(blockEntity, panel, blockInventory, world, widgetPos)
        }

        if (blockEntity is AOEMachineBlockEntity<*>) {
            addAOEWidgets(world, blockEntity, panel)
        }

        if (blockEntity is CraftingMachineBlockEntity<*> && blockEntity.craftingComponents.size > 1) {
            addSplitStackButton(blockEntity, blockPos, world, panel)
        }
    }
    panel.add(title, titlePos, 0.0)
}

fun addSplitStackButton(blockEntity: CraftingMachineBlockEntity<*>, blockPos: BlockPos, world: Level, panel: WGridPanel) {
    val buttonPanel = WGridPanel()
    val button = object : WButton() {
        init {
            if (world.isClientSide) {
                icon = Icon { matrices, x, y, size ->
                    val id = if (blockEntity.isSplitOn) SPLIT_ON_ICON else SPLIT_OFF_ICON
                    ScreenDrawing.texturedRect(matrices, x + 1, y + 1, size, size, id, -1)
                }
            }
        }

        override fun addTooltip(tooltip: TooltipBuilder?) {
            tooltip?.add(translatable("gui.indrev.button.auto_split"))
        }
    }
    button.setOnClick {
        blockEntity.isSplitOn = !blockEntity.isSplitOn
        val buf = FriendlyByteBuf(Unpooled.buffer())
        buf.writeBlockPos(blockPos)
        ClientPlayNetworking.send(ToggleFactoryStackSplittingPacket.SPLIT_STACKS_PACKET, buf)
    }
    if (world.isClientSide)
        buttonPanel.backgroundPainter = UPGRADE_SLOT_PANEL_PAINTER
    buttonPanel.add(button, 0, 0)
    panel.add(buttonPanel, 9.7, 4.2)
    button.setSize(20, 20)
}

fun addUpgradeSlots(blockEntity: MachineBlockEntity<*>, blockInventory: Container, world: Level, panel: WGridPanel) {
    val enhancerComponent = blockEntity.enhancerComponent!!
    val slotPanel = WGridPanel()
    for ((i, slot) in enhancerComponent.slots.withIndex()) {
        val s =
            object : WTooltipedItemSlot(inventory = blockInventory, startIndex = slot, emptyTooltip = mutableListOf(translatable("gui.indrev.upgrade_slot_type"))) {
                override fun createSlotPeer(inventory: Container?, index: Int, x: Int, y: Int): ValidatedSlot {
                    return object : ValidatedSlot(inventory, index, x, y) {
                        override fun getMaxStackSize(stack: ItemStack): Int {
                            val upgrade = (stack.item as? IREnhancerItem)?.enhancer ?: return 0
                            return enhancerComponent.maxSlotCount(upgrade)
                        }
                    }
                }
            }
        if (world.isClientSide)
            s.backgroundPainter = if (enhancerComponent.isLocked(slot, blockEntity.tier)) getLockedSlotPainter(
                blockInventory,
                slot
            ) else getUpgradeSlotPainter(blockInventory, slot)
        slotPanel.add(s, 0, i)
    }
    if (world.isClientSide)
        slotPanel.backgroundPainter = UPGRADE_SLOT_PANEL_PAINTER
    panel.add(slotPanel, 9.7, -0.25)
}

fun addTemperatureWidget(blockEntity: MachineBlockEntity<*>, panel: WGridPanel, blockInventory: Container, world: Level, widgetPos: Double) {
    panel.add(temperatureBar(blockEntity), 0.95, widgetPos)
    val coolerSlot =
        WTooltipedItemSlot.of(blockInventory, blockEntity.inventoryComponent!!.inventory.coolerSlot!!, translatable("gui.indrev.cooler_slot_type"))
    if (world.isClientSide)
        coolerSlot.backgroundPainter = getCoolerSlotPainter(blockInventory, 1)
    panel.add(coolerSlot, 0.75, widgetPos + 2.6)
}

fun addAOEWidgets(world: Level, blockEntity: AOEMachineBlockEntity<*>, panel: WGridPanel) {
    val buttonPanel = WGridPanel()
    val button = object : WButton() {
        override fun addTooltip(information: TooltipBuilder?) {
            information?.add(translatable("block.indrev.aoe.toggle.${blockEntity.renderWorkingArea}"))
        }
    }
    button.setOnClick {
        blockEntity.renderWorkingArea = !blockEntity.renderWorkingArea
    }
    if (world.isClientSide) {
        button.icon = Icon { matrices, x, y, _ ->
            ScreenDrawing.texturedRect(matrices,x + 1, y + 1, 16, 16, identifier("textures/gui/range_icon.png"), -1)
        }
        buttonPanel.backgroundPainter = UPGRADE_SLOT_PANEL_PAINTER
    }
    buttonPanel.add(button, 0, 0)
    panel.add(buttonPanel, 9.7, 4.2)
    button.setSize(20, 20)
}

fun WItemSlot.setPainterSafe(ctx: ContainerLevelAccess, painter: () -> BackgroundPainter) {
    ctx.execute { world, _ ->
        if (world.isClientSide) this.backgroundPainter = painter()
    }
}

fun WItemSlot.setIcon(ctx: ContainerLevelAccess, inventory: Container, slot: Int, identifier: ResourceLocation) {
    setPainterSafe(ctx) {
        BackgroundPainter { matrices, left, top, widget ->
            BackgroundPainter.SLOT.paintBackground(matrices, left, top, widget)
            if (inventory.getItem(slot).isEmpty)
                ScreenDrawing.texturedRect(matrices, left + 1, top + 1, 16, 16, identifier, -1)
        }
    }
}

val POWER_ICON_ID = identifier("textures/gui/power_icon.png")

fun getEnergySlotPainter(inventory: Container, slot: Int) = BackgroundPainter { matrices, left, top, widget ->
    BackgroundPainter.SLOT.paintBackground(matrices, left, top, widget)
    if (inventory.getItem(slot).isEmpty)
        ScreenDrawing.texturedRect(matrices, left, top, 18, 18, POWER_ICON_ID, -1)
}

val VENT_ICON_ID = identifier("textures/gui/vent_icon.png")

fun getCoolerSlotPainter(inventory: Container, slot: Int) = BackgroundPainter { matrices, left, top, widget ->
    BackgroundPainter.SLOT.paintBackground(matrices, left, top, widget)
    if (inventory.getItem(slot).isEmpty)
        ScreenDrawing.texturedRect(matrices, left, top, 18, 18, VENT_ICON_ID, -1)
}

val UPGRADE_ICON_ID = identifier("textures/gui/upgrade_icon.png")

fun getUpgradeSlotPainter(inventory: Container, slot: Int) = BackgroundPainter { matrices, left, top, widget ->
    BackgroundPainter.SLOT.paintBackground(matrices, left, top, widget)
    if (inventory.getItem(slot).isEmpty)
        ScreenDrawing.texturedRect(matrices, left, top, 18, 18, UPGRADE_ICON_ID, -1)
}

val LOCKED_ICON_ID = identifier("textures/gui/locked_icon.png")

fun getLockedSlotPainter(inventory: Container, slot: Int) = BackgroundPainter { matrices, left, top, widget ->
    BackgroundPainter.SLOT.paintBackground(matrices, left, top, widget)
    if (inventory.getItem(slot).isEmpty)
        ScreenDrawing.texturedRect(matrices, left, top, 18, 18, LOCKED_ICON_ID, -1)
}
