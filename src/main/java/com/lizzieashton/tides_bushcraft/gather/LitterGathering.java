package com.lizzieashton.tides_bushcraft.gather;

import com.lizzieashton.tides_bushcraft.TidesBushcraft;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Six seconds of continuous work, followed by a single-use harvest acknowledgement. */
@EventBusSubscriber(modid = TidesBushcraft.MODID)
public final class LitterGathering {
    public static Consumer<Payload> clientHandler = payload -> {};
    private static final Map<ServerPlayer, Work> WORK = new WeakHashMap<>();
    private static long nextTicket;
    private static final class Work {
        final BlockPos pos;
        final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        final GatherTimer timer = new GatherTimer();
        long ticket, expires;
        Work(ServerPlayer player, BlockPos pos) { this.pos = pos.immutable(); this.dimension = player.level().dimension(); }
    }
    // 0 work, 1 consume request, 2 consumed confirmation, 3 remote visual removal.
    public record Payload(BlockPos pos, int action, long ticket) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(TidesBushcraft.id("gather_litter"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Payload::pos, ByteBufCodecs.VAR_INT, Payload::action,
                ByteBufCodecs.VAR_LONG, Payload::ticket, Payload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(Payload.TYPE, Payload.CODEC, (payload, context) -> {
            if (context.flow() == PacketFlow.CLIENTBOUND) clientHandler.accept(payload);
            else if (context.player() instanceof ServerPlayer player) receive(player, payload);
        });
    }
    public static boolean readyForBlock(ServerPlayer player, BlockPos pos) {
        Work work = WORK.get(player);
        if (work == null || !work.pos.equals(pos) || work.dimension != player.level().dimension()) {
            work = new Work(player, pos);
            WORK.put(player, work);
        }
        long now = player.level().getGameTime();
        if (work.timer.advance(now)) { WORK.remove(player); return true; }
        player.displayClientMessage(Component.literal("Gathering leaves: " + work.timer.percent(now) + "%"), true);
        return false;
    }

    private static boolean valid(ServerPlayer player, BlockPos pos) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || !player.mayBuild()
                || !player.serverLevel().hasChunkAt(pos) || !player.serverLevel().mayInteract(player, pos)) return false;
        var eye = player.getEyePosition();
        var hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(player.blockInteractionRange())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)
                && hit.getDirection() == Direction.UP && player.level().getFluidState(pos.above()).isEmpty();
    }
    private static void receive(ServerPlayer player, Payload payload) {
        long now = player.serverLevel().getGameTime();
        Work work = WORK.get(player);
        if (payload.action == 2) {
            if (work == null || work.ticket == 0 || work.ticket != payload.ticket
                    || !work.pos.equals(payload.pos) || work.dimension != player.level().dimension() || now > work.expires) return;
            WORK.remove(player); // consume the ticket before giving anything; duplicate acknowledgements do nothing
            ItemStack result = new ItemStack(TidesBushcraft.LEAF_LITTER.get());
            if (!player.getInventory().add(result)) player.drop(result, false);
            player.displayClientMessage(Component.literal("Collected leaf litter"), true);
            for (ServerPlayer other : player.serverLevel().players())
                if (other != player && other.distanceToSqr(player) < 96 * 96)
                    PacketDistributor.sendToPlayer(other, new Payload(payload.pos, 3, 0));
            return;
        }
        if (payload.action != 0 || !valid(player, payload.pos)) { WORK.remove(player); return; }
        if (work == null || !work.pos.equals(payload.pos) || work.dimension != player.level().dimension() || (work.ticket != 0 && now > work.expires)) {
            work = new Work(player, payload.pos);
            WORK.put(player, work);
        }
        if (work.ticket != 0) return;
        if (work.timer.advance(now)) {
            work.ticket = ++nextTicket;
            work.expires = now + 60;
            PacketDistributor.sendToPlayer(player, new Payload(work.pos, 1, work.ticket));
        } else player.displayClientMessage(Component.literal("Gathering leaves: " + work.timer.percent(now) + "%"), true);
    }
}
