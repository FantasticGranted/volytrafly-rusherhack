/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package com.volytrafly.rusher.flight;

import com.volytrafly.rusher.building.SchematicTargets;
import com.volytrafly.rusher.compat.Inv;
import com.volytrafly.rusher.compat.Inv.FindItemResult;
import com.volytrafly.rusher.hud.VolytraHuds;
import org.rusherhack.client.api.events.player.EventMove;
import org.rusherhack.client.api.events.client.EventUpdate;
import org.rusherhack.client.api.events.client.input.EventKeyboard;
import org.rusherhack.client.api.events.client.input.EventMouse;
import org.rusherhack.core.event.stage.Stage;
import org.rusherhack.core.event.subscribe.Subscribe;
import org.lwjgl.glfw.GLFW;
import org.rusherhack.client.api.utils.ChatUtils;
import static org.rusherhack.client.api.Globals.mc;
import org.rusherhack.client.api.bind.key.KeyboardKey;
import org.rusherhack.client.api.bind.key.MouseKey;
import org.rusherhack.client.api.setting.BindSetting;
import org.rusherhack.core.bind.key.IKey;
import org.rusherhack.core.bind.key.NullKey;
import org.rusherhack.core.setting.BooleanSetting;


import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Main module class */
public class VolytraFly extends VolytraFlySettings {
    // feature layers, they all go through this module to reach settings + each other
    final FlightAssistant flightAssistant = new FlightAssistant(this);
    final FlightBase flightBase = new FlightBase(this);
    final FlightPhysics flightPhysics = new FlightPhysics(this);
    final FlightAvoidance flightAvoidance = new FlightAvoidance(this);
    final FlightHighway flightHighway = new FlightHighway(this);
    final FlightSurvey flightSurvey = new FlightSurvey(this);
    final FlightAutonav flightAutonav = new FlightAutonav(this);
    final FlightSchematic flightSchematic = new FlightSchematic(this);
    final FlightAutohighway flightAutohighway = new FlightAutohighway(this);
    final FlightRecovery flightRecovery = new FlightRecovery(this);
    final FlightDurability flightDurability = new FlightDurability(this);

    // used by the HUD classes and the addon class
    public double getAutonavProgress() {
        return flightAutonav.getAutonavProgress();
    }

    public boolean isAutonavRoutePending() {
        return flightAutonav.isAutonavRoutePending();
    }

    public boolean isAutonavProgressLive() {
        return flightAutonav.isAutonavProgressLive();
    }

    public boolean isAssistantSorry() {
        return flightAssistant.isAssistantSorry();
    }

    public BlockPos getSchematicTargetBlock() {
        return flightAutonav.getSchematicTargetBlock();
    }

    public double getIntendedDistanceLastTick() {
        return flightBase.getIntendedDistanceLastTick();
    }

    public AutonavVisualState getAutonavVisualState() {
        return flightAutonav.getAutonavVisualState();
    }

    public boolean getAutonavRoute(List<Vec3> out) {
        return flightAutonav.getAutonavRoute(out);
    }

    public int[] getAutonavDestination() {
        return flightAutonav.getAutonavDestination();
    }

    public double getAutonavEtaSeconds() {
        return flightAutonav.getAutonavEtaSeconds();
    }

    public String getAssistantText() {
        return flightAssistant.getAssistantText();
    }

    public void goToTypedCoords() {
        flightAutonav.goToTypedCoords();
    }

    // rubberband within this % above the cap threshold counts as "at the line"
    private static final double RUBBERBAND_CAP_TOLERANCE_PERCENT = 5.0;
    private static final double RUBBERBAND_CAP_DURATION_SECONDS = 10.0;

    // ticks of accel to knock off after a rubberband
    private static final int RUBBERBAND_REWIND_TICKS = 15;

    // flight state
    private boolean lastJumpPressed;
    // auto takeoff: ticks to wait in the air before glide opens
    private static final int TAKEOFF_GLIDE_DELAY_TICKS = 1;
    private boolean takeoffActive;
    private int takeoffCooldown;
    // same, ticks left
    private int takeoffGlideWait;
    private double ticksLeft;
    // horizontal dist we actually told the player to move
    private double intendedDistanceAccum;

    private boolean glidingLastTick;
    // how long to retry opening the new elytra after a mid-flight swap
    static final int REGLIDE_WINDOW_TICKS = 10;
    // how many rubberbands within how long
    private static final int RUBBERBAND_CAP_TRIGGER_COUNT = 3;
    private static final long RUBBERBAND_CAP_TRIGGER_WINDOW_NANOS = 3_000_000_000L;
    // nanoTime stamps of recent rubberbands, oldest first
    private final ArrayDeque<Long> rubberbandQualifyingTimestamps = new ArrayDeque<>();
    private final AtomicInteger positionCorrections = new AtomicInteger();

    public int getPositionCorrections() {
        return positionCorrections.get();
    }

    @Override
    public void onEnable() {
        flightBase.cancelPendingActions();
        trackedWorld = mc.level;

        Player player = mc.player;

        VolytraHuds.sync(this);

        flightAssistant.resetAssistant();

        flightPhysics.atMaxSpeed = false;
        // jump held on enable isn't a fresh press
        lastJumpPressed = flightAvoidance.isKeyPhysicallyPressed(mc.options.keyJump);
        takeoffActive = false;
        takeoffCooldown = 0;
        takeoffGlideWait = 0;
        flightSurvey.resetSurvey();
        flightSchematic.resetSchematicTargeting();
        flightPhysics.launchSlowActive = false;
        flightPhysics.launchSlowFlightTicks = 0;
        ticksLeft = 0;
        flightPhysics.accelerationDelayTicks = 0;
        flightPhysics.bypassAccelerationDelayTicks = 0;
        flightPhysics.lastGlidePos = null;
        flightPhysics.lastGlideIntendedSpeed = 0;
        intendedDistanceAccum = 0;
        flightBase.intendedDistanceLastTick = 0;
        flightPhysics.overdriveCarry = 0;
        flightPhysics.overdriveSpent = false;
        flightPhysics.bypassRamping = false;

        // keep real horizontal speed, don't snap to min speed
        double currentHorizontalSpeed = player != null
            ? Math.hypot(player.getDeltaMovement().x(), player.getDeltaMovement().z())
            : 0;
        flightPhysics.acceleration = Math.max(flightPhysics.minHorizontalSpeed(), Math.min(currentHorizontalSpeed, horizontalSpeed.getValue()));
        if (flightPhysics.acceleration >= horizontalSpeed.getValue()) flightPhysics.atMaxSpeed = true;

        flightPhysics.resetVerticalAcceleration();

        flightPhysics.rubberbandCapTicksLeft = 0;
        rubberbandQualifyingTimestamps.clear();
        flightPhysics.unstickTicksLeft = 0;
        flightRecovery.unstickAnchor = null;
        flightRecovery.unstickReplanAnchor = null;
        flightRecovery.unstickReplanTicks = 0;
        flightRecovery.unstickRestartAnchor = null;
        flightRecovery.unstickRestartTicks = 0;

        flightPhysics.buildingModeEngaged = false;

        flightAutohighway.resetHighwayState();
        flightAutonav.resetAutonavState();
        // stale armed stuff shouldn't relaunch us
        flightRecovery.resetRelaunchState();
        flightHighway.highwayRelaunchArmed = false;

        glidingLastTick = false;
        flightRecovery.reglideTicksLeft = 0;
        flightDurability.reset();
        flightBase.inCobweb = false;

        if (player == null) return;

        if ((chestSwap.getValue() == ChestSwapMode.Always || chestSwap.getValue() == ChestSwapMode.WaitForGround)
            && player.getItemBySlot(EquipmentSlot.CHEST).getItem() != Items.ELYTRA && isToggled()) {
            flightBase.swapToChestSwap();
        }
    }

