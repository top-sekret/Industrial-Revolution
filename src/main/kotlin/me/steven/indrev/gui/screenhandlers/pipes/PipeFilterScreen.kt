package me.steven.indrev.gui.screenhandlers.pipes

import io.github.cottonmc.cotton.gui.client.CottonInventoryScreen
import net.minecraft.world.entity.player.Player
import me.steven.indrev.utils.literal

class PipeFilterScreen(val screenHandler: PipeFilterScreenHandler, val player: Player) : CottonInventoryScreen<PipeFilterScreenHandler>(screenHandler, player, literal("Item Pipe Filter"))