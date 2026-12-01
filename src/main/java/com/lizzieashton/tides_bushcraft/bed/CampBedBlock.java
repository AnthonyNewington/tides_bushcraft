package com.lizzieashton.tides_bushcraft.bed;

import com.lizzieashton.tides_bushcraft.TidesBushcraft;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A two-block camp bed. It's a {@link BedBlock}, so sleeping, waking and the two halves work as
 * vanilla's do, but it never explodes, never bounces, is drawn by its block entity's renderer, and
 * (see {@code BushcraftEvents}) never sets a spawn point.
 */
public class CampBedBlock extends BedBlock {
    public static final MapCodec<CampBedBlock> CODEC = simpleCodec(CampBedBlock::new);

    public CampBedBlock(Properties properties) {
        super(DyeColor.BROWN, properties);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<BedBlock> codec() {
        return (MapCodec<BedBlock>) (MapCodec<?>) CODEC;
    }

    public static BlockPos headPos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == BedPart.HEAD ? pos : pos.relative(state.getValue(FACING));
    }

    public static CampBedBlockEntity head(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(headPos(state, pos)) instanceof CampBedBlockEntity be ? be : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CampBedBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != TidesBushcraft.CAMP_BED_BE.get()) return null;
        return (l, p, s, be) -> CampBedBlockEntity.serverTick(l, p, s, (CampBedBlockEntity) be);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (state.getValue(PART) == BedPart.HEAD && random.nextInt(12) == 0
                && level.getBlockEntity(pos) instanceof CampBedBlockEntity bed)
            com.lizzieashton.tides_bushcraft.client.ShelterLeaves.fall(bed, random);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        CampBedBlockEntity be = head(level, pos, state);
        int h = be == null ? 2 : Math.max(1, be.heightPx());
        return Block.box(0, 0, 0, 16, h, 16);
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(1.0, 0.0, 1.0));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        // building is sneak + right-click (see BushcraftEvents); a plain right-click, with or without an item, sleeps
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos headPos = headPos(state, pos);
        CampBedBlockEntity be = head(level, pos, state);
        if (be == null) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (be.hasHide()) be.removeHide(player);
            else player.displayClientMessage(be.progress(), true);
            return InteractionResult.CONSUME;
        }
        if (!be.isComplete()) {
            player.displayClientMessage(be.progress(), true);
            return InteractionResult.CONSUME;
        }
        if (be.beddingNeeded > 0) {
            player.displayClientMessage(Component.literal("Add leaves: " + be.beddingNeeded + " needed"), true);
            return InteractionResult.CONSUME;
        }
        if (level.getBlockState(headPos).getValue(OCCUPIED)) {
            player.displayClientMessage(Component.translatable("block.minecraft.bed.occupied"), true);
            return InteractionResult.CONSUME;
        }
        player.startSleepInBed(headPos)
                .ifLeft(problem -> {
                    if (problem.getMessage() != null) player.displayClientMessage(problem.getMessage(), true);
                })
                .ifRight(ok -> player.displayClientMessage(be.warmthMessage(), true));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(PART) == BedPart.HEAD
                && level.getBlockEntity(pos) instanceof CampBedBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
