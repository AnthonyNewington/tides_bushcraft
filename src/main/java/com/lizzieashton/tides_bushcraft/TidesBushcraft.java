package com.lizzieashton.tides_bushcraft;

import com.lizzieashton.tides_bushcraft.bed.CampBedBlock;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Tides of Bushcraft: camp beds and stick-and-leaf shelters, built by hand in the world.
 * Collected leaf litter supplies bedding and compost. Each bed records its construction materials.
 */
@Mod(TidesBushcraft.MODID)
public class TidesBushcraft {
    public static final String MODID = "tides_bushcraft";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> LEAF_LITTER =
            ITEMS.registerSimpleItem("leaf_litter");

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    public static final DeferredBlock<CampBedBlock> CAMP_BED = BLOCKS.register("camp_bed", () -> new CampBedBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.3F)
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)
                    .isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CampBedBlockEntity>> CAMP_BED_BE =
            BLOCK_ENTITIES.register("camp_bed", () -> BlockEntityType.Builder.of(CampBedBlockEntity::new, CAMP_BED.get()).build(null));

    public TidesBushcraft(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.register(BushcraftEvents.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
