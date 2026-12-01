package com.lizzieashton.tides_bushcraft.client;

import com.lizzieashton.tides_bushcraft.bed.CampBedBlock;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** Small cosmetic leaf flakes; they never spawn collectible items or change wear rates. */
public final class ShelterLeaves {
    public static void fall(CampBedBlockEntity bed, RandomSource random) {
        if (!(bed.getLevel() instanceof ClientLevel level) || bed.shelterCover() <= .02F) return;
        Direction facing = bed.getBlockState().getValue(CampBedBlock.FACING);
        Direction side = facing.getClockWise(), foot = facing.getOpposite();
        int sign = bed.shelter == CampBedBlockEntity.Shelter.DEBRIS_HUT && random.nextBoolean() ? -bed.shSide : bed.shSide;
        float across = (5 + random.nextFloat() * 23) * sign;
        float along = -15 + random.nextFloat() * 45;
        double x = bed.getBlockPos().getX() + .5 + (across * side.getStepX() + along * foot.getStepX()) / 16;
        double z = bed.getBlockPos().getZ() + .5 + (across * side.getStepZ() + along * foot.getStepZ()) / 16;
        double y = bed.getBlockPos().getY() + (40 - Math.abs(across) * 1.2) / 16;
        Looks.Look look = Looks.foliage(bed.shLeaf != null ? bed.shLeaf : bed.leafBlock, level, bed.getBlockPos());
        Minecraft.getInstance().particleEngine.add(new Leaf(level, x, y, z, look, bed.condition().leafWear, bed.condition().damp));
    }

    private static final class Leaf extends TextureSheetParticle {
        Leaf(ClientLevel level, double x, double y, double z, Looks.Look look, float wear, float damp) {
            super(level, x, y, z);
            setSprite(look.tex().side());
            int tint = BushcraftModels.Looks2.weather(look.tint(), wear, damp);
            setColor(((tint >> 16) & 255) / 255F, ((tint >> 8) & 255) / 255F, (tint & 255) / 255F);
            quadSize = .07F + random.nextFloat() * .04F;
            lifetime = 100 + random.nextInt(60);
            gravity = .015F;
            friction = .96F;
            xd = (random.nextFloat() - .5) * .018;
            yd = -.008;
            zd = (random.nextFloat() - .5) * .018;
            roll = random.nextFloat() * 6.28F;
        }
        @Override public void tick() {
            super.tick();
            oRoll = roll;
            roll += .025F;
            if (!onGround) xd += Math.sin(age * .15) * .001;
            if (onGround) remove();
        }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.TERRAIN_SHEET; }
    }
}
