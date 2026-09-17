package me.steven.indrev.registry

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blocks.models.MachineBlockStateModel
import me.steven.indrev.blocks.models.pipes.BasePipeBlockStateModel
import me.steven.indrev.blocks.models.pipes.CableBlockStateModel
import me.steven.indrev.blocks.models.pipes.FluidPipeBlockStateModel
import me.steven.indrev.blocks.models.pipes.ItemPipeBlockStateModel
import me.steven.indrev.items.models.TankItemModelUnbaked
import me.steven.indrev.utils.hide
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ResolvableModel
import net.minecraft.client.resources.model.sprite.Material
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.data.AtlasIds
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState

/** Standalone block models rendered by block entity renderers (not tied to a block state) */
object IRExtraModels {
    val STONE_DRILL_HEAD: ExtraModelKey<BlockStateModel> = ExtraModelKey.create()
    val IRON_DRILL_HEAD: ExtraModelKey<BlockStateModel> = ExtraModelKey.create()
    val DIAMOND_DRILL_HEAD: ExtraModelKey<BlockStateModel> = ExtraModelKey.create()
    val NETHERITE_DRILL_HEAD: ExtraModelKey<BlockStateModel> = ExtraModelKey.create()
    val PUMP_PIPE: ExtraModelKey<BlockStateModel> = ExtraModelKey.create()

    fun register(ctx: ModelLoadingPlugin.Context) {
        ctx.addModel(STONE_DRILL_HEAD, SimpleUnbakedExtraModel.blockStateModel(identifier("block/stone_drill_head")))
        ctx.addModel(IRON_DRILL_HEAD, SimpleUnbakedExtraModel.blockStateModel(identifier("block/iron_drill_head")))
        ctx.addModel(DIAMOND_DRILL_HEAD, SimpleUnbakedExtraModel.blockStateModel(identifier("block/diamond_drill_head")))
        ctx.addModel(NETHERITE_DRILL_HEAD, SimpleUnbakedExtraModel.blockStateModel(identifier("block/netherite_drill_head")))
        ctx.addModel(PUMP_PIPE, SimpleUnbakedExtraModel.blockStateModel(identifier("block/pump_pipe")))
    }
}

// 26.2 replacement for the old EmptyModel: hidden blocks render nothing (1.20.1 parity)
private object EmptyBlockStateModel : BlockStateModel, BlockStateModel.Unbaked {
    override fun collectParts(random: RandomSource, parts: MutableList<BlockStateModelPart>) {}

    override fun particleMaterial(): Material.Baked =
        Material.Baked(Minecraft.getInstance().atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite(), false)

    override fun materialFlags(): Int = 0

    override fun bake(baker: ModelBaker): BlockStateModel = this

    override fun resolveDependencies(resolver: ResolvableModel.Resolver) {}
}

private val EMPTY_BLOCK_ROOT = BlockStateModel.SimpleCachedUnbakedRoot(EmptyBlockStateModel)

object IRModelManagers : ModelLoadingPlugin {