    @Override
    public void onDisable() {
        // clear leftovers from last session
        flightBase.cancelPendingActions();
        flightAssistant.mappingWaitingForChunks = false;
        flightAssistant.resetAssistant();

        if (autoPilot.getValue() || autohighway.getValue() || flightAssistant.autonavActive) mc.options.keyUp.setDown(false);
        flightAvoidance.resetPrediction();
        flightAvoidance.releaseAvoidance();
        flightAvoidance.releaseVerticalStep();
        flightHighway.releaseHighwayKeys();
        flightAutohighway.resetHighwayState();
        flightAutonav.resetAutonavState();
        flightRecovery.resetRelaunchState();
        flightHighway.highwayRelaunchArmed = false;
        takeoffActive = false;
        takeoffGlideWait = 0;
        flightHighway.schematicAvoid = null;
        if (flightAutonav.mapRouteExecutor != null) {
            flightAutonav.mapRouteExecutor.shutdownNow();
            flightAutonav.mapRouteExecutor = null;
        }
        flightAutonav.mapClicks.reset();

        // bus stops sending GameLeftEvent once we're off
        trackedWorld = null;

        // don't leave the chestplate on after a durability swap
        flightDurability.restoreNow();

        Player player = mc.player;
        if (player == null) return;

        if (chestSwap.getValue() == ChestSwapMode.Always && player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
            flightBase.swapToChestSwap();
        } else if (chestSwap.getValue() == ChestSwapMode.WaitForGround) {
            flightBase.enableGroundListener();
        }

        if (player.isFallFlying() && instaDrop.getValue()) {
            flightBase.enableInstaDropListener();
        }
    }

    // RusherHack has no "game left" event for modules; called from the tick when the world goes away
    void onGameLeft() {
        flightBase.cancelPendingActions();
        trackedWorld = null;
        // destination/highway from the old world means nothing here
        flightAutonav.resetAutonavState();
        // found blocks + the picked one, old world
        flightSchematic.resetSchematicTargeting();
        flightAutohighway.resetHighwayState();
        flightPhysics.unstickTicksLeft = 0;
        flightRecovery.unstickAnchor = null;
        flightRecovery.unstickReplanAnchor = null;
        flightRecovery.unstickReplanTicks = 0;
        flightRecovery.unstickRestartAnchor = null;
        flightRecovery.unstickRestartTicks = 0;
        flightRecovery.resetRelaunchState();
        flightHighway.highwayRelaunchArmed = false;
        flightPhysics.launchSlowActive = false;
        flightPhysics.launchSlowFlightTicks = 0;
        flightRecovery.reglideTicksLeft = 0;
        flightDurability.reset();
    }

    // true during endless elytra swap (for the HUD)
    public boolean elytraSwapInProgress() {
        return flightDurability.swapCorrectionExpected();
    }

    @Subscribe(stage = Stage.PRE)
    private void onPlayerMove(EventMove event) {
        Player player = mc.player;
        ClientLevel world = mc.level;

        if (world != trackedWorld) {
            if (trackedWorld != null) {
                flightBase.cancelPendingActions();
                if (flightAssistant.autonavActive) flightAutonav.cancelAutonav();
                flightAutohighway.resetHighwayState();
                flightSchematic.resetSchematicTargeting();
            }
            trackedWorld = world;
        }
        if (player == null || world == null) return;

        // endless elytra swap takes the elytra off for a moment but client keeps gliding,
        // so just carry on as normal
        boolean swapGlide = flightDurability.swapActive() && !player.onGround() && !player.isInWater();
        boolean gliding = player.isFallFlying() || swapGlide;

        if (!swapGlide && !(player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER))) {
            // keep jump edge current, held key isn't a fresh press
            lastJumpPressed = flightAvoidance.isKeyPhysicallyPressed(mc.options.keyJump);
            takeoffActive = false;
            takeoffGlideWait = 0;
            return;
        }

        autoTakeoff();
        flightAvoidance.updatePlayerAvoidance();
        flightBase.inCobweb = FlightBase.isInCobweb(player, world);

        if (gliding) {
            boolean bypass = flightBase.isBypassActive();
            if (flightPhysics.rubberbandCapTicksLeft > 0) flightAssistant.assistantFlag(FlightAssistant.AssistantSituation.RUBBERBAND_CAP);

            flightPhysics.bypassRamping = false;

            if (bypass) {
                // keep real horizontal velocity
                double horizontalSpeedNow = Math.hypot(event.getX(), event.getZ());
                if (horizontalSpeedNow > 1.0E-4) {
                    double newSpeed;

                    if (flightPhysics.forwardKeyNotPressed()) {
                        // bypass waits for forward key, plain glide till then and delay restarts
                        flightPhysics.bypassAccelerationDelayTicks = 0;
                        newSpeed = horizontalSpeedNow;
                    } else if (flightPhysics.bypassAccelerationDelayTicks < FlightPhysics.ACCELERATION_DELAY_TICKS) {
                        flightPhysics.bypassAccelerationDelayTicks++;
                        newSpeed = horizontalSpeedNow;
                    } else {
                        double cap = flightPhysics.horizontalSpeedCap();
                        newSpeed = FlightPhysics.nextSpeedFor(horizontalSpeedNow, accelerationStep.getValue(), accelerationPlateau.getValue(), cap);
                        flightPhysics.bypassRamping = newSpeed < cap * FlightPhysics.OVERDRIVE_OFF_FRACTION;
                    }

                    double scale = newSpeed / horizontalSpeedNow;
                    flightPhysics.velX = event.getX() * scale;
                    flightPhysics.velZ = event.getZ() * scale;
                } else {
                    // no horizontal motion to scale yet
                    flightPhysics.bypassAccelerationDelayTicks = 0;
                    flightPhysics.velX = event.getX();
                    flightPhysics.velZ = event.getZ();
                }
            } else {
                flightPhysics.velX = 0;
                flightPhysics.velZ = 0;
            }
            flightPhysics.velY = event.getY();

            flightPhysics.forward = Vec3.directionFromRotation(0, player.getYRot()).scale(0.1);
            flightPhysics.right = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(0.1);

            if (player.isInWater() && stopInWater.getValue()) {
                ClientPacketListener networkHandler = mc.getConnection();
                if (networkHandler != null) {
                    networkHandler.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                }
                return;
            }

            flightPhysics.handleFallMultiplier();
            handleAutopilot();

            if (!bypass) {
                flightPhysics.resetRampOnCollision(player);
                flightPhysics.handleAcceleration();
                flightPhysics.handleHorizontalSpeed();
            }
            flightHighway.applyHighwaySteering();
            // overdrive extra ticks are horizontal only, vertical ramp must not advance
            if (!flightPhysics.overdriveExtraTick) flightPhysics.handleVerticalAcceleration();
            flightPhysics.handleVerticalSpeed();
            flightHighway.limitHighwayVerticalStep();
            flightPhysics.handleAntiSlam();
            flightPhysics.handleBuildingMode();
            flightPhysics.handleMaxHeight();
            flightHighway.applyHighwaySlopeCoupling();
            flightHighway.applyHighwayClearanceGuard(player);

            // no vertical movement in an overdrive extra tick
            if (flightPhysics.overdriveExtraTick) flightPhysics.velY = 0;

            // after every steering step so nothing moves us while chunks load
            flightPhysics.handleMappingMode();

            int chunkX = (int) Math.floor((player.getX() + flightPhysics.velX) / 16.0);
            int chunkZ = (int) Math.floor((player.getZ() + flightPhysics.velZ) / 16.0);
            if (dontGoIntoUnloadedChunks.getValue() && !world.getChunkSource().hasChunk(chunkX, chunkZ)) {
                // don't reset accel/ramp here
                flightAssistant.assistantFlag(FlightAssistant.AssistantSituation.UNLOADED_CHUNKS);
                flightSurvey.unloadedChunkHold = true;
                event.setMotion(0, flightPhysics.velY, 0);
            } else {
                flightSurvey.unloadedChunkHold = false;
                event.setMotion(flightPhysics.velX, flightPhysics.velY, flightPhysics.velZ);
            }
        } else {
            flightAssistant.mappingWaitingForChunks = false;
            flightSurvey.unloadedChunkHold = false;
            flightPhysics.bypassRamping = false;

            if (flightHighway.lastForwardPressed) {
                mc.options.keyUp.setDown(false);
                flightHighway.lastForwardPressed = false;
            }
        }

