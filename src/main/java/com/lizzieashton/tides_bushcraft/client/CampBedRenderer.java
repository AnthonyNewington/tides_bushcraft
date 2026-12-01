package com.lizzieashton.tides_bushcraft.client;

import com.lizzieashton.tides_bushcraft.bed.CampBedBlock;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity.Kind;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity.Shelter;
import com.lizzieashton.tides_bushcraft.client.BushcraftModels.Looks2;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;

/** Draws a camp bed, its hide and its shelter from the head half, as far as each has been built. */
public class CampBedRenderer implements BlockEntityRenderer<CampBedBlockEntity> {
    public CampBedRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CampBedBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof CampBedBlock) || state.getValue(CampBedBlock.PART) != BedPart.HEAD || be.getLevel() == null) return;
        Direction toFoot = state.getValue(CampBedBlock.FACING).getOpposite();
        ps.pushPose();
        ps.translate(.5, 0, .5);
        ps.mulPose(Axis.YP.rotationDegrees(-toFoot.toYRot()));
        ps.translate(-.5, 0, -.5);
        ps.scale(1 / 16F, 1 / 16F, 1 / 16F);

        Looks2 looks = Looks2.of(be, be.getLevel(), be.getBlockPos());
        Painter p = new Painter(ps, buffers.getBuffer(RenderType.cutout()), light, be.getBlockPos().asLong());
        fractions(p, be);
        for (boolean counting : new boolean[]{true, false}) {
            p.begin(counting);
            BushcraftModels.bed(p, be, looks);
            if (be.shelter != Shelter.NONE) BushcraftModels.shelter(p, looks, be);
        }
        if (be.hideItem != null && (be.isComplete() || be.boughMattress || be.top > 0)) {
            BushcraftModels.hide(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(Pelts.texture(be.hideItem))), light, BushcraftModels.hideTop(be));
        }
        ps.popPose();
    }

    /** How much of each part group is built. */
    private static void fractions(Painter p, CampBedBlockEntity be) {
        float[] f = p.frac;
        java.util.Arrays.fill(f, 1);
        switch (be.kind) {
            case SITE -> f[BushcraftModels.G_PEGS] = be.sticks / (float) CampBedBlockEntity.PEGS;
            case BOUGH -> f[BushcraftModels.G_BOUGH] = be.leaves / (float) CampBedBlockEntity.BOUGH_LEAVES;
            case BUSHCRAFT, RAISED -> {
                boolean raised = be.kind == Kind.RAISED;
                f[BushcraftModels.G_FRAME] = be.sticks / (float) (raised ? CampBedBlockEntity.RAISED_STICKS : CampBedBlockEntity.BUSH_STICKS);
                f[BushcraftModels.G_STRING] = be.string / (float) CampBedBlockEntity.RAISED_STRING;
                f[BushcraftModels.G_CLUTTER] = be.clutter / (float) CampBedBlockEntity.CLUTTER;
                f[BushcraftModels.G_TOP] = Math.max(be.top, be.savedTop) / (float) CampBedBlockEntity.TOP;
            }
        }
        if (be.shelter != Shelter.NONE) {
            f[BushcraftModels.G_SH_FRAME] = Math.min(1, be.shSticks / (float) CampBedBlockEntity.LEAN_STICKS);
            f[BushcraftModels.G_SH_COVER] = Math.min(1, be.shCover / (float) CampBedBlockEntity.LEAN_COVER);
            f[8] = Math.clamp((be.shSticks - CampBedBlockEntity.LEAN_STICKS) / 6F, 0F, 1F);
            f[9] = Math.clamp((be.shCover - CampBedBlockEntity.LEAN_COVER) / 8F, 0F, 1F);
            f[BushcraftModels.G_SH_COVER] *= be.condition().cover();
            f[9] *= be.condition().cover();
            f[BushcraftModels.G_SH_FRAME] *= .4F + .6F * be.condition().strength();
            f[8] *= .4F + .6F * be.condition().strength();
            f[10] = Math.min(1F, be.shString / (float) be.shelterStringNeeded());
        }
    }

    @Override
    public boolean shouldRenderOffScreen(CampBedBlockEntity be) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(CampBedBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(4);
    }
}
