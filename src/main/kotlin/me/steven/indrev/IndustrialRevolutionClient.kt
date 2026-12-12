package me.steven.indrev

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import me.steven.indrev.blockentities.GlobalStateController
import me.steven.indrev.blockentities.crafters.*
import me.steven.indrev.blockentities.farms.BiomassComposterBlockEntity
import me.steven.indrev.blockentities.laser.CapsuleBlockEntity
import me.steven.indrev.blockentities.laser.CapsuleRenderState
import me.steven.indrev.blockentities.miningrig.DrillBlockEntity
import me.steven.indrev.blockentities.miningrig.DrillRenderState
import me.steven.indrev.blockentities.solarpowerplant.HeliostatBlockEntity
import me.steven.indrev.blockentities.solarpowerplant.HeliostatRenderState
import me.steven.indrev.blockentities.solarpowerplant.SolarPowerPlantTowerBlockEntity
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.blockentities.cables.PipeBERState
import me.steven.indrev.blockentities.MachineWorkingOverlayBER
import me.steven.indrev.blockentities.cables.PipeBlockEntityRenderer
import me.steven.indrev.blockentities.storage.TankBlockEntity
import me.steven.indrev.blockentities.storage.TankRenderState
import me.steven.indrev.components.multiblock.MultiblockRenderState
import me.steven.indrev.utils.identifier
import me.steven.indrev.blockentities.miningrig.DrillBlockEntityRenderer
import me.steven.indrev.blockentities.farms.*
import me.steven.indrev.blockentities.generators.HeatGeneratorBlockEntityRenderer
import me.steven.indrev.blockentities.generators.SteamTurbineBlockEntity
import me.steven.indrev.blockentities.laser.CapsuleBlockEntityRenderer
import me.steven.indrev.blockentities.laser.LaserBlockEntityRenderer
import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntityRenderer
import me.steven.indrev.blockentities.modularworkbench.ModularWorkbenchBlockEntityRenderer
import me.steven.indrev.blockentities.solarpowerplant.HeliostatBlockEntityRenderer
import me.steven.indrev.blockentities.storage.ChargePadBlockEntityRenderer
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntityRenderer
import me.steven.indrev.blockentities.storage.TankBlockEntityRenderer
import me.steven.indrev.components.multiblock.MultiblockBlockEntityRenderer
import me.steven.indrev.config.IRConfig
import me.steven.indrev.events.client.*
import me.steven.indrev.fluids.FluidType
import me.steven.indrev.gui.IRInventoryScreen
import me.steven.indrev.gui.screenhandlers.*
import me.steven.indrev.gui.screenhandlers.pipes.PipeFilterScreen
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.client.ClientNetworkState
import me.steven.indrev.packets.PacketRegistry
import me.steven.indrev.registry.*
import me.steven.indrev.events.client.IRWorldRenderer
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.client.KeyMapping
import net.minecraft.client.particle.FlameParticle
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import com.mojang.blaze3d.platform.InputConstants
import org.lwjgl.glfw.GLFW