        if (noCrash.getValue() && gliding) {
            Vec3 lookAheadPos = player.position().add(player.getDeltaMovement().normalize().scale(crashLookAhead.getValue()));
            ClipContext raycastContext = new ClipContext(player.position(), new Vec3(lookAheadPos.x(), player.getY(), lookAheadPos.z()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
            BlockHitResult hitResult = world.clip(raycastContext);
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                flightAssistant.assistantFlag(FlightAssistant.AssistantSituation.NO_CRASH);
                event.setMotion(0, flightPhysics.velY, 0);
            }
        }

        // endless elytra never goes past its limit
        if (gliding && flightDurability.endlessActive()) flightDurability.clampToEndlessLimit(event);

        if (gliding) {
            flightPhysics.lastGlidePos = player.position();
            flightPhysics.lastGlideIntendedSpeed = Math.hypot(event.getX(), event.getZ());
            intendedDistanceAccum += flightPhysics.lastGlideIntendedSpeed;
        } else {
            flightPhysics.lastGlidePos = null;
            flightPhysics.lastGlideIntendedSpeed = 0;
        }
    }

    @Subscribe(stage = Stage.POST)
    void onTick(EventUpdate event) {
        if (mc.level == null && trackedWorld != null) onGameLeft();
        if (flightPhysics.rubberbandCapTicksLeft > 0) flightPhysics.rubberbandCapTicksLeft--;

        flightAutonav.pollMapClick();

        if (autoReplenish.getValue()) {
            FindItemResult fireworks = Inv.find(stack -> stack.is(Items.FIREWORK_ROCKET));

            if (fireworks.found() && !Inv.isHotbar(fireworks.slot())) {
                Inv.moveToHotbar(fireworks.slot(), replenishSlot.getValue() - 1);
            }
        }

        Player player = mc.player;
        if (player != null) {
            boolean glidingNow = player.isFallFlying();
            // gliding, or was last tick and lost it (broken elytra ends glide)
            boolean wasFlying = glidingNow || glidingLastTick;

            if (replace.getValue()) {
                var chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
                boolean wearingElytra = chestStack.getItem() == Items.ELYTRA;

                // worn elytra about to give out, or already broke
                boolean needsReplacing = wearingElytra
                    ? chestStack.getMaxDamage() - chestStack.getDamageValue() <= replaceDurability.getValue()
                    : wasFlying && chestStack.isEmpty();

                if (needsReplacing) {
                    FindItemResult elytra = Inv.find(stack -> stack.getMaxDamage() - stack.getDamageValue() > replaceDurability.getValue() && stack.getItem() == Items.ELYTRA);

                    if (elytra.found()) {
                        Inv.moveToChestArmor(elytra.slot());
                        // swap/break drops us out of the glide
                        if (wasFlying) flightRecovery.reglideTicksLeft = REGLIDE_WINDOW_TICKS;
                    }
                }
            }

            flightDurability.tick(player);
            flightRecovery.continueGlideAfterSwap(player);
            flightRecovery.relaunchAfterLanding(player);
            flightPhysics.updateLaunchSlow(player);
            flightRecovery.updateUnstick(player);
            glidingLastTick = player.isFallFlying();
        }

        flightPhysics.runOverdrive();

        flightBase.intendedDistanceLastTick = intendedDistanceAccum;
        intendedDistanceAccum = 0;
    }

    // overdrive's extra ticks run the whole player tick, which sends a position packet each time
    @Subscribe
    void onPacketSend(org.rusherhack.client.api.events.network.EventPacket.Send event) {
        if (!flightPhysics.overdriveExtraTick || mc.player == null || !(event.getPacket() instanceof ServerboundMovePlayerPacket)) return;
        boolean sane = FlightBase.isOverdrivePacketSane(mc.player);
        if (!sane) flightPhysics.overdriveInsane = true;
        if (!sane || flightPhysics.overdriveDropPackets) event.setCancelled(true);
    }

