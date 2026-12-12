package me.steven.indrev

import me.steven.indrev.api.IRServerPlayerEntityExtension
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.items.armor.ReinforcedElytraItem
import me.steven.indrev.config.IRConfig
import me.steven.indrev.datagen.DataGeneratorManager
import me.steven.indrev.events.common.IRLootTableCallback
import me.steven.indrev.gui.screenhandlers.COAL_GENERATOR_HANDLER
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.networks.NetworkEvents
import me.steven.indrev.packets.PacketRegistry
import me.steven.indrev.packets.client.SyncConfigPacket
import me.steven.indrev.recipes.SelfRemainderRecipe
import me.steven.indrev.recipes.machines.*
import me.steven.indrev.registry.*
import me.steven.indrev.utils.hide
import me.steven.indrev.utils.identifier
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents
import net.fabricmc.fabric.api.loot.v3.LootTableEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes
import net.fabricmc.fabric.impl.datagen.FabricDataGenHelper
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.world.item.Item
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import net.minecraft.resources.ResourceKey
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.sounds.SoundSource
import net.minecraft.sounds.SoundEvent
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

object IndustrialRevolution : ModInitializer {
    override fun onInitialize() {

        IRDataComponents

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, identifier("mod_group"), MOD_GROUP)

        //load the screenhandlers.kt class
        COAL_GENERATOR_HANDLER

        IRConfig
        IRItemRegistry.registerAll()
        IRBlockRegistry.registerAll()
        IRFluidRegistry.registerAll()

        Registry.register(BuiltInRegistries.SOUND_EVENT, LASER_SOUND_ID, LASER_SOUND_EVENT)
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, identifier("laser_particle"), LASER_PARTICLE)

        WorldGeneration.init()
        WorldGeneration.addFeatures()

        LootTableEvents.MODIFY.register(IRLootTableCallback)

        // modular armor chestplates with an elytra module can glide without the glider component
        EntityElytraEvents.CUSTOM.register { entity, tickElytra ->
            !tickElytra && entity is LivingEntity && ReinforcedElytraItem.canFallFly(entity.getItemBySlot(EquipmentSlot.CHEST))
        }

        MachineRegistry

        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, PulverizerRecipe.IDENTIFIER, PulverizerRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, PulverizerRecipe.IDENTIFIER, PulverizerRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, CompressorRecipe.IDENTIFIER, CompressorRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, CompressorRecipe.IDENTIFIER, CompressorRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, InfuserRecipe.IDENTIFIER, InfuserRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, InfuserRecipe.IDENTIFIER, InfuserRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, FluidInfuserRecipe.IDENTIFIER, FluidInfuserRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, FluidInfuserRecipe.IDENTIFIER, FluidInfuserRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, RecyclerRecipe.IDENTIFIER, RecyclerRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, RecyclerRecipe.IDENTIFIER, RecyclerRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, SmelterRecipe.IDENTIFIER, SmelterRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, SmelterRecipe.IDENTIFIER, SmelterRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, CondenserRecipe.IDENTIFIER, CondenserRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, CondenserRecipe.IDENTIFIER, CondenserRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, DistillerRecipe.IDENTIFIER, DistillerRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, DistillerRecipe.IDENTIFIER, DistillerRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, SawmillRecipe.IDENTIFIER, SawmillRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, SawmillRecipe.IDENTIFIER, SawmillRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ModuleRecipe.IDENTIFIER, ModuleRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, ModuleRecipe.IDENTIFIER, ModuleRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, LaserRecipe.IDENTIFIER, LaserRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, LaserRecipe.IDENTIFIER, LaserRecipe.TYPE)
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ElectrolysisRecipe.IDENTIFIER, ElectrolysisRecipe.SERIALIZER)
        Registry.register(BuiltInRegistries.RECIPE_TYPE, ElectrolysisRecipe.IDENTIFIER, ElectrolysisRecipe.TYPE)

        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, SelfRemainderRecipe.IDENTIFIER, SelfRemainderRecipe.SERIALIZER)

        PacketRegistry.registerServer()

        ServerTickEvents.END_LEVEL_TICK.register(NetworkEvents)
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(NetworkEvents)
        ServerLifecycleEvents.SERVER_STOPPING.register(NetworkEvents)
        me.steven.indrev.blockentities.BeSyncResend.register()

        ServerPlayConnectionEvents.JOIN.register { handler, _, _ ->
            val player = handler.player
            SyncConfigPacket.sendConfig(player)
            if (player is IRServerPlayerEntityExtension) {
                player.indrev_sync()
            }
        }

        ServerTickEvents.START_SERVER_TICK.register { server ->
            server.playerList.players.forEach { player ->
                if (player is IRServerPlayerEntityExtension && player.indrev_shouldSync()) {
                    player.indrev_sync()
                }
            }
        }

        ServerTickEvents.END_SERVER_TICK.register { server ->
            server.playerList.players.forEach { player ->
                val currentScreenHandler = player.containerMenu as? IRGuiScreenHandler ?: return@forEach
                currentScreenHandler.syncProperties()
            }
        }

        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register { s, _, _ ->
            s.recipeManager.getRecipes().map { it.value().getType() }.filterIsInstance<IRRecipeType<*>>().forEach { it.clearCache() }
        }

        LOGGER.info("Industrial Revolution has initialized.")
    }

    val LOGGER: Logger = LogManager.getLogger("Industrial Revolution")

    const val MOD_ID = "indrev"

    val MOD_GROUP_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, identifier("mod_group"))

    val MOD_GROUP: CreativeModeTab =
        FabricCreativeModeTab.builder().icon { ItemStack { MachineRegistry.PULVERIZER_REGISTRY.block(Tier.MK4).asItem() } }.title(Component.translatable("itemGroup.indrev.indrev_group")).build()

    val COOLERS_TAG: TagKey<Item> = TagKey.create(Registries.ITEM, identifier("coolers"))
    val WRENCH_TAG: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:wrenches"))
    val SCREWDRIVER_TAG: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:screwdrivers"))
    val NIKOLITE_ORES: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:nikolite_ores"))
    val TIN_ORES: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:tin_ores"))
    val LEAD_ORES: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:lead_ores"))
    val SILVER_ORES: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:silver_ores"))
    val TUNGSTEN_ORES: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:tungsten_ores"))
    val ANCIENT_DEBRIS_ORES: TagKey<Item> = TagKey.create(Registries.ITEM, Identifier.parse("c:ancient_debris_ores"))

    val LASER_SOUND_ID = identifier("laser")
    val LASER_SOUND_EVENT = SoundEvent.createVariableRangeEvent(LASER_SOUND_ID)
    val LASER_PARTICLE = FabricParticleTypes.simple()
}