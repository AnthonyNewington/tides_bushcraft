package com.lizzieashton.tides_bushcraft;

import com.lizzieashton.tides_bushcraft.bed.CampBedBlock;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity;
import com.lizzieashton.tides_bushcraft.compat.LsoCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class BushcraftEvents {
    private static final String WARM_TAG = TidesBushcraft.MODID + ":bed_warmth";
    private static Boolean lso;

    private BushcraftEvents() {
    }

    private static boolean lso() {
        if (lso == null) lso = ModList.get().isLoaded("legendarysurvivaloverhaul");
        return lso;
    }

    /** Sneak and right-click the top of the ground with a stick to peg out a camp bed, facing away from you. */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isShiftKeyDown() || !ModTags.isStick(stack) || event.getFace() != Direction.UP) return;
        Level level = event.getLevel();
        BlockPos ground = event.getPos();
        if (level.getBlockState(ground).getBlock() instanceof CampBedBlock) return;
        Direction facing = player.getDirection();
        BlockPos foot = ground.above();
        BlockPos head = foot.relative(facing);
        if (!canPlace(level, foot) || !canPlace(level, head)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        BlockState base = TidesBushcraft.CAMP_BED.get().defaultBlockState().setValue(CampBedBlock.FACING, facing);
        level.setBlock(foot, base.setValue(CampBedBlock.PART, BedPart.FOOT), 3);
        level.setBlock(head, base.setValue(CampBedBlock.PART, BedPart.HEAD), 3);
        if (level.getBlockEntity(head) instanceof CampBedBlockEntity be) {
            be.sticks = 1;
            be.setChanged();
            level.sendBlockUpdated(head, level.getBlockState(head), level.getBlockState(head), 3);
            player.displayClientMessage(be.progress(), true);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        level.playSound(null, head, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    private static boolean canPlace(Level level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** A camp is temporary: sleeping in a camp bed never moves your spawn point. */
    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        BlockPos pos = event.getNewSpawn();
        if (pos == null || event.isForced() || event.getEntity().getServer() == null) return;
        ServerLevel level = event.getEntity().getServer().getLevel(event.getSpawnLevel());
        if (level != null && level.getBlockState(pos).getBlock() instanceof CampBedBlock) event.setCanceled(true);
    }

    /** While lying in a camp bed, its warmth is added to body temperature. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 10 != 0) return;
        CompoundTag data = player.getPersistentData();
        CampBedBlockEntity bed = bedOf(player);
        if (bed != null) {
            float w = bed.warmth();
            if (lso()) LsoCompat.setBedWarmth(player, w);
            data.putFloat(WARM_TAG, w);
        } else if (data.contains(WARM_TAG)) {
            if (lso()) LsoCompat.setBedWarmth(player, 0);
            data.remove(WARM_TAG);
        }
    }

    /** After the night: you wake as warm, or as cold, as the night in that bed was. */
    @SubscribeEvent
    public static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof Level level)) return;
        for (Player player : level.players()) {
            CampBedBlockEntity bed = bedOf(player);
            if (bed == null || !player.isSleepingLongEnough()) continue;
            if (lso()) LsoCompat.wake(player, level, bed.getBlockPos(), bed.warmth());
            player.displayClientMessage(Component.translatable("tides_bushcraft.woke", bed.warmthMessage()), true);
        }
    }

    private static CampBedBlockEntity bedOf(Player player) {
        if (!player.isSleeping()) return null;
        return player.getSleepingPos()
                .map(pos -> {
                    BlockState s = player.level().getBlockState(pos);
                    return s.getBlock() instanceof CampBedBlock ? CampBedBlock.head(player.level(), pos, s) : null;
                })
                .orElse(null);
    }
}
