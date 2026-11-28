package dev.saturnclient.systems.modules.combat;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.events.EventHandler;
import dev.saturnclient.events.InputEvent;
import dev.saturnclient.events.ManualUseEvent;
import dev.saturnclient.events.PreTickEvent;
import dev.saturnclient.events.TickBoundaryEvent;
import dev.saturnclient.settings.BooleanSetting;
import dev.saturnclient.settings.RaycastSetting;
import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;
import dev.saturnclient.utils.combat.TargetFinder;
import dev.saturnclient.utils.player.InventoryUtils;
import dev.saturnclient.utils.rotation.Rotation;
import dev.saturnclient.utils.rotation.RotationRaycast;
import dev.saturnclient.utils.rotation.RotationUtils;
import dev.saturnclient.utils.world.BlockInteractionController;
import dev.saturnclient.utils.world.BlockPlacement;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AutoTrapModule extends Module {
    private static final double JUMP_HEIGHT = 1.0;
    private final BooleanSetting autoObsidian = addSetting(new BooleanSetting("Auto Obsidian", false));
    private final BooleanSetting headWeb = addSetting(new BooleanSetting("Head web", true));
    private final BooleanSetting jump = addSetting(new BooleanSetting("Jump", true));
    private final RaycastSetting raycast = addSetting(new RaycastSetting());
    private final BlockInteractionController<Target> interaction = new BlockInteractionController<>(
            this, this::isEnabled, this::addSetting, true) {
        @Override
        protected Target findTarget(Minecraft client) {
            return AutoTrapModule.this.findTarget(client);
        }

        @Override
        protected boolean validTarget(Minecraft client, Target target) {
            return AutoTrapModule.this.validTarget(client, target);
        }

        @Override
        protected boolean matches(Target target, BlockHitResult hit) {
            return AutoTrapModule.this.matches(target, hit);
        }

        @Override
        protected int rotationPriority() {
            return 5;
        }

        @Override
        protected boolean restoreAfterUse() {
            return false;
        }

        @Override
        protected boolean holdSelection() {
            return true;
        }

        @Override
        protected boolean keepAimingBetweenInteractions() {
            return true;
        }

        @Override
        protected InteractionResult interact(Minecraft client, Target target, InteractionHand hand,
                                             BlockHitResult hit, Rotation rotation) {
            return target.item() == Items.LAVA_BUCKET || target.item() == Items.WATER_BUCKET
                    ? useHeldItem(client, hand, rotation)
                    : super.interact(client, target, hand, hit, rotation);
        }

        @Override
        protected BlockHitResult traceTarget(Minecraft client, Target target, Rotation rotation) {
            return AutoTrapModule.this.trace(client, client.player.getEyePosition(), rotation.direction(),
                    target.hit().getBlockPos());
        }
    };
    private boolean wantsJump;
    private int trappingUntil = -1;
    private int jumpedAt = -100;
    private Player autoPlanPlayer;
    private int autoPlanY = Integer.MIN_VALUE;
    private long autoPlanColumns = Long.MIN_VALUE;
    private Item autoPlanWall;
    private List<Spot> autoPlan;

    private enum Kind { WEB, WALL, ROOF, HELPER, LAVA, WATER }

    private record Spot(BlockPos position, Item item, Kind kind, BlockPos column) {
        private static Spot web(BlockPos position) {
            return new Spot(position, Items.COBWEB, Kind.WEB, null);
        }

        private static Spot wall(BlockPos position, Item item) {
            return wall(position, item, null);
        }

        private static Spot wall(BlockPos position, Item item, BlockPos column) {
            return new Spot(position, item, Kind.WALL, column);
        }

        private static Spot roof(BlockPos position, Item item) {
            return new Spot(position, item, Kind.ROOF, null);
        }

        private static Spot helper(BlockPos position, Item item) {
            return new Spot(position, item, Kind.HELPER, null);
        }

        private static Spot lava(BlockPos position) {
            return new Spot(position, Items.LAVA_BUCKET, Kind.LAVA, null);
        }

        private static Spot water(BlockPos position, BlockPos column) {
            return new Spot(position, Items.WATER_BUCKET, Kind.WATER, column);
        }
    }

    private record FlowPlan(BlockPos feet, Direction waterDirection, BlockPos water, BlockPos waterSupport,
                            BlockPos roofHelper, BlockPos roofSupport) {
    }

    private record Target(BlockPos position, BlockHitResult hit, Vec3 aim, Item item, Player player, Spot spot)
            implements BlockInteractionController.BlockTarget {
    }

    public AutoTrapModule() {
        super("AutoTrap", "Encloses a target with obsidian, including the auto obsidian lava and water flow.", Category.COMBAT);
        interaction.setDefaultDelays(0, 0);
        headWeb.visibleWhen(() -> !autoObsidian.get());
    }

    @Override
    protected void onDisable() {
        interaction.disable();
        wantsJump = false;
        trappingUntil = -1;
        clearAutoPlan();
    }

    private void clearAutoPlan() {
        autoPlanPlayer = null;
        autoPlanY = Integer.MIN_VALUE;
        autoPlanColumns = Long.MIN_VALUE;
        autoPlanWall = null;
        autoPlan = null;
    }

    public boolean trapping(Minecraft client) {
        return isEnabled() && client.player != null && client.player.tickCount <= trappingUntil;
    }

    public void tickSwap(Minecraft client) {
        interaction.tickSwap(client);
    }

    @Override
    public void tick(Minecraft client) {
        interaction.tick(client);
        if (trapping(client) && !interaction.hasTarget()) {
            var held = SaturnClient.ROTATIONS.packetRotation();
            if (held != null) SaturnClient.ROTATIONS.requestSilent(held, 180, 5, true);
        }
    }

    @Override
    public void tickInput(Minecraft client) {
        interaction.tickInput(client);
    }

    public boolean allowManualUse(Minecraft client) {
        return interaction.allowManualUse(client);
    }

    public void afterTickBoundary() {
        interaction.afterTickBoundary();
    }

    public Input prepareInput(Minecraft client, Input input) {
        if (!isEnabled() || !jump.get() || !wantsJump || client.player == null || !client.player.onGround()) return input;
        jumpedAt = client.player.tickCount;
        return new Input(input.forward(), input.backward(), input.left(), input.right(), true, input.shift(), input.sprint());
    }

    private Player victim(Minecraft client) {
        return TargetFinder.nearest(client, true, player -> inReach(client, player), client.player::distanceToSqr);
    }

    private static boolean inReach(Minecraft client, Player player) {
        Vec3 eyes = client.player.getEyePosition();
        double reach = client.player.blockInteractionRange();
        return eyes.distanceToSqr(RotationUtils.nearestPoint(eyes, player.getBoundingBox())) <= reach * reach;
    }

    private static boolean usable(Minecraft client, Player player) {
        return TargetFinder.eligible(client, player, true);
    }

    private List<Spot> plan(Minecraft client, Player player) {
        var box = player.getBoundingBox();
        int feetY = Mth.floor(player.getY() + 0.2);
        Set<Long> columns = new LinkedHashSet<>();
        for (int x = Mth.floor(box.minX + 1.0E-4); x <= Mth.floor(box.maxX - 1.0E-4); x++) {
            for (int z = Mth.floor(box.minZ + 1.0E-4); z <= Mth.floor(box.maxZ - 1.0E-4); z++) {
                columns.add(BlockPos.asLong(x, 0, z));
            }
        }
        List<BlockPos> footprint = new ArrayList<>();
        for (long column : columns) footprint.add(BlockPos.of(column).atY(feetY));
        Item wall = wallItem(client);
        if (autoObsidian.get()) {
            long columnsHash = columnsHash(columns);
            boolean cached = autoPlan != null && autoPlanPlayer == player && autoPlanY == feetY
                    && autoPlanColumns == columnsHash && autoPlanWall == wall;
            if (cached) {
                return autoPlan;
            }
            List<Spot> obsidian = obsidianSpots(client, player, footprint, columns, wall);
            if (obsidian != null) {
                autoPlanPlayer = player;
                autoPlanY = feetY;
                autoPlanColumns = columnsHash;
                autoPlanWall = wall;
                autoPlan = obsidian;
                return obsidian;
            }
            clearAutoPlan();
        }

        List<Spot> spots = new ArrayList<>();
        for (BlockPos feet : footprint) spots.add(Spot.web(feet));
        if (headWeb.get()) for (BlockPos feet : footprint) spots.add(Spot.web(feet.above()));
        List<BlockPos> walls = walls(columns, footprint);
        for (BlockPos side : walls) spots.add(Spot.wall(side, wall));
        for (BlockPos side : walls) spots.add(Spot.wall(side.above(), wall));
        List<BlockPos> roofs = new ArrayList<>();
        for (BlockPos feet : footprint) roofs.add(feet.above(2));
        for (BlockPos roof : roofs) spots.add(Spot.roof(roof, wall));
        BlockPos helper = roofHelper(client, roofs, columns);
        if (helper != null) spots.add(Spot.helper(helper, wall));
        return spots;
    }

    private static List<BlockPos> walls(Set<Long> columns, List<BlockPos> footprint) {
        List<BlockPos> walls = new ArrayList<>();
        for (BlockPos feet : footprint) {
            for (var direction : Direction.Plane.HORIZONTAL) {
                BlockPos side = feet.relative(direction);
                if (!columns.contains(BlockPos.asLong(side.getX(), 0, side.getZ())) && !walls.contains(side)) {
                    walls.add(side);
                }
            }
        }
        return walls;
    }

    private static long columnsHash(Set<Long> columns) {
        long hash = 0x9E3779B97F4A7C15L;
        for (long column : columns) {
            hash ^= Long.rotateLeft(column ^ 0x9E3779B97F4A7C15L, 17) + 0x85EBCA6B9C2BC2F5L;
        }
        return hash;
    }

    private static Item wallItem(Minecraft client) {
        var inventory = client.player.getInventory();
        if (InventoryUtils.findHotbar(inventory, Items.OBSIDIAN) >= 0) return Items.OBSIDIAN;
        var item = BlockPlacement.placeableItem(inventory);
        return item != null ? item : Items.OBSIDIAN;
    }

    private static BlockPos roofHelper(Minecraft client, List<BlockPos> roofs, Set<Long> columns) {
        Vec3 eyes = client.player.getEyePosition();
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;
        for (BlockPos roof : roofs) {
            if (!client.level.getBlockState(roof).canBeReplaced()) return null;
        }
        for (BlockPos roof : roofs) {
            for (var direction : Direction.Plane.HORIZONTAL) {
                BlockPos helper = roof.relative(direction);
                if (columns.contains(BlockPos.asLong(helper.getX(), 0, helper.getZ()))) continue;
                Vec3 normal = Vec3.atLowerCornerOf(direction.getOpposite().getUnitVec3i());
                Vec3 face = Vec3.atCenterOf(helper).add(normal.scale(0.5));
                double score = eyes.subtract(face).dot(normal);
                if (score > bestScore) {
                    bestScore = score;
                    best = helper;
                }
            }
        }
        return best;
    }

    private static List<Spot> obsidianSpots(Minecraft client, Player player, List<BlockPos> footprint,
                                            Set<Long> columns, Item wall) {
        var eyes = client.player.getEyePosition();
        Set<BlockPos> used = new HashSet<>();
        List<FlowPlan> flows = new ArrayList<>();
        for (BlockPos feet : footprint) {
            FlowPlan flow = flowPlan(client, eyes, feet, columns, used);
            if (flow == null) return null;
            flows.add(flow);
            used.add(flow.water());
            used.add(flow.waterSupport());
            used.add(flow.feet().relative(flow.waterDirection()));
            used.add(flow.roofHelper());
            used.add(flow.roofSupport());
        }

        List<Spot> spots = new ArrayList<>();
        Set<BlockPos> added = new HashSet<>();
        Map<BlockPos, BlockPos> flowColumns = new HashMap<>();
        for (FlowPlan flow : flows) {
            flowColumns.put(flow.feet().relative(flow.waterDirection()), flow.feet());
            flowColumns.put(flow.water(), flow.feet());
            add(spots, added, Spot.wall(flow.roofSupport(), wall));
            add(spots, added, Spot.helper(flow.waterSupport(), wall));
            add(spots, added, Spot.helper(flow.roofHelper(), wall));
        }
        for (BlockPos feet : footprint) {
            add(spots, added, Spot.roof(feet.above(2), wall));
        }
        for (BlockPos feet : footprint) {
            spots.add(Spot.lava(feet));
            spots.add(Spot.lava(feet.above()));
        }
        for (FlowPlan flow : flows) {
            spots.add(Spot.water(flow.water(), flow.feet()));
        }
        for (BlockPos side : walls(columns, footprint)) {
            add(spots, added, Spot.wall(side, wall, flowColumns.get(side)));
            BlockPos upper = side.above();
            add(spots, added, Spot.wall(upper, wall, flowColumns.get(upper)));
        }
        return spots;
    }

    private static void add(List<Spot> spots, Set<BlockPos> added, Spot spot) {
        if (added.add(spot.position())) spots.add(spot);
    }

    private static FlowPlan flowPlan(Minecraft client, Vec3 eyes, BlockPos feet, Set<Long> columns,
                                     Set<BlockPos> used) {
        BlockPos head = feet.above();
        BlockPos roof = feet.above(2);
        FlowPlan best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (var direction : Direction.Plane.HORIZONTAL) {
            var roofDirection = direction.getOpposite();
            BlockPos water = head.relative(direction);
            BlockPos support = water.relative(direction);
            BlockPos lowerFlow = feet.relative(direction);
            BlockPos helper = roof.relative(roofDirection);
            BlockPos roofSupport = head.relative(roofDirection);
            if (!freeColumn(columns, water) || !freeColumn(columns, support) || !freeColumn(columns, lowerFlow)
                    || !freeColumn(columns, helper) || !freeColumn(columns, roofSupport)) continue;
            if (used.contains(water) || used.contains(support) || used.contains(lowerFlow)
                    || used.contains(helper) || used.contains(roofSupport)) continue;
            if (!replaceable(client, water) || !replaceable(client, support) || !replaceable(client, lowerFlow)
                    || !replaceable(client, helper)) continue;
            if (!solid(client, feet.below()) || !solid(client, support.below())
                    || !solid(client, roofSupport.below())) continue;
            double score = -eyes.distanceToSqr(Vec3.atCenterOf(support));
            if (score > bestScore) {
                bestScore = score;
                best = new FlowPlan(feet, direction, water, support, helper, roofSupport);
            }
        }
        return best;
    }

    private static boolean freeColumn(Set<Long> columns, BlockPos position) {
        return !columns.contains(BlockPos.asLong(position.getX(), 0, position.getZ()));
    }

    private static boolean replaceable(Minecraft client, BlockPos position) {
        return client.level.getBlockState(position).canBeReplaced();
    }

    private static boolean solid(Minecraft client, BlockPos position) {
        var state = client.level.getBlockState(position);
        return !state.canBeReplaced() && !state.getShape(client.level, position).isEmpty();
    }

    private Target findTarget(Minecraft client) {
        wantsJump = false;
        var player = victim(client);
        if (player == null) return null;
        var inventory = client.player.getInventory();
        var eyes = client.player.getEyePosition();
        boolean jumpHelps = false;
        for (var spot : plan(client, player)) {
            if (!needed(client, spot) || InventoryUtils.findHotbar(inventory, spot.item()) < 0) continue;
            if (spot.kind() == Kind.HELPER && (jumpHelps || client.player.tickCount - jumpedAt < 12)) continue;
            var target = placement(client, spot, player, eyes);
            if (target != null) {
                engage(client, player);
                return target;
            }
            if (!jumpHelps && client.player.onGround() && placement(client, spot, player, eyes.add(0, JUMP_HEIGHT, 0)) != null) {
                jumpHelps = true;
            }
        }
        wantsJump = jumpHelps;
        if (jumpHelps) engage(client, player);
        return null;
    }

    private void engage(Minecraft client, Player player) {
        trappingUntil = client.player.tickCount + 10;
        SaturnClient.TARGETS.report(player);
    }

    private static boolean needed(Minecraft client, Spot spot) {
        var level = client.level;
        var state = level.getBlockState(spot.position());
        if (!state.canBeReplaced()) return false;
        if (spot.kind() == Kind.LAVA && lavaSource(level, spot.position())) return false;
        if (spot.kind() == Kind.WATER) {
            if (spot.column() == null || !lavaSource(level, spot.column())
                    || !lavaSource(level, spot.column().above())) return false;
            var fluid = level.getFluidState(spot.position());
            if (fluid.isSource() && fluid.is(FluidTags.WATER)) return false;
        }
        if (spot.kind() == Kind.WALL && spot.column() != null
                && (!obsidian(level, spot.column()) || !obsidian(level, spot.column().above()))) {
            return false;
        }
        return !(spot.item() instanceof BlockItem block) || spot.item().equals(Items.COBWEB)
                || level.isUnobstructed(block.getBlock().defaultBlockState(), spot.position(), CollisionContext.empty());
    }

    private static boolean lavaSource(Level level, BlockPos position) {
        var fluid = level.getFluidState(position);
        return fluid.isSource() && fluid.is(FluidTags.LAVA);
    }

    private static boolean obsidian(Level level, BlockPos position) {
        return level.getBlockState(position).is(Blocks.OBSIDIAN);
    }

    private Target placement(Minecraft client, Spot spot, Player player, Vec3 eyes) {
        double reach = client.player.blockInteractionRange();
        BlockPos pos = spot.position();
        for (var direction : Direction.values()) {
            var support = pos.relative(direction);
            var state = client.level.getBlockState(support);
            if (state.canBeReplaced() || state.getShape(client.level, support).isEmpty()) continue;
            var aim = Vec3.atCenterOf(pos).add(direction.getStepX() * 0.5, direction.getStepY() * 0.5, direction.getStepZ() * 0.5);
            if (eyes.distanceTo(aim) > reach) continue;
            var hit = trace(client, eyes, aim.subtract(eyes).normalize(), support);
            if (hit != null && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(support)
                    && hit.getBlockPos().relative(hit.getDirection()).equals(pos)) {
                return new Target(pos.immutable(), hit, hit.getLocation(), spot.item(), player, spot);
            }
        }
        return null;
    }

    private boolean validTarget(Minecraft client, Target target) {
        var player = target.player();
        if (player == null || !usable(client, player)) return false;
        if (!inReach(client, player)) return false;
        if (!needed(client, target.spot())) return false;
        var eyes = client.player.getEyePosition();
        return matches(target, trace(client, eyes, RotationUtils.lookAt(eyes, target.aim()).direction(), target.hit().getBlockPos()));
    }

    private BlockHitResult trace(Minecraft client, Vec3 eyes, Vec3 direction, BlockPos support) {
        double reach = client.player.blockInteractionRange();
        Vec3 end = eyes.add(direction.scale(reach));
        if (raycast.target()) return RotationRaycast.block(eyes, end, support);
        return client.level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
    }

    private boolean matches(Target target, BlockHitResult hit) {
        return hit != null && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(target.hit().getBlockPos())
                && hit.getDirection() == target.hit().getDirection();
    }

    @Override
    protected boolean alwaysListening() {
        return true;
    }

    @EventHandler(priority = 210)
    private void onPreTick(PreTickEvent event) {
        tickSwap(event.client());
    }

    @EventHandler(priority = 30)
    private void onManualUse(ManualUseEvent event) {
        if (!allowManualUse(event.client())) event.cancel();
    }

    @EventHandler(priority = 30)
    private void onTickBoundary(TickBoundaryEvent event) {
        afterTickBoundary();
    }

    @EventHandler(priority = 70)
    private void onInput(InputEvent event) {
        event.input(prepareInput(event.client(), event.input()));
    }
}
