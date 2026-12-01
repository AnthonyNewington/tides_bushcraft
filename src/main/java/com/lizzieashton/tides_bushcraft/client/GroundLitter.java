package com.lizzieashton.tides_bushcraft.client;

import com.lizzieashton.tides_bushcraft.TidesBushcraft;
import com.lizzieashton.tides_bushcraft.gather.LitterGathering;
import com.pockyl.rustling_leaves.client.LeafManager;
import com.pockyl.rustling_leaves.sim.Armful;
import com.pockyl.rustling_leaves.sim.LitterField;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Collects real loose leaves, with slow hand-raking alongside Rustling Leaves' faster hoe. */
@EventBusSubscriber(modid = TidesBushcraft.MODID, value = Dist.CLIENT)
public final class GroundLitter {
    static { LitterGathering.clientHandler = GroundLitter::receive; }
    private static long lastSent = Long.MIN_VALUE;
    private static Object lastLevel;
    private static long lastTicket;
    private static BlockPos rakePos;
    private static long rakeStarted, lastRakeUse;

    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND
                || !ModList.get().isLoaded("rustling_leaves")) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.player.isShiftKeyDown()
                || !mc.player.getMainHandItem().isEmpty()
                || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || hit.getDirection() != Direction.UP) return;
        if (lastLevel != mc.level) {
            lastLevel = mc.level; lastSent = Long.MIN_VALUE; lastTicket = 0; rakePos = null;
        }
        if (loose(hit.getBlockPos(), 1F) == 0) { rakePos = null; return; }
        event.setCanceled(true);
        event.setSwingHand(true);
        if (mc.getConnection() == null || !mc.getConnection().hasChannel(LitterGathering.Payload.TYPE)) {
            mc.player.displayClientMessage(Component.literal("Ground gathering needs Tides of Bushcraft on the server"), true);
            return;
        }
        long now = mc.level.getGameTime();
        // Require sustained work at one spot; clicking faster never speeds up a stroke.
        if (!hit.getBlockPos().equals(rakePos) || now < lastRakeUse || now - lastRakeUse > 10) {
            rakePos = hit.getBlockPos().immutable();
            rakeStarted = now;
        }
        lastRakeUse = now;
        if (now - rakeStarted >= 40) {
            var sim = LeafManager.simulation();
            if (sim != null) sim.rake(rakePos.getX() + .5, rakePos.getY() + 1, rakePos.getZ() + .5, 1F);
            rakeStarted = now;
        }
        if (loose(hit.getBlockPos()) < 24) {
            mc.player.displayClientMessage(Component.literal("Raking leaves by hand..."), true);
            return;
        }
        if (lastSent != Long.MIN_VALUE && now >= lastSent && now - lastSent < 8) return;
        lastSent = now;
        PacketDistributor.sendToServer(new LitterGathering.Payload(hit.getBlockPos(), 0, 0));
    }

    private static int loose(BlockPos pos) {
        return loose(pos, .75F);
    }

    private static int loose(BlockPos pos, float radius) {
        var sim = LeafManager.simulation();
        if (sim == null) return 0;
        int count = 0;
        double x = pos.getX() + .5, y = pos.getY() + 1, z = pos.getZ() + .5;
        for (int cx = LitterField.cell(x - radius); cx <= LitterField.cell(x + radius); cx++)
            for (int cz = LitterField.cell(z - radius); cz <= LitterField.cell(z + radius); cz++) {
                var chunk = sim.field().chunkAtCell(cx, cz);
                if (chunk == null) continue;
                int i = LitterField.index(cx, cz);
                if (chunk.base[i] >= y - 1.5 && chunk.base[i] <= y + 1) count += chunk.loose(i);
            }
        return count;
    }

    private static int take(BlockPos pos) {
        var sim = LeafManager.simulation();
        var mc = Minecraft.getInstance();
        if (sim == null || mc.player == null) return 0;
        Armful leaves = new Armful();
        double x = pos.getX() + .5, y = pos.getY() + 1, z = pos.getZ() + .5;
        var hand = mc.player.getEyePosition();
        while (leaves.count() < 24) {
            int taken = sim.scoop(x, y, z, .75F, 24 - leaves.count(), hand.x, hand.y - .4, hand.z, leaves);
            if (taken == 0) break;
        }
        return leaves.count();
    }

    private static void receive(LitterGathering.Payload payload) {
        if (!ModList.get().isLoaded("rustling_leaves")) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (payload.action() == 3) { take(payload.pos()); return; }
        if (payload.action() != 1 || payload.ticket() == lastTicket || loose(payload.pos()) < 24) return;
        lastTicket = payload.ticket();
        if (take(payload.pos()) == 24)
            PacketDistributor.sendToServer(new LitterGathering.Payload(payload.pos(), 2, payload.ticket()));
    }
}
