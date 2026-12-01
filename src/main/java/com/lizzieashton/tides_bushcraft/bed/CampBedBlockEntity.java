package com.lizzieashton.tides_bushcraft.bed;

import com.lizzieashton.tides_bushcraft.ModTags;
import com.lizzieashton.tides_bushcraft.ModTags.TopKind;
import com.lizzieashton.tides_bushcraft.TidesBushcraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/**
 * One camp bed: what it's built from, how far the build has got, and how worn and wet it is.
 * Only the head half's block entity holds data; the foot's is empty.
 */
public class CampBedBlockEntity extends BlockEntity {
    public enum Kind { SITE, BOUGH, BUSHCRAFT, RAISED }

    public enum Shelter { NONE, LEAN_TO, DEBRIS_HUT }

    public static final int PEGS = 4, BOUGH_LEAVES = 8, BUSH_STICKS = 16, RAISED_STRING = 4, RAISED_STICKS = 24, CLUTTER = 4, TOP = 6;
    public static final int LEAN_STICKS = 24, LEAN_COVER = 16, HUT_STICKS = 30, HUT_COVER = 24;
    private static final int DAY = 24000;

    public Kind kind = Kind.SITE;
    public int sticks, leaves, clutter, top, string;
    /** A bough bed's retained leaves, credited as the top when the frame and fill are complete. */
    public int savedTop;
    /** Preserve the original mattress shape throughout later upgrades. */
    public boolean boughMattress;
    /** The first leaf block used: the bed's look, and the bark its poles take. */
    public ResourceLocation leafBlock, clutterBlock, topItem;
    public TopKind topKind;
    public ResourceLocation hideItem;
    /** 0 fresh to 1 worn out (a bough bed has decomposed). */
    public float wear;
    public int beddingNeeded;

    public void sleptNight() {
        wear = 1;
        beddingNeeded = topNeeded();
        changed(SoundEvents.GRASS_BREAK);
    }
    /** 0 dry to 1 soaked. */
    public float wet;
    public boolean nearFire;
    private long lastTime = -1;
    private int syncedWear = -1, syncedWet = -1;

    public Shelter shelter = Shelter.NONE;
    private ShelterCondition shelterCondition = new ShelterCondition();
    public ShelterCondition condition() {
        if (shelterCondition == null) shelterCondition = new ShelterCondition();
        return shelterCondition;
    }
    public float shelterCover() {
        return shelter == Shelter.NONE ? 0 : Math.min(1F, shCover / (float) shelterCoverNeeded()) * condition().cover() * Math.min(1F, shString / (float) shelterStringNeeded());
    }
    public float shelterProtection() {
        return (shelter == Shelter.DEBRIS_HUT ? .4F : .25F) * shelterCover() * condition().strength();
    }

    public int shSticks, shCover, shString;
    public int shelterStringNeeded() { return shelter == Shelter.DEBRIS_HUT ? 8 : 4; }
    /** The original roof half (+1 or -1 across the bed), retained when the second half is added. */
    public int shSide = 1;
    public ResourceLocation shLeaf, shClutter;

    public CampBedBlockEntity(BlockPos pos, BlockState state) {
        super(TidesBushcraft.CAMP_BED_BE.get(), pos, state);
    }

    // ---- state ---------------------------------------------------------------------------

    public boolean isComplete() {
        return switch (kind) {
            case SITE -> false;
            case BOUGH -> leaves >= BOUGH_LEAVES;
            case BUSHCRAFT -> sticks >= BUSH_STICKS && clutter >= CLUTTER && top >= TOP;
            case RAISED -> string >= RAISED_STRING && sticks >= RAISED_STICKS && clutter >= CLUTTER && top >= TOP;
        };
    }

    public boolean shelterComplete() {
        return shelter == Shelter.LEAN_TO ? shSticks >= LEAN_STICKS && shCover >= LEAN_COVER && shString >= 4
                : shelter == Shelter.DEBRIS_HUT && shSticks >= HUT_STICKS && shCover >= HUT_COVER && shString >= 8;
    }

    public int shelterSticksNeeded() {
        return shelter == Shelter.LEAN_TO ? LEAN_STICKS : HUT_STICKS;
    }

    public int shelterCoverNeeded() {
        return shelter == Shelter.LEAN_TO ? LEAN_COVER : HUT_COVER;
    }

    public boolean hasHide() {
        return hideItem != null;
    }