@Suppress("UNCHECKED_CAST")
object IndustrialRevolutionClient : ClientModInitializer {
    override fun onInitializeClient() {
        FluidType.WATER.registerReloadListener()
        FluidType.LAVA.registerReloadListener()
        FluidType.GAS.registerReloadListener()
        arrayOf(
            IRFluidRegistry.COOLANT_STILL,
            IRFluidRegistry.SULFURIC_ACID_STILL,
            IRFluidRegistry.TOXIC_MUD_STILL,
            IRFluidRegistry.STEAM_STILL
        ).forEach { it.registerRender(FluidType.WATER) }
        arrayOf(
            IRFluidRegistry.MOLTEN_NETHERITE_STILL,
            IRFluidRegistry.MOLTEN_IRON_STILL,
            IRFluidRegistry.MOLTEN_GOLD_STILL,
            IRFluidRegistry.MOLTEN_COPPER_STILL,
            IRFluidRegistry.MOLTEN_TIN_STILL,
            IRFluidRegistry.MOLTEN_LEAD_STILL,
            IRFluidRegistry.MOLTEN_SILVER_STILL
        ).forEach { it.registerRender(FluidType.LAVA) }
        arrayOf(
            IRFluidRegistry.HYDROGEN_STILL,
            IRFluidRegistry.OXYGEN_STILL,
            IRFluidRegistry.METHANE_STILL,
        ).forEach { it.registerRender(FluidType.GAS) }
        arrayOf(
            COAL_GENERATOR_HANDLER,
            SOLAR_GENERATOR_HANDLER,
            BIOMASS_GENERATOR_HANDLER,
            HEAT_GENERATOR_HANDLER,
            GAS_BURNING_GENERATOR_HANDLER,
            BATTERY_HANDLER,
            ELECTRIC_FURNACE_HANDLER,
            PULVERIZER_HANDLER,
            COMPRESSOR_HANDLER,
            SOLID_INFUSER_HANDLER,
            RECYCLER_HANDLER,
            CHOPPER_HANDLER,
            RANCHER_HANDLER,
            MINING_RIG_HANDLER,
            MODULAR_WORKBENCH_HANDLER,
            FISHER_HANDLER,
            SCREWDRIVER_HANDLER,
            SMELTER_HANDLER,
            CONDENSER_HANDLER,
            FLUID_INFUSER_HANDLER,
            FARMER_HANDLER,
            SLAUGHTER_HANDLER,
            SAWMILL_HANDLER,
            ELECTRIC_FURNACE_FACTORY_HANDLER,
            PULVERIZER_FACTORY_HANDLER,
            COMPRESSOR_FACTORY_HANDLER,
            SOLID_INFUSER_FACTORY_HANDLER,
            CABINET_HANDLER,
            DRILL_HANDLER,
            LASER_HANDLER,
            ELECTROLYTIC_SEPARATOR_HANDLER,
            STEAM_TURBINE_HANDLER,
            SOLAR_POWER_PLANT_TOWER_HANDLER,
            DATA_CARD_WRITER_HANDLER,
            PUMP_HANDLER
        ).forEach { handler ->
            MenuScreens.register(handler) { controller, inv, _ -> IRInventoryScreen(controller, inv.player) }
        }
        MenuScreens.register(PIPE_FILTER_HANDLER) { controller, inv, _ -> PipeFilterScreen(controller, inv.player) }

        MachineRegistry.CHOPPER_REGISTRY.registerBlockEntityRenderer { _ -> ChopperBlockEntityRenderer() }
        MachineRegistry.RANCHER_REGISTRY.registerBlockEntityRenderer { _ -> AOEMachineBlockEntityRenderer() }
        MachineRegistry.FARMER_REGISTRY.registerBlockEntityRenderer { _ -> AOEMachineBlockEntityRenderer() }
        MachineRegistry.SLAUGHTER_REGISTRY.registerBlockEntityRenderer { _ -> AOEMachineBlockEntityRenderer() }
        MachineRegistry.MODULAR_WORKBENCH_REGISTRY.registerBlockEntityRenderer(::ModularWorkbenchBlockEntityRenderer)
        MachineRegistry.CHARGE_PAD_REGISTRY.registerBlockEntityRenderer(::ChargePadBlockEntityRenderer)
        MachineRegistry.CONDENSER_REGISTRY.registerBlockEntityRenderer { _ -> CondenserBlockEntityRenderer() }
        MachineRegistry.FLUID_INFUSER_REGISTRY.registerBlockEntityRenderer { _ -> FluidInfuserBlockEntityRenderer() }
        MachineRegistry.SOLID_INFUSER_FACTORY_REGISTRY.registerBlockEntityRenderer { _ -> MultiblockBlockEntityRenderer<SolidInfuserFactoryBlockEntity> { be -> be.multiblockComponent!! } }
        MachineRegistry.COMPRESSOR_FACTORY_REGISTRY.registerBlockEntityRenderer { _ -> MultiblockBlockEntityRenderer<CompressorFactoryBlockEntity> { be -> be.multiblockComponent!! } }
        MachineRegistry.PULVERIZER_FACTORY_REGISTRY.registerBlockEntityRenderer { _ -> MultiblockBlockEntityRenderer<PulverizerFactoryBlockEntity> { be -> be.multiblockComponent!! } }
        MachineRegistry.ELECTRIC_FURNACE_FACTORY_REGISTRY.registerBlockEntityRenderer { _ -> MultiblockBlockEntityRenderer<ElectricFurnaceFactoryBlockEntity> { be -> be.multiblockComponent!! } }
        MachineRegistry.MINING_RIG_REGISTRY.registerBlockEntityRenderer(::MiningRigBlockEntityRenderer)
        MachineRegistry.PUMP_REGISTRY.registerBlockEntityRenderer { _ -> PumpBlockEntityRenderer() }
        MachineRegistry.LAZULI_FLUX_CONTAINER_REGISTRY.registerBlockEntityRenderer { _ -> LazuliFluxContainerBlockEntityRenderer() }
        MachineRegistry.HEAT_GENERATOR_REGISTRY.registerBlockEntityRenderer { _ -> HeatGeneratorBlockEntityRenderer() }
        MachineRegistry.LASER_EMITTER_REGISTRY.registerBlockEntityRenderer { _ -> LaserBlockEntityRenderer() }
        MachineRegistry.STEAM_TURBINE_REGISTRY.registerBlockEntityRenderer { _ -> MultiblockBlockEntityRenderer<SteamTurbineBlockEntity> { be -> be.multiblockComponent!! } }
        // 26.2: emissive machine working overlays (electric furnace, solid infuser) are drawn via BER FULL_LIGHT
        MachineRegistry.ELECTRIC_FURNACE_REGISTRY.registerBlockEntityRenderer { _ -> MachineWorkingOverlayBER() }
        MachineRegistry.SOLID_INFUSER_REGISTRY.registerBlockEntityRenderer { _ -> MachineWorkingOverlayBER() }
        BlockEntityRendererRegistry.register<TankBlockEntity, TankRenderState>(IRBlockRegistry.TANK_BLOCK_ENTITY) { _ -> TankBlockEntityRenderer() }
        // 26.2: cable emissive center overlay is drawn via BER FULL_LIGHT (chunk mesh can't do per-quad fullbright)
        BlockEntityRendererRegistry.register<BasePipeBlockEntity, PipeBERState>(IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK1) { _ -> PipeBlockEntityRenderer() }
        BlockEntityRendererRegistry.register<BasePipeBlockEntity, PipeBERState>(IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK2) { _ -> PipeBlockEntityRenderer() }
        BlockEntityRendererRegistry.register<BasePipeBlockEntity, PipeBERState>(IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK3) { _ -> PipeBlockEntityRenderer() }
        BlockEntityRendererRegistry.register<BasePipeBlockEntity, PipeBERState>(IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK4) { _ -> PipeBlockEntityRenderer() }
        BlockEntityRendererRegistry.register<DrillBlockEntity, DrillRenderState>(IRBlockRegistry.DRILL_BLOCK_ENTITY_TYPE) { _ -> DrillBlockEntityRenderer() }
        BlockEntityRendererRegistry.register<CapsuleBlockEntity, CapsuleRenderState>(IRBlockRegistry.CAPSULE_BLOCK_ENTITY) { ctx -> CapsuleBlockEntityRenderer(ctx) }
        BlockEntityRendererRegistry.register<BiomassComposterBlockEntity, BlockEntityRenderState>(IRBlockRegistry.BIOMASS_COMPOSTER_BLOCK_ENTITY) { _ -> BiomassComposterBlockEntityRenderer() }
        BlockEntityRendererRegistry.register<SolarPowerPlantTowerBlockEntity, MultiblockRenderState>(IRBlockRegistry.SOLAR_POWER_PLANT_TOWER_BLOCK_ENTITY) { _ -> MultiblockBlockEntityRenderer<SolarPowerPlantTowerBlockEntity> { be -> be.multiblockComponent } }
        BlockEntityRendererRegistry.register<HeliostatBlockEntity, HeliostatRenderState>(IRBlockRegistry.HELIOSTAT_BLOCK_ENTITY) { _ -> HeliostatBlockEntityRenderer() }

        ModelLoadingPlugin.register(IRModelManagers)

        PacketRegistry.registerClient()

        GlobalStateController.initClient()

        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(IRWorldRenderer)
        LevelRenderEvents.AFTER_SOLID_FEATURES.register(MatterProjectorPreviewRenderer)

        ClientTickEvents.END_CLIENT_TICK.register(IRClientTickEvents)

       /* ClientSpriteRegistryCallback.event(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).register(
            ClientSpriteRegistryCallback { _, registry ->
                registry.register(identifier("block/lazuli_flux_container_lf_level"))
                registry.register(identifier("gui/hud_damaged"))
                registry.register(identifier("gui/hud_regenerating"))
                registry.register(identifier("gui/hud_warning"))
                registry.register(identifier("gui/hud_default"))
                registry.register(identifier("particle/laser_particle_1"))
                registry.register(identifier("particle/laser_particle_2"))
                registry.register(identifier("particle/laser_particle_3"))
            })*/

        ParticleProviderRegistry.getInstance().register(IndustrialRevolution.LASER_PARTICLE) { spriteProvider ->
            FlameParticle.Provider(spriteProvider)
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            IRConfig.readConfigs()
        }

        LivingEntityRenderLayerRegistrationCallback.EVENT.register(IRLivingEntityFeatureRendererCallback)
        ClientTooltipComponentCallback.EVENT.register(IRTooltipComponentsCallback)
        ItemTooltipCallback.EVENT.register(MiningRigInfoTooltipCallback)

        AprilFools.init()
    }

    private val INDREV_KEY_CATEGORY = KeyMapping.Category.register(identifier("category.indrev"))

    val MODULAR_CONTROLLER_KEYBINDING: KeyMapping = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.indrev.modular",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            INDREV_KEY_CATEGORY
        )
    )

    val GAMER_AXE_TOGGLE_KEYBINDING: KeyMapping = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.indrev.gamer_axe_toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            INDREV_KEY_CATEGORY
        )
    )

    val JETPACK_TOGGLE_KEYBINDING: KeyMapping = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.indrev.jetpack_toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            INDREV_KEY_CATEGORY
        )
    )

    val CLIENT_NETWORK_STATE = Object2ObjectOpenHashMap<Network.Type<*>, ClientNetworkState<*>>()
}