    @Subscribe
    void onPacketReceive(org.rusherhack.client.api.events.network.EventPacket.Receive event) {
        // server reacting to a hidden durability swap (glide drop, slot fix, equip sound)
        if (flightDurability.shouldDropPacket(event.getPacket())) {
            event.setCancelled(true);
            return;
        }

        if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
            positionCorrections.incrementAndGet();
            // correction during an endless elytra swap (or the late reply) is our own doing,
            // keep ramps
            if (flightDurability.swapCorrectionExpected()) return;
            Player player = mc.player;
            ClientLevel world = mc.level;

            // mid-flight only
            boolean inFlight = player != null && world != null && player.isFallFlying();

            // same whether preserved or reset below
            if (inFlight && rubberbandSpeedCap.getValue()) {
                double speedBps = Math.hypot(player.getDeltaMovement().x(), player.getDeltaMovement().z()) * 20;
                double thresholdBps = rubberbandSpeedCapThreshold.getValue();
                double toleranceBps = thresholdBps * (RUBBERBAND_CAP_TOLERANCE_PERCENT / 100.0);

                if (speedBps >= thresholdBps && speedBps <= thresholdBps + toleranceBps) {
                    long now = System.nanoTime();
                    rubberbandQualifyingTimestamps.addLast(now);
                    while (!rubberbandQualifyingTimestamps.isEmpty()
                        && now - rubberbandQualifyingTimestamps.peekFirst() > RUBBERBAND_CAP_TRIGGER_WINDOW_NANOS) {
                        rubberbandQualifyingTimestamps.pollFirst();
                    }

                    if (rubberbandQualifyingTimestamps.size() >= RUBBERBAND_CAP_TRIGGER_COUNT) {
                        flightPhysics.rubberbandCapTicksLeft = (int) Math.round(RUBBERBAND_CAP_DURATION_SECONDS * 20);
                        flightPhysics.rubberbandCapSpeed = thresholdBps / 20;
                        // needs a fresh run of rubberbands to fire again
                        rubberbandQualifyingTimestamps.clear();
                    }
                }
            }

            if (inFlight) {
                // packet goes through, server pos applied
                int rewindTicks = RUBBERBAND_REWIND_TICKS;
                double keptSpeed = FlightPhysics.rewindSpeedFor(flightPhysics.acceleration, accelerationStep.getValue(), accelerationPlateau.getValue(), flightPhysics.minHorizontalSpeed(), rewindTicks);

                if (keptSpeed < flightPhysics.acceleration) {
                    flightPhysics.acceleration = keptSpeed;
                    flightPhysics.atMaxSpeed = false;
                    flightPhysics.accelerationDelayTicks = 0;

                    flightPhysics.verticalAcceleration = FlightPhysics.rewindSpeedFor(flightPhysics.verticalAcceleration, verticalAccelerationStep.getValue(), verticalAccelerationPlateau.getValue(), flightPhysics.minVerticalSpeed(), rewindTicks);
                    flightPhysics.atMaxVerticalSpeed = false;
                    flightPhysics.verticalAccelerationDelayTicks = 0;
                }

                return;
            }

            flightPhysics.zeroAcceleration();
        }
    }

    @Subscribe(stage = Stage.POST)
    void onRender2D(org.rusherhack.client.api.events.render.EventRender2D event) {
        renderMappingWarning(event);
    }

    private void renderMappingWarning(org.rusherhack.client.api.events.render.EventRender2D event) {
        if (!mappingMode.getValue() || !flightAssistant.mappingWaitingForChunks) return;
        // assistant says this itself when showing
        if (volytraAssistant.getValue()) return;

        String text = "VolytraFly: Waiting for chunks to load (render radius: " + mappingRenderRadius.getValue() + ")";
        int orange = 0xFFFFA500;

        int x = (mc.getWindow().getGuiScaledWidth() - mc.font.width(text)) / 2;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 20;

        var renderer = org.rusherhack.client.api.RusherHackAPI.getRenderer2D();
        var font = org.rusherhack.client.api.RusherHackAPI.fonts().getFontRenderer();
        boolean building = renderer.isBuilding();
        if (!building) renderer.begin(event.getGraphics(), font);
        font.drawString(text, x, y, orange, true);
        if (!building) renderer.end();
    }

    private void toggleWithFeedback(BooleanSetting setting, String label) {
        setting.setValue(!setting.getValue());
        sendToggleFeedback(label, setting.getValue());
    }

    private void sendToggleFeedback(String label, boolean on) {
        ChatUtils.print("VolytraFly: " + label + " " + (on ? ChatFormatting.GREEN + "on" : ChatFormatting.RED + "off"));
    }

    private static boolean bindMatches(BindSetting bind, int code, boolean mouse) {
        IKey key = bind.getValue();
        if (key == null || key instanceof NullKey) return false;
        return mouse ? key instanceof MouseKey mouseKey && mouseKey.getKeyCode() == code
            : key instanceof KeyboardKey keyboardKey && keyboardKey.getKeyCode() == code;
    }

    @Subscribe(stage = Stage.ON)
    private void onKey(EventKeyboard event) {
        if (event.getAction() != GLFW.GLFW_PRESS) return;
        onBindPress(event.getKey(), false);
    }

    @Subscribe(stage = Stage.ON)
    private void onMouse(EventMouse.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) return;
        onBindPress(event.getButton(), true);
    }

    /** Key or mouse button pressed while no screen is open. */
    void onBindPress(int code, boolean mouse) {
        if (mc.level == null || mc.screen != null) return;

        if (bindMatches(autoPilotKeybind, code, mouse)) toggleWithFeedback(autoPilot, "Autopilot");
        if (bindMatches(autohighwayKeybind, code, mouse)) toggleWithFeedback(autohighway, "Autohighway");
        if (bindMatches(mappingModeKeybind, code, mouse)) toggleWithFeedback(mappingMode, "Mapping Mode");
        if (bindMatches(buildingModeKeybind, code, mouse)) toggleWithFeedback(buildingMode, "Building Mode");
        if (bindMatches(bypassModeKeybind, code, mouse)) toggleWithFeedback(bypassMode, "Bypass Mode");
        if (bindMatches(playerAvoidanceKeybind, code, mouse)) toggleWithFeedback(playerAvoidance, "Player Avoidance");
        if (bindMatches(antiSlamKeybind, code, mouse)) toggleWithFeedback(antiSlam, "Anti Slam");
        if (bindMatches(endlessElytraKeybind, code, mouse)) toggleWithFeedback(endlessElytra, "Endless Elytra");
        if (bindMatches(overdriveKeybind, code, mouse)) toggleWithFeedback(overdrive, "Overdrive");
        if (bindMatches(autonavGoKeybind, code, mouse)) flightAutonav.goToTypedCoords();
        if (bindMatches(autonavKeybind, code, mouse)) {
            toggleWithFeedback(autonav, "Autonav");
            if (!autonav.getValue() && flightAssistant.autonavActive && !flightAssistant.schematicNav && !flightAssistant.highwayNav) flightAutonav.cancelAutonav();
        }
        if (flightAssistant.autonavActive && !flightAssistant.highwayNav && bindMatches(cancelKeybind, code, mouse)) {
            flightAutonav.cancelAutonav();
            ChatUtils.print("VolytraFly: Autonav cancelled.");
        }
    }

    // fresh jump press -> launch + open elytra
    private void autoTakeoff() {
        Player player = mc.player;
        if (player == null) return;

        if (takeoffCooldown > 0) takeoffCooldown--;

        // physical key only, avoidance/highway press jump virtually
        // and that isn't the user asking to take off
        boolean jumpPressed = flightAvoidance.isKeyPhysicallyPressed(mc.options.keyJump);

        if (!autoTakeOff.getValue() || !jumpPressed || player.isFallFlying()) {
            takeoffActive = false;
            takeoffGlideWait = 0;
        } else if (!lastJumpPressed) {
            takeoffActive = true;
            takeoffCooldown = 0;
        }
        lastJumpPressed = jumpPressed;

        if (!takeoffActive) return;
        if (!player.isAlive() || player.isPassenger() || player.getAbilities().flying
            || player.isInWater() || player.isInLava()) return;

        ClientPacketListener networkHandler = mc.getConnection();
        if (networkHandler == null) return;

        if (player.onGround()) {
            if (takeoffCooldown > 0) return;
            flightPhysics.beginLaunchSlow();
            player.setJumping(false);
            player.setSprinting(true);
            player.jumpFromGround();
            takeoffCooldown = FlightRecovery.RELAUNCH_RETRY_TICKS;

            takeoffGlideWait = TAKEOFF_GLIDE_DELAY_TICKS;
        } else {
            if (takeoffGlideWait > 0) {
                takeoffGlideWait--;
                if (takeoffGlideWait > 0) return;
            }

            if (player.tryToStartFallFlying()) {
                networkHandler.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            }
        }
    }

    private void handleAutopilot() {
        Player player = mc.player;
        // schematic targeting: schematic blocks count as solid
        flightHighway.schematicAvoid = buildingMode.getValue() && schematicTargeting.getValue() ? SchematicTargets.world() : null;
        if (player == null || !player.isFallFlying()) return;

        if (flightPhysics.overdriveExtraTick) return;

        // only unarm locked axis when the mode is off
        if (!autohighway.getValue()) flightAutohighway.resetHighwayState();

        flightHighway.highwaySteerTarget = null;
        flightPhysics.highwayTargetY = Double.NaN;
        flightPhysics.surveyDriving = false;
        flightPhysics.schematicDriving = false;

        // don't fight avoidance
        if (!flightPhysics.avoidanceSteering) {
            if (flightAssistant.autonavActive && autonav.getValue() && !flightAssistant.schematicNav && !flightAssistant.highwayNav) {
                flightAutonav.driveAutonav(player);
            } else if (flightSchematic.driveSchematicTargeting(player) || flightSurvey.driveSurvey(player)) {
                // building schematic targeting / mapping survey is steering this tick
                flightAutohighway.endHighwayNav();
            } else if (autohighway.getValue()) {
                flightAutohighway.driveAutohighway(player);
            } else {
                flightHighway.releaseHighwayKeys();
                if (autoPilot.getValue() && player.getY() > autoPilotMinimumHeight.getValue()) {
                    mc.options.keyUp.setDown(true);
                    flightHighway.lastForwardPressed = true;
                }
            }
        } else if (autohighway.getValue() || flightAssistant.autonavActive) {
            flightAssistant.assistantMarkActive();
            flightAssistant.assistantSay("avoiding", false, false, "Wuh-oh, a player! I'm making a detour");
        }

        if (useFireworks.getValue()) {
            if (ticksLeft <= 0) {
                ticksLeft = autoPilotFireworkDelay.getValue() * 20;

                FindItemResult itemResult = Inv.findInHotbar(Items.FIREWORK_ROCKET);
                if (!itemResult.found()) return;

                MultiPlayerGameMode interactionManager = mc.gameMode;
                if (interactionManager == null) return;

                if (Inv.isOffhand(itemResult.slot())) {
                    interactionManager.useItem(player, InteractionHand.OFF_HAND);
                    FlightBase.swingHand(player, InteractionHand.OFF_HAND);
                } else {
                    int previousSlot = org.rusherhack.client.api.utils.InventoryUtils.getSelectedHotbarSlot();
                    org.rusherhack.client.api.utils.InventoryUtils.setHotbarSlot(itemResult.slot());

                    interactionManager.useItem(player, InteractionHand.MAIN_HAND);
                    FlightBase.swingHand(player, InteractionHand.MAIN_HAND);

                    org.rusherhack.client.api.utils.InventoryUtils.setHotbarSlot(previousSlot);
                }
            }
            ticksLeft--;
        }
    }

    private static VolytraFly instance;

    public static VolytraFly get() {
        return instance;
    }

    public VolytraFly() {
        instance = this;
        this.addAliases("volytra-fly");
        registerAllSettings();
        speedometer.onChange(() -> VolytraHuds.sync(this));
        fuelGauge.onChange(() -> VolytraHuds.sync(this));
        modeLights.onChange(() -> VolytraHuds.sync(this));
        volytraAssistant.onChange(() -> VolytraHuds.sync(this));
        navProgress.onChange(() -> VolytraHuds.sync(this));
    }

    public void warning(String message) {
        ChatUtils.print(ChatFormatting.YELLOW + "VolytraFly: " + message);
    }

    public void tickGroundListener() {
        flightBase.tickGroundListener();
    }

    public void tickInstaDropListener() {
        flightBase.tickInstaDropListener();
    }

    // world we last saw, to catch world changes
    private ClientLevel trackedWorld;
}