    /** Height of the bed's surface in pixels, for its collision shape. */
    public int heightPx() {
        return switch (kind) {
            case SITE -> 1;
            case BOUGH -> wear >= 1 ? 2 : 4;
            case BUSHCRAFT -> sticks >= 8 ? 9 : 4;
            case RAISED -> sticks >= 12 ? 14 : 2;
        };
    }

    private int topNeeded() {
        return kind == Kind.BOUGH ? BOUGH_LEAVES : TOP;
    }

    private float lifeDays() {
        return switch (kind) {
            case BOUGH -> 1;
            case BUSHCRAFT -> 2;
            default -> 3;
        };
    }

    // ---- building ------------------------------------------------------------------------

    /**
     * Try to add the held item to the bed or its shelter. With {@code simulate} nothing changes;
     * the client uses that to decide whether to swing the arm.
     */
    public boolean use(Player player, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return false;
        if (isComplete()) return useOnFinishedBed(player, stack, simulate);
        boolean ok = switch (kind) {
            case SITE -> {
                if (sticks < PEGS) {
                    if (!ModTags.isStick(stack)) yield false;
                    if (!simulate) sticks++;
                    yield true;
                }
                if (ModTags.isFoliage(stack)) {
                    if (!simulate) { kind = Kind.BOUGH; leaves = 1; leafBlock = blockId(stack); }
                    yield true;
                }
                if (ModTags.isStick(stack)) {
                    if (!simulate) { kind = Kind.BUSHCRAFT; sticks++; }
                    yield true;
                }
                if (ModTags.isString(stack)) {
                    if (!simulate) { kind = Kind.RAISED; string = 1; }
                    yield true;
                }
                yield false;
            }
            case BOUGH -> {
                if (!ModTags.isFoliage(stack)) yield false;
                if (!simulate) leaves++;
                yield true;
            }
            case BUSHCRAFT -> addFrameFillTop(stack, BUSH_STICKS, simulate);
            case RAISED -> {
                if (string < RAISED_STRING) {
                    if (!ModTags.isString(stack)) yield false;
                    if (!simulate) string++;
                    yield true;
                }
                yield addFrameFillTop(stack, RAISED_STICKS, simulate);
            }
        };
        if (ok && !simulate) {
            consume(player, stack);
            if (isComplete()) {
                if (!boughMattress) wear = 0;
                player.displayClientMessage(Component.translatableWithFallback("tides_bushcraft.finished", "%s finished", name()), true);
            } else {
                player.displayClientMessage(progress(), true);
            }
            changed(SoundEvents.GRASS_PLACE);
        } else if (!ok && !simulate) {
            player.displayClientMessage(progress(), true);
        }
        return ok;
    }

    private boolean addFrameFillTop(ItemStack stack, int sticksNeeded, boolean simulate) {
        if (sticks < sticksNeeded) {
            if (!ModTags.isStick(stack)) return false;
            if (!simulate) sticks++;
            return true;
        }
        if (clutter < CLUTTER) {
            if (!ModTags.isFoliage(stack)) return false;
            if (!simulate) {
                if (clutterBlock == null) clutterBlock = blockId(stack);
                clutter++;
                // the bough bed's leaves go back on top
                if (clutter >= CLUTTER && savedTop > 0) {
                    top = Math.min(TOP, savedTop);
                    topKind = TopKind.LEAVES;
                    if (topItem == null) topItem = leafBlock;
                    savedTop = 0;
                }
            }
            return true;
        }
        TopKind k = ModTags.topKind(stack);
        if (k == null) return false;
        if (!simulate) {
            if (topItem == null) {
                topItem = BuiltInRegistries.ITEM.getKey(stack.getItem());
                topKind = k;
            }
            if (k == TopKind.LEAVES && leafBlock == null) leafBlock = blockId(stack);
            top++;
        }
        return true;
    }