    override fun initialize(ctx: ModelLoadingPlugin.Context) {
        IRExtraModels.register(ctx)
        // Machine blocks with dynamic models.
        // MAP holds one entry per tier, all pointing at the same registry instance, so iterate
        // distinct registries — registering a resolver twice for a block throws in 26.x.
        val handledBlocks = mutableSetOf<Block>()
        MachineRegistry.MAP.values.distinct().forEach { registry ->
            registry.forEachBlock { tier, block ->
                handledBlocks.add(block)
                val provider = registry.modelProvider[tier] ?: return@forEachBlock
                val blockId = "${registry.key}_${tier.id}"
                if (hide(identifier(blockId))) {
                    ctx.registerBlockStateResolver(block) { resCtx ->
                        block.stateDefinition.possibleStates.forEach { state -> resCtx.setModel(state, EMPTY_BLOCK_ROOT) }
                    }
                    return@forEachBlock
                }
                // 1.20.1 parity: creative machines render with the MK4 model
                val modelId = if (tier == Tier.CREATIVE) "${registry.key}_mk4" else blockId
                val model = provider(modelId) ?: return@forEachBlock
                ctx.registerBlockStateResolver(block) { resCtx ->
                    val bakingKey = ModelBaker.SharedOperationKey<MachineBlockStateModel> { baker ->
                        model.bakeSprites(baker)
                        model
                    }
                    val root = object : BlockStateModel.UnbakedRoot {
                        override fun bake(state: BlockState, baker: ModelBaker): BlockStateModel = baker.compute(bakingKey)

                        override fun visualEqualityGroup(state: BlockState): Any = block

                        override fun resolveDependencies(resolver: ResolvableModel.Resolver) {
                            // sprites are resolved through the material baker at bake time
                        }
                    }
                    block.stateDefinition.possibleStates.forEach { state ->
                        resCtx.setModel(state, root)
                    }
                }
            }
        }

        // Cables
        registerPipeBlock(ctx, IRBlockRegistry.CABLE_MK1) { CableBlockStateModel(Tier.MK1) }
        registerPipeBlock(ctx, IRBlockRegistry.CABLE_MK2) { CableBlockStateModel(Tier.MK2) }
        registerPipeBlock(ctx, IRBlockRegistry.CABLE_MK3) { CableBlockStateModel(Tier.MK3) }
        registerPipeBlock(ctx, IRBlockRegistry.CABLE_MK4) { CableBlockStateModel(Tier.MK4) }

        // Item pipes
        registerPipeBlock(ctx, IRBlockRegistry.ITEM_PIPE_MK1) { ItemPipeBlockStateModel(Tier.MK1) }
        registerPipeBlock(ctx, IRBlockRegistry.ITEM_PIPE_MK2) { ItemPipeBlockStateModel(Tier.MK2) }
        registerPipeBlock(ctx, IRBlockRegistry.ITEM_PIPE_MK3) { ItemPipeBlockStateModel(Tier.MK3) }
        registerPipeBlock(ctx, IRBlockRegistry.ITEM_PIPE_MK4) { ItemPipeBlockStateModel(Tier.MK4) }

        // Fluid pipes
        registerPipeBlock(ctx, IRBlockRegistry.FLUID_PIPE_MK1) { FluidPipeBlockStateModel(Tier.MK1) }
        registerPipeBlock(ctx, IRBlockRegistry.FLUID_PIPE_MK2) { FluidPipeBlockStateModel(Tier.MK2) }
        registerPipeBlock(ctx, IRBlockRegistry.FLUID_PIPE_MK3) { FluidPipeBlockStateModel(Tier.MK3) }
        registerPipeBlock(ctx, IRBlockRegistry.FLUID_PIPE_MK4) { FluidPipeBlockStateModel(Tier.MK4) }

        // 1.20.1 parity: hidden indrev blocks render as empty models (they are unfinished and
        // absent from the creative tab, but must not log missing-model warnings)
        for (block in BuiltInRegistries.BLOCK) {
            if (block in handledBlocks) continue
            val key = BuiltInRegistries.BLOCK.getResourceKey(block).orElse(null) ?: continue
            if (key.identifier().namespace != "indrev" || !hide(key.identifier())) continue
            ctx.registerBlockStateResolver(block) { resCtx ->
                block.stateDefinition.possibleStates.forEach { state -> resCtx.setModel(state, EMPTY_BLOCK_ROOT) }
            }
        }

        // Tank item model (fluid level overlay)
        val tankItemId = BuiltInRegistries.ITEM.getKey(IRItemRegistry.TANK_BLOCK_ITEM)
        ctx.modifyItemModelBeforeBake().register { model, bakeCtx ->
            if (!hide(bakeCtx.itemId()) && bakeCtx.itemId() == tankItemId)
                TankItemModelUnbaked(model)
            else model
        }
    }

    private fun registerPipeBlock(ctx: ModelLoadingPlugin.Context, block: Block, factory: () -> BasePipeBlockStateModel) {
        ctx.registerBlockStateResolver(block) { resCtx ->
            val bakingKey = ModelBaker.SharedOperationKey<BasePipeBlockStateModel> { baker ->
                factory().also { it.bake(baker) }
            }
            val root = object : BlockStateModel.UnbakedRoot {
                override fun bake(state: BlockState, baker: ModelBaker): BlockStateModel = baker.compute(bakingKey)

                override fun visualEqualityGroup(state: BlockState): Any = block

                override fun resolveDependencies(resolver: ResolvableModel.Resolver) {
                    // sprites are resolved through the material baker at bake time
                }
            }
            block.stateDefinition.possibleStates.forEach { state ->
                resCtx.setModel(state, root)
            }
        }
    }
}