    private boolean useOnFinishedBed(Player player, ItemStack stack, boolean simulate) {
        // a hide thrown over the bed
        if (ModTags.isHide(stack) && hideItem == null) {
            if (!simulate) {
                hideItem = BuiltInRegistries.ITEM.getKey(stack.getItem());
                consume(player, stack);
                player.displayClientMessage(Component.translatable("tides_bushcraft.hide.on"), true);
                changed(SoundEvents.WOOL_PLACE);
            }
            return true;
        }
        // fresh leaves (or ferns, grass, straw) top up a worn bed
        boolean refresh = kind == Kind.BOUGH ? ModTags.isFoliage(stack) : ModTags.topKind(stack) != null;
        if (refresh && (wear > 0.02F || beddingNeeded > 0)) {
            if (!simulate) {
                wear = Math.max(0, wear - 1F / topNeeded());
                beddingNeeded = Math.max(0, beddingNeeded - 1);
                consume(player, stack);
                player.displayClientMessage(Component.translatable("tides_bushcraft.refreshed", name()), true);
                changed(SoundEvents.GRASS_PLACE);
            }
            return true;
        }
        // upgrades: a bough bed becomes a bushcraft bed (sticks), a bushcraft bed a raised one (string)
        if (kind == Kind.BOUGH && ModTags.isStick(stack)) {
            if (!simulate) {
                // Dismantle the bough mattress. Refunded sticks no longer count in the frame.
                int returnedSticks = sticks / 2;
                if (level != null && !level.isClientSide) {
                    if (leafBlock != null && leaves >= 2) {
                        Item leafItem = BuiltInRegistries.ITEM.get(leafBlock);
                        if (leafItem != Items.AIR)
                            Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .3,
                                    worldPosition.getZ() + .5, new ItemStack(leafItem, leaves / 2));
                    }
                    if (returnedSticks > 0)
                        Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .3,
                                worldPosition.getZ() + .5, new ItemStack(Items.STICK, returnedSticks));
                }
                kind = Kind.BUSHCRAFT;
                sticks = sticks - returnedSticks + 1;
                leaves = 0;
                savedTop = 0;
                boughMattress = false;
                beddingNeeded = 0;
                top = 0;
                topKind = null;
                topItem = null;
                leafBlock = null;
                wear = 0;
                consume(player, stack);
                player.displayClientMessage(progress(), true);
                changed(SoundEvents.WOOD_PLACE);
            }
            return true;
        }
        if (kind == Kind.BUSHCRAFT && ModTags.isString(stack)) {
            if (!simulate) {
                kind = Kind.RAISED;
                string = 1;
                consume(player, stack);
                player.displayClientMessage(progress(), true);
                changed(SoundEvents.WOOL_PLACE);
            }
            return true;
        }
        return false;
    }

    /** Build beside any finished bed: lean-to first, then a hut. Existing materials carry over. */
    public boolean stickBeside(Player player, ItemStack stack, Vec3 at, boolean simulate) {
        if (!isComplete()) return false;
        if (shelter != Shelter.NONE) {
            boolean repairLeaf = ModTags.isFoliage(stack) && shCover >= shelterCoverNeeded() && condition().leafWear > .05F;
            boolean repairStick = ModTags.isStick(stack) && shSticks >= shelterSticksNeeded() && condition().frameWear > .05F;
            if (repairLeaf || repairStick) {
                if (!simulate) {
                    if (repairLeaf) condition().leaves();
                    else condition().stick();
                    consume(player, stack);
                    player.displayClientMessage(Component.literal(repairLeaf ? "Shelter: leaves refreshed" : "Shelter: frame repaired"), true);
                    changed(repairLeaf ? SoundEvents.GRASS_PLACE : SoundEvents.WOOD_PLACE);
                }
                return true;
            }
            if (!shelterComplete()) return addToShelter(player, stack, simulate);
        }
        if (!ModTags.isStick(stack)) return false;
        double[] ac = alongAcross(at);

        if (shelter == Shelter.NONE) {
            if (!simulate) {
                shelter = Shelter.LEAN_TO;
                shSide = ac[1] >= 0 ? 1 : -1;
                shSticks = 1;
                shString = 0;
                shelterCondition = new ShelterCondition();
            }
        } else if (shelter == Shelter.LEAN_TO && shelterComplete()) {
            if (!simulate) toHut();
        } else {
            return false;
        }
        if (!simulate) {
            consume(player, stack);
            player.displayClientMessage(progress(), true);
            changed(SoundEvents.WOOD_PLACE);
        }
        return true;
    }

    /** Add the second roof half without moving the existing lean-to. */
    private void toHut() {
        shelter = Shelter.DEBRIS_HUT;
        shSticks++;
    }

    /** How far a point is along the bed (towards the head) and across it (towards its clockwise side). */
    private double[] alongAcross(Vec3 at) {
        Direction facing = getBlockState().getValue(CampBedBlock.FACING);
        Vec3 center = Vec3.atBottomCenterOf(worldPosition).subtract(facing.getStepX() * 0.5, 0, facing.getStepZ() * 0.5);
        Vec3 v = at.subtract(center);
        Direction side = facing.getClockWise();
        return new double[]{v.x * facing.getStepX() + v.z * facing.getStepZ(), v.x * side.getStepX() + v.z * side.getStepZ()};
    }

    private boolean addToShelter(Player player, ItemStack stack, boolean simulate) {
        if (shSticks < shelterSticksNeeded()) {
            if (!ModTags.isStick(stack)) {
                if (!simulate) player.displayClientMessage(progress(), true);
                return false;
            }
            if (!simulate) shSticks++;
        } else if (shString < shelterStringNeeded()) {
            if (!ModTags.isString(stack)) {
                if (!simulate) player.displayClientMessage(progress(), true);
                return false;
            }
            if (!simulate) shString++;
        } else {
            boolean leavesOk = ModTags.isLeaves(stack);
            boolean clutterOk = ModTags.isClutter(stack);
            if (!leavesOk && !clutterOk) {
                if (!simulate) player.displayClientMessage(progress(), true);
                return false;
            }
            if (!simulate) {
                if (shLeaf == null) shLeaf = blockId(stack);
                if (clutterOk && shClutter == null) shClutter = blockId(stack);
                shCover++;
            }
        }
        if (!simulate) {
            consume(player, stack);
            player.displayClientMessage(shelterComplete() ? Component.translatableWithFallback("tides_bushcraft.finished", "%s finished", shelterName()) : progress(), true);
            changed(shSticks < shelterSticksNeeded() || shCover == 0 ? SoundEvents.WOOD_PLACE : SoundEvents.GRASS_PLACE);
        }
        return true;
    }

    public void removeHide(Player player) {
        if (hideItem == null) return;
        Item item = BuiltInRegistries.ITEM.get(hideItem);
        hideItem = null;
        ItemStack back = new ItemStack(item);
        if (!player.getInventory().add(back)) player.drop(back, false);
        player.displayClientMessage(Component.translatable("tides_bushcraft.hide.off"), true);
        changed(SoundEvents.WOOL_BREAK);
    }

    /** Broken: give back the hide, string, and half the sticks. Leaves are lost. */
    public void dropContents() {
        if (level == null || level.isClientSide) return;
        BlockPos p = worldPosition;
        if (hideItem != null) Containers.dropItemStack(level, p.getX(), p.getY(), p.getZ(), new ItemStack(BuiltInRegistries.ITEM.get(hideItem)));
        int s = (sticks + shSticks) / 2;
        while (s > 0) {
            int n = Math.min(64, s);
            Containers.dropItemStack(level, p.getX(), p.getY(), p.getZ(), new ItemStack(Items.STICK, n));
            s -= n;
        }
        if (string + shString > 0) Containers.dropItemStack(level, p.getX(), p.getY(), p.getZ(), new ItemStack(Items.STRING, string + shString));
    }

    private static void consume(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }

    private static ResourceLocation blockId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    private void changed(net.minecraft.sounds.SoundEvent sound) {
        setChanged();
        if (level != null) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.8F, 0.9F + level.random.nextFloat() * 0.2F);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ---- messages ------------------------------------------------------------------------

    public Component name() {
        return Component.translatable("tides_bushcraft.bed." + kind.name().toLowerCase());
    }

    public Component shelterName() {
        return Component.translatable("tides_bushcraft.shelter." + shelter.name().toLowerCase());
    }

    /** What the build needs next, for the action bar. */
    public Component progress() {
        if (isComplete()) {
            if (shelter != Shelter.NONE && !shelterComplete()) {
                if (shSticks >= shelterSticksNeeded() && shString < shelterStringNeeded())
                    return Component.literal("Add string " + shString + "/" + shelterStringNeeded());
                return shSticks < shelterSticksNeeded()
                        ? Component.translatable("tides_bushcraft.need.sticks", shelterName(), shSticks, shelterSticksNeeded())
                        : Component.translatable("tides_bushcraft.need.cover." + shelter.name().toLowerCase(), shCover, shelterCoverNeeded());
            }
            if (shelter != Shelter.NONE) {
                if (condition().frameWear > .05F) return Component.literal("Shelter: add sticks");
                if (condition().leafWear > .05F) return Component.literal("Shelter: add leaves");
            }
            return name();
        }
        return switch (kind) {
            case SITE -> sticks < PEGS
                    ? Component.translatable("tides_bushcraft.need.sticks", name(), sticks, PEGS)
                    : Component.translatableWithFallback("tides_bushcraft.add_leaves", "Add leaves");
            case BOUGH -> Component.translatable("tides_bushcraft.need.leaves", name(), leaves, BOUGH_LEAVES);
            case BUSHCRAFT, RAISED -> {
                if (kind == Kind.RAISED && string < RAISED_STRING)
                    yield Component.translatable("tides_bushcraft.need.string", name(), string, RAISED_STRING);
                int need = kind == Kind.RAISED ? RAISED_STICKS : BUSH_STICKS;
                if (sticks < need) yield Component.translatable("tides_bushcraft.need.sticks", name(), sticks, need);
                if (clutter < CLUTTER) yield Component.translatable("tides_bushcraft.need.clutter", name(), clutter, CLUTTER);
                yield Component.translatable("tides_bushcraft.need.top", name(), top, TOP);
            }
        };
    }

    // ---- warmth --------------------------------------------------------------------------

    public boolean sheltered() {
        return level != null && (com.lizzieashton.tides_bushcraft.compat.TentCover.overhead(level, worldPosition) || !level.canSeeSky(worldPosition.above()));
    }

    /** Warmth in Legendary Survival Overhaul's degrees, added to body temperature while lying here. */
    public float warmth() {
        float base = switch (kind) {
            case SITE -> 0;
            case BOUGH -> 3;
            case BUSHCRAFT -> 5;
            case RAISED -> 7;
        };
        float w = base * (1 - 0.7F * wear) * (1 - 0.6F * wet * (hasHide() ? 0.5F : 1));
        if (hasHide()) w += 3;
        w += (shelter == Shelter.DEBRIS_HUT ? 1.5F : .75F) * shelterCover()
                * condition().strength() * (1 - .7F * condition().damp);
        if (level != null && com.lizzieashton.tides_bushcraft.compat.TentCover.overhead(level, worldPosition)) w += 4;
        if (nearFire) w += 3;
        return w;
    }

    public Component warmthMessage() {
        float w = warmth();
        String level = w < 3 ? "cold" : w < 6 ? "cool" : w < 9 ? "warm" : "snug";
        Component msg = Component.translatable("tides_bushcraft.warmth", Component.translatable("tides_bushcraft.warmth." + level));
        if (wet > 0.3F) msg = Component.translatable("tides_bushcraft.warmth.and", msg, Component.translatable("tides_bushcraft.warmth.damp"));
        if (wear > 0.6F) msg = Component.translatable("tides_bushcraft.warmth.and", msg, Component.translatable("tides_bushcraft.warmth.worn"));
        if (nearFire) msg = Component.translatable("tides_bushcraft.warmth.and", msg, Component.translatable("tides_bushcraft.warmth.fire"));
        return msg;
    }

    // ---- ticking: wear, rain, fire -------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, CampBedBlockEntity be) {
        if (state.getValue(CampBedBlock.PART) != BedPart.HEAD || level.getGameTime() % 20 != 0) return;
        be.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        long now = level.getGameTime();
        if (lastTime < 0) lastTime = now;
        // PAE replays this same ticker under its historical clock, one day at a time.
        // Never apply today's storm to a large unloaded gap; PAE owns that interval.
        long dt = Math.min(20, Math.max(0, now - lastTime));
        lastTime = now;
        if (dt <= 0) return;
        nearFire = findFire(level, pos);
        float rain = 0, wind = 0;
        boolean exposed = !sheltered();
        if (exposed && level instanceof net.minecraft.server.level.ServerLevel server) {
            if (net.neoforged.fml.ModList.get().isLoaded("project_atmosphere_extended")) {
                float[] weather = com.lizzieashton.tides_bushcraft.compat.PaeWeather.at(server, pos.above());
                rain = weather[0];
                wind = weather[1];
            } else rain = level.isRainingAt(pos.above()) ? 1 : 0;
        }
        int oldShelter = Math.round(condition().leafWear * 20) + 21 * Math.round(condition().frameWear * 20)
                + 441 * Math.round(condition().damp * 20);
        if (shelter != Shelter.NONE) {
            condition().advance(dt / (float) DAY, rain, wind, nearFire);
            if (condition().collapsed()) {
                // Collapse loses the shelter without spawning items during historical replay.
                shelter = Shelter.NONE;
                shSticks = 0;
                shCover = 0;
                shString = 0;
                shLeaf = null;
                shClutter = null;
                shelterCondition = new ShelterCondition();
                level.sendBlockUpdated(pos, state, state, 3);
            }
        }
        if (isComplete()) {
            float rate = 1F / (lifeDays() * DAY) * (wet > .3F ? 2 : 1);
            wear = Math.min(1, wear + dt * rate);
        }
        if (rain > 0) {
            wet = Math.min(1, wet + dt / 1200F * rain * (1 - shelterProtection()) * (hasHide() ? .5F : 1));
        } else {
            wet = Math.max(0, wet - dt / 9600F * (nearFire ? 4 : 1));
        }
        int newShelter = Math.round(condition().leafWear * 20) + 21 * Math.round(condition().frameWear * 20)
                + 441 * Math.round(condition().damp * 20);
        if (oldShelter != newShelter) level.sendBlockUpdated(pos, state, state, 3);
        setChanged();
        int wb = Math.round(wear * 20), tb = Math.round(wet * 20);
        if (wb != syncedWear || tb != syncedWet) {
            syncedWear = wb;
            syncedWet = tb;
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    private static boolean findFire(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-5, -2, -5), pos.offset(5, 2, 5))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.CAMPFIRES) && CampfireBlock.isLitCampfire(s)) return true;
        }
        return false;
    }

    // ---- saving and syncing --------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("kind", kind.name());
        tag.putInt("sticks", sticks);
        tag.putInt("leaves", leaves);
        tag.putInt("clutter", clutter);
        tag.putInt("top", top);
        tag.putInt("string", string);
        tag.putInt("saved_top", savedTop);
        tag.putBoolean("bough_mattress", boughMattress);
        putId(tag, "leaf", leafBlock);
        putId(tag, "clutter_block", clutterBlock);
        putId(tag, "top_item", topItem);
        if (topKind != null) tag.putString("top_kind", topKind.name());
        putId(tag, "hide", hideItem);
        tag.putFloat("wear", wear);
        tag.putInt("bedding_needed", beddingNeeded);
        tag.putFloat("wet", wet);
        tag.putBoolean("fire", nearFire);
        tag.putLong("last", lastTime);
        tag.putString("shelter", shelter.name());
        tag.putInt("sh_sticks", shSticks);
        tag.putInt("sh_cover", shCover);
        tag.putInt("sh_string", shString);
        tag.putInt("sh_side", shSide);
        tag.putFloat("sh_leaf_wear", condition().leafWear);
        tag.putFloat("sh_frame_wear", condition().frameWear);
        tag.putFloat("sh_damp", condition().damp);
        putId(tag, "sh_leaf", shLeaf);
        putId(tag, "sh_clutter", shClutter);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        kind = enumOr(Kind.class, tag.getString("kind"), Kind.SITE);
        sticks = tag.getInt("sticks");
        leaves = tag.getInt("leaves");
        clutter = tag.getInt("clutter");
        top = tag.getInt("top");
        string = tag.getInt("string");
        savedTop = tag.getInt("saved_top");
        boughMattress = tag.getBoolean("bough_mattress") || savedTop > 0;
        leafBlock = getId(tag, "leaf");
        clutterBlock = getId(tag, "clutter_block");
        topItem = getId(tag, "top_item");
        topKind = tag.contains("top_kind") ? enumOr(TopKind.class, tag.getString("top_kind"), null) : null;
        hideItem = getId(tag, "hide");
        wear = tag.getFloat("wear");
        beddingNeeded = tag.getInt("bedding_needed");
        wet = tag.getFloat("wet");
        nearFire = tag.getBoolean("fire");
        lastTime = tag.contains("last") ? tag.getLong("last") : -1;
        shelter = enumOr(Shelter.class, tag.getString("shelter"), Shelter.NONE);
        shSticks = tag.getInt("sh_sticks");
        shCover = tag.getInt("sh_cover");
        shString = tag.getInt("sh_string");
        shSide = tag.contains("sh_side") ? tag.getInt("sh_side") : 1;
        condition().leafWear = tag.getFloat("sh_leaf_wear");
        condition().frameWear = tag.getFloat("sh_frame_wear");
        condition().damp = tag.getFloat("sh_damp");
        shLeaf = getId(tag, "sh_leaf");
        shClutter = getId(tag, "sh_clutter");
    }

    private static void putId(CompoundTag tag, String key, ResourceLocation id) {
        if (id != null) tag.putString(key, id.toString());
    }

    private static ResourceLocation getId(CompoundTag tag, String key) {
        return tag.contains(key) ? ResourceLocation.tryParse(tag.getString(key)) : null;
    }

    private static <E extends Enum<E>> E enumOr(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
