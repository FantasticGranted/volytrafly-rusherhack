/*
 * Settings ported from VolytraFly-Addon 0.1.3 by Volizray
 * (https://github.com/Volizray/VolytraFly-Addon), originally a Meteor Client addon.
 * That project is dedicated to the public domain under CC0 1.0.
 */
package com.volytrafly.rusher.flight;

import org.rusherhack.client.api.feature.module.ModuleCategory;
import org.rusherhack.client.api.feature.module.ToggleableModule;
import org.rusherhack.client.api.setting.BindSetting;
import org.rusherhack.client.api.setting.ColorSetting;
import org.rusherhack.client.api.setting.EntityTypeListSetting;
import org.rusherhack.core.bind.key.NullKey;
import org.rusherhack.core.setting.BooleanSetting;
import org.rusherhack.core.setting.EnumSetting;
import org.rusherhack.core.setting.NullSetting;
import org.rusherhack.core.setting.NumberSetting;

import java.awt.Color;

/**
 * Every user-facing setting of VolytraFly 0.1.3, with the addon's names, defaults and ranges.
 * RusherHack has no SettingGroup type, so each Meteor group is a NullSetting parent.
 * The addon's custom Meteor menu (panels, tabs, speed-curve graphs) is presentation only;
 * here every setting is listed in RusherHack's own settings screen.
 */
abstract class VolytraFlySettings extends ToggleableModule {
	/** Dedicated ClickGUI category, registered the same way the Volytra Utils port registers "Volytra Utils". */
	static ModuleCategory CATEGORY = ModuleCategory.MOVEMENT;

	protected final NullSetting sgGeneral = new NullSetting("General", "Speed curves, takeoff, and the limits applied to every mode");
	protected final NullSetting sgMapping = new NullSetting("Mapping", "Pauses horizontal movement until nearby chunks finish loading");
	protected final NullSetting sgBuilding = new NullSetting("Building Mode", "Eases speed down when blocks are nearby");
	protected final NullSetting sgBypass = new NullSetting("Bypass Mode", "Keeps real horizontal velocity and accelerates it");
	protected final NullSetting sgEndless = new NullSetting("Endless Elytra", "Swaps the elytra for a chestplate before the server wears it down");
	protected final NullSetting sgAvoidance = new NullSetting("Player Avoidance System", "Moves you away from nearby players, skulls, arrows, and blocks");
	protected final NullSetting sgLanding = new NullSetting("Landing", "Slows the fall as you approach the ground");
	protected final NullSetting sgInventory = new NullSetting("Inventory", "Elytra replacement, chest swap, and firework stocking");
	protected final NullSetting sgAutopilot = new NullSetting("Autopilot", "Flies forward above a minimum height and can fire fireworks");
	protected final NullSetting sgAutohighway = new NullSetting("Autohighway", "Locks onto the nearest highway and travels along it");
	protected final NullSetting sgAutonav = new NullSetting("Autonav", "Travels to selected coordinates while avoiding obstacles");
	protected final NullSetting sgOverdrive = new NullSetting("Overdrive", "Runs extra movement ticks to reach max speed almost instantly");
	protected final NullSetting sgVisuals = new NullSetting("Visuals", "Speedometer, switches, fuel gauge, assistant, Future Sight and autonav visuals");
	protected final NullSetting sgKeybinds = new NullSetting("Keybinds", "Keys that toggle modes while no screen is open");

	// keybinds
	public final BindSetting mappingModeKeybind = new BindSetting("mapping-mode-keybind", "Key to toggle Mapping Mode", NullKey.INSTANCE);
	public final BindSetting buildingModeKeybind = new BindSetting("building-mode-keybind", "Key to toggle Building Mode", NullKey.INSTANCE);
	public final BindSetting bypassModeKeybind = new BindSetting("bypass-mode-keybind", "Key to toggle Bypass Mode", NullKey.INSTANCE);
	public final BindSetting endlessElytraKeybind = new BindSetting("endless-elytra-keybind", "Key to toggle Endless Elytra", NullKey.INSTANCE);
	public final BindSetting playerAvoidanceKeybind = new BindSetting("player-avoidance-keybind", "Key to toggle Player Avoidance.", NullKey.INSTANCE);
	public final BindSetting antiSlamKeybind = new BindSetting("anti-slam-keybind", "Key to toggle anti-slam", NullKey.INSTANCE);
	public final BindSetting autoPilotKeybind = new BindSetting("auto-pilot-keybind", "Key to toggle Autopilot.", NullKey.INSTANCE);
	public final BindSetting autohighwayKeybind = new BindSetting("autohighway-keybind", "Key to toggle Autohighway", NullKey.INSTANCE);
	public final BindSetting overdriveKeybind = new BindSetting("overdrive-keybind", "Key to toggle Overdrive", NullKey.INSTANCE);
	public final BindSetting autonavKeybind = new BindSetting("autonav-keybind", "Key to toggle Autonav", NullKey.INSTANCE);
	public final BindSetting autonavGoKeybind = new BindSetting("autonav-go-keybind", "Key to start flying to the coords input in Autonav (same as the Go button)", NullKey.INSTANCE);
	public final BindSetting cancelKeybind = new BindSetting("cancel-keybind", "Key to cancel autonav", NullKey.INSTANCE);

	// mapping
	public final BooleanSetting mappingMode = new BooleanSetting("mapping-mode", "Pauses the player's horizontal movement until nearby chunks are loaded", false);
	public final NumberSetting<Integer> mappingRenderRadius = new NumberSetting<>("render-radius", "How many chunks around you need to load before you start moving again", 9, 0, 32).clampMin().incremental(1).setVisibility(mappingMode::getValue);
	public final BooleanSetting exploration = new BooleanSetting("exploration", "Explores on its own: starts from where you are and spirals outwards, mapping every chunk around the start without gaps", false).setVisibility(mappingMode::getValue);

	// building
	public final BooleanSetting buildingMode = new BooleanSetting("building-mode", "Slows you down when blocks are nearby", false);
	public final NumberSetting<Double> buildingModeDistance = new NumberSetting<>("building-mode-distance", "Distance from a block that triggers the slowdown", 15.0, 0.1, 30.0).clampMin().incremental(0.1).setVisibility(buildingMode::getValue);
	public final NumberSetting<Double> buildingModeMinSpeed = new NumberSetting<>("building-mode-min-speed", "Speed you ease down to when near blocks", 0.7, 0.0, 1.0).clampMin().incremental(0.01).setVisibility(buildingMode::getValue);
	public final BooleanSetting schematicTargeting = new BooleanSetting("schematic-targeting", "Flies to the nearest block of a loaded Litematica schematic that you have in your inventory", false).setVisibility(buildingMode::getValue);
	public final BooleanSetting schematicShulkerSeek = new BooleanSetting("shulker-seek", "When there's no block left that it can place, it flies you to the nearest shulker box", true).setVisibility(() -> buildingMode.getValue() && schematicTargeting.getValue());

	// bypass
	public final BooleanSetting bypassMode = new BooleanSetting("bypass-mode", "Switches out acceleration with additive flight to behave more like normal elytra flight", false);

	// endless elytra
	public final BooleanSetting endlessElytra = new BooleanSetting("endless-elytra", "Keeps your elytra from wearing down by briefly swapping it for a chestplate every so often. Needs a chestplate in your inventory. Your speed never goes above 2.999 in this mode", false);
	public final BooleanSetting endlessOnlyWhenHovering = new BooleanSetting("only-on-when-hovering", "Endless Elytra only swaps while you are standing still in the air. While you are moving the elytra wears down as normal", false).setVisibility(endlessElytra::getValue);

	// avoidance
	public final BooleanSetting playerAvoidance = new BooleanSetting("player-avoidance", "Distances you from threats when they get close", false);
	public final NumberSetting<Double> avoidanceRadius = new NumberSetting<>("radius", "Distance at which a player triggers avoidance", 30.0, 0.0, 50.0).clampMin().incremental(0.1).setVisibility(playerAvoidance::getValue);
	public final BooleanSetting avoidanceIgnoreFriends = new BooleanSetting("ignore-friends", "Ignores players on your friends list", true).setVisibility(playerAvoidance::getValue);
	public final BooleanSetting predictiveAvoidance = new BooleanSetting("predictive-avoidance", "Predicts the flight paths of players holding spears, and avoids them in advance if their path would cross your avoidance radius", true).setVisibility(playerAvoidance::getValue);
	public final BooleanSetting avoidWitherSkulls = new BooleanSetting("avoid-wither-skulls", "Also avoids wither skulls", true).setVisibility(playerAvoidance::getValue);
	public final NumberSetting<Double> witherSkullRadius = new NumberSetting<>("wither-skull-radius", "Distance at which a wither skull triggers avoidance", 10.0, 0.0, 50.0).clampMin().incremental(0.1).setVisibility(() -> playerAvoidance.getValue() && avoidWitherSkulls.getValue());
	public final BooleanSetting avoidArrows = new BooleanSetting("avoid-arrows", "Also avoids arrows", false).setVisibility(playerAvoidance::getValue);
	public final NumberSetting<Double> arrowRadius = new NumberSetting<>("arrow-radius", "Distance at which an arrow triggers avoidance", 50.0, 0.0, 50.0).clampMin().incremental(0.1).setVisibility(() -> playerAvoidance.getValue() && avoidArrows.getValue());
	public final BooleanSetting avoidBlocks = new BooleanSetting("avoid-blocks", "Also avoids nearby blocks while moving away from threats", true).setVisibility(playerAvoidance::getValue);
	public final NumberSetting<Double> blockAvoidanceRadius = new NumberSetting<>("block-radius", "Distance at which a block triggers avoidance", 3.0, 0.0, 10.0).clampMin().incremental(0.1).setVisibility(() -> playerAvoidance.getValue() && avoidBlocks.getValue());
	public final BooleanSetting avoidanceLateral = new BooleanSetting("sidestep", "Tries to move sideways to an incoming threat rather than just away", true).setVisibility(playerAvoidance::getValue);
	public final EntityTypeListSetting otherAvoidedEntities = new EntityTypeListSetting("other-entities", "Other entity types to avoid");
	public final NumberSetting<Double> otherEntitiesRadius = new NumberSetting<>("other-entities-radius", "Distance at which the extra entities trigger avoidance", 10.0, 0.0, 50.0).clampMin().incremental(0.1).setVisibility(() -> playerAvoidance.getValue() && !otherAvoidedEntities.getList().isEmpty());

	// landing
	public final BooleanSetting antiSlam = new BooleanSetting("anti-slam", "Slows you down when landing to prevent fall damage", true);
	public final NumberSetting<Double> antiSlamDistance = new NumberSetting<>("anti-slam-distance", "Distance from the ground where slowing begins", 10.0, 0.1, 30.0).clampMin().incremental(0.1).setVisibility(antiSlam::getValue);
	public final NumberSetting<Double> antiSlamMinDistance = new NumberSetting<>("anti-slam-min-distance", "Distance from the ground where speed reaches the minimum value", 0.5, 0.0, 5.0).clampMin().incremental(0.1).setVisibility(antiSlam::getValue);
	public final NumberSetting<Double> antiSlamMinSpeed = new NumberSetting<>("anti-slam-min-speed", "The speed to slow down to before landing", 0.2, 0.0, 1.0).clampMin().incremental(0.01).setVisibility(antiSlam::getValue);

	// general / core flight
	public final NumberSetting<Double> startSpeed = new NumberSetting<>("minimum-horizontal-speed", "The speed you start at when moving horizontally (before acceleration starts)", 2.999, 0.0, 10000.0).clampMin().incremental(0.001);
	public final NumberSetting<Double> horizontalSpeed = new NumberSetting<>("maximum-horizontal-speed", "The fastest horizontal speed will go (blocks per tick)", 14.999, 0.0, 10000.0).clampMin().incremental(0.001);
	public final NumberSetting<Double> accelerationPlateau = new NumberSetting<>("horizontal-acceleration-plateau", "The horizontal speed where acceleration will tend to 0", 14.999, 0.01, 10000.0).clampMin().incremental(0.001);
	public final NumberSetting<Double> accelerationStep = new NumberSetting<>("horizontal-acceleration-step", "How fast horizontal speed ramps up. Only change this if you know what you are doing", 0.3, 0.01, 5.0).clampMin().clampMax().incremental(0.01);
	public final NumberSetting<Double> verticalStartSpeed = new NumberSetting<>("minimum-vertical-speed", "The speed you start at when moving vertically, (before acceleration starts)", 5.999, 0.0, 10000.0).clampMin().incremental(0.001);
	public final NumberSetting<Double> verticalSpeed = new NumberSetting<>("maximum-vertical-speed", "The fastest vertical speed will go (blocks per tick)", 5.999, 0.0, 10000.0).clampMin().incremental(0.001);
	public final NumberSetting<Double> verticalAccelerationPlateau = new NumberSetting<>("vertical-acceleration-plateau", "The vertical speed where acceleration will tend to 0", 5.999, 0.01, 10000.0).clampMin().incremental(0.001);
	public final NumberSetting<Double> verticalAccelerationStep = new NumberSetting<>("vertical-acceleration-step", "How fast vertical speed ramps up. Only change this if you know what you are doing", 1.0, 0.01, 5.0).clampMin().clampMax().incremental(0.01);
	public final NumberSetting<Double> fallMultiplier = new NumberSetting<>("fall-multiplier", "Multiplier for how fast you fall naturally", 0.0, 0.0, 10000.0).clampMin().incremental(0.01);
	public final BooleanSetting accelerateUpward = new BooleanSetting("accelerate-upward", "Also accelerates upwards. Not recommended if vertical speed goes above 5.999", false);
	public final BooleanSetting autoTakeOff = new BooleanSetting("auto-take-off", "Takes off automatically without needing to double jump", false);
	public final BooleanSetting stopInWater = new BooleanSetting("stop-in-water", "Stops flying when you touch water", false);
	public final BooleanSetting dontGoIntoUnloadedChunks = new BooleanSetting("no-unloaded-chunks", "Stops you from flying into unloaded chunks", false);
	public final BooleanSetting noCrash = new BooleanSetting("no-crash", "Stops you from flying into walls", false);
	public final NumberSetting<Integer> crashLookAhead = new NumberSetting<>("crash-look-ahead", "Distance to look ahead for walls", 3, 1, 15).clampMin().clampMax().incremental(1).setVisibility(noCrash::getValue);
	public final BooleanSetting instaDrop = new BooleanSetting("insta-drop", "Instantly drops you out of flight", false);
	public final BooleanSetting limitMaxHeight = new BooleanSetting("limit-max-height", "Stops you from flying above a set height", true);
	public final NumberSetting<Double> maxHeight = new NumberSetting<>("max-height", "The max height that you will be able to reach", 500.0, -128.0, 500.0).incremental(1).setVisibility(limitMaxHeight::getValue);
	public final BooleanSetting rubberbandSpeedCap = new BooleanSetting("rubberband-speed-cap", "Checks if rubberbanding is happening frequently near this value. If it is, it'll limit your speed for a little while for smoother flight", true);
	public final NumberSetting<Double> rubberbandSpeedCapThreshold = new NumberSetting<>("rubberband-speed-cap-threshold", "The speed you think rubberbands are happening frequently at and to limit your speed to if so", 200.0, 0.0, 400.0).clampMin().incremental(1).setVisibility(rubberbandSpeedCap::getValue);

	// inventory
	public final BooleanSetting replace = new BooleanSetting("elytra-replace", "Replaces a broken elytra with a new one", false);
	public final NumberSetting<Integer> replaceDurability = new NumberSetting<>("replace-durability", "Durability left on the elytra before it's replaced", 2, 0, 432).clampMin().incremental(1).setVisibility(replace::getValue);
	public final EnumSetting<ChestSwapMode> chestSwap = new EnumSetting<>("chest-swap", "Swaps to an elytra when toggling this module", ChestSwapMode.Off);
	public final BooleanSetting autoReplenish = new BooleanSetting("replenish-fireworks", "Moves fireworks into a chosen hotbar slot", false);
	public final NumberSetting<Integer> replenishSlot = new NumberSetting<>("replenish-slot", "Hotbar slot to move fireworks into", 9, 1, 9).clampMin().clampMax().incremental(1).setVisibility(autoReplenish::getValue);

	// autopilot
	public final BooleanSetting autoPilot = new BooleanSetting("auto-pilot", "Moves forward automatically while elytra flying", false);
	public final BooleanSetting useFireworks = new BooleanSetting("use-fireworks", "Uses fireworks automatically at an interval", false).setVisibility(autoPilot::getValue);
	public final NumberSetting<Double> autoPilotFireworkDelay = new NumberSetting<>("firework-delay", "Seconds between automatic firework uses", 8.0, 1.0, 20.0).clampMin().incremental(0.5).setVisibility(() -> autoPilot.getValue() && useFireworks.getValue());
	public final NumberSetting<Double> autoPilotMinimumHeight = new NumberSetting<>("minimum-height", "Minimum height autopilot needs before it flies forward", 120.0, -128.0, 260.0).incremental(1).setVisibility(autoPilot::getValue);

	// autohighway
	public final BooleanSetting autohighway = new BooleanSetting("autohighway", "Locks onto the nearest highway and travels along it with Autonav's navigation, going round anything in the way", false);
	public final EnumSetting<HighwayDirection> highwayDirection = new EnumSetting<>("highway-direction", "Which way to fly along the highway, relative to the world centre (0, 0)", HighwayDirection.AwayFromCentre).setVisibility(autohighway::getValue);

	// overdrive
	public final BooleanSetting overdrive = new BooleanSetting("overdrive", "Applies dark magic to force near-instant acceleration to max speed. Paused while Bypass Mode, Autonav or Autohighway is on", false);

	// autonav
	public final BooleanSetting autonav = new BooleanSetting("autonav", "Input coords or click on a position in Xaero's world map and autonav will take you there!", false);
	public final EnumSetting<MapClickButton> navButton = new EnumSetting<>("click-button", "Mouse button that picks an Autonav destination on Xaero's world map", MapClickButton.Middle).setVisibility(autonav::getValue);
	public final BooleanSetting autonavCloseMap = new BooleanSetting("close-map-on-click", "Closes Xaero's world map after picking a destination", true).setVisibility(autonav::getValue);
	public final BooleanSetting avoidLava = new BooleanSetting("avoid-lava", "Routes around lava", true).setVisibility(autonav::getValue);
	public final BooleanSetting avoidWater = new BooleanSetting("avoid-water", "Routes around water", false).setVisibility(autonav::getValue);
	public final NumberSetting<Double> autonavArrivalRadius = new NumberSetting<>("arrival-radius", "Distance from the destination at which Autonav counts as arrived", 30.0, 1.0, 50.0).clampMin().incremental(1).setVisibility(autonav::getValue);
	public final BooleanSetting prioritiseHighways = new BooleanSetting("prioritise-highways", "Prefers routes that follow highways", false).setVisibility(autonav::getValue);
	public final NumberSetting<Integer> gotoX = new NumberSetting<>("x-coords", "X coord to fly to", 0, -30000000, 30000000).clampMin().clampMax().incremental(1).setVisibility(autonav::getValue);
	public final NumberSetting<Integer> gotoZ = new NumberSetting<>("z-coords", "Z coord to fly to", 0, -30000000, 30000000).clampMin().clampMax().incremental(1).setVisibility(autonav::getValue);

	// visuals
	public final BooleanSetting autoArrangeHud = new BooleanSetting("auto-arrange-HUD", "Arranges the HUD on the screen for you", true);
	public final BooleanSetting speedometer = new BooleanSetting("speedometer", "Shows a speedometer", true);
	public final NumberSetting<Double> speedometerScale = new NumberSetting<>("speedometer-scale", "Size of the speedometer", 2.0, 0.3, 10.0).clampMin().incremental(0.01).setVisibility(speedometer::getValue);
	public final BooleanSetting modeLights = new BooleanSetting("switches", "Shows light switches for the modes", true);
	public final BooleanSetting fuelGauge = new BooleanSetting("fuel-gauge", "Shows a gauge next to the speedometer for elytra durability", true);
	public final NumberSetting<Double> fuelGaugeScale = new NumberSetting<>("fuel-gauge-scale", "Size of the fuel gauge", 1.25, 0.3, 3.0).clampMin().incremental(0.01).setVisibility(fuelGauge::getValue);
	public final BooleanSetting volytraAssistant = new BooleanSetting("volytra-assistant", "A friendly assistant to explain what VolytraFly is doing while you fly", true);
	public final EnumSetting<FutureSightMode> futureSight = new EnumSetting<>("future-sight-mode", "Creates targets showing where a player will be in the next second", FutureSightMode.Off);
	public final BooleanSetting autonavRoute = new BooleanSetting("autonav-route", "Shows autonav's plotted route", true);
	public final BooleanSetting navProgress = new BooleanSetting("autonav-progress", "Shows a loading bar above the Volytra Assistant with how far along the way to the Autonav destination you are, and an estimated time of arrival", true);
	public final BooleanSetting mappingVisual = new BooleanSetting("mapping-mode-visual", "While Mapping Mode is on, outlines the outer edge of the chunks that have loaded", true);
	public final BooleanSetting explorationVisual = new BooleanSetting("exploration-visual", "While Exploration is on, shades every chunk it has mapped on one flat surface beneath the world", true);
	public final BooleanSetting crtOverlay = new BooleanSetting("CRT-overlay", "Keeps a retro CRT look on the visuals", true).setVisibility(this::isVisualsOn);
	public final ColorSetting speedometerColor = new ColorSetting("primary-colour", "Main colour of VolytraFly's visuals", new Color(255, 128, 0, 255)).setVisibility(this::isVisualsOn);
	public final ColorSetting greenColor = new ColorSetting("secondary-colour", "Secondary colour of VolytraFly's visuals", new Color(0, 255, 70, 255)).setVisibility(this::isVisualsOn);

	/** Own ClickGUI category, registered the same way the Volytra Utils port registers "Volytra Utils". */
	private static ModuleCategory category() {
		if (CATEGORY == ModuleCategory.MOVEMENT) CATEGORY = ModuleCategory.getOrRegister("VolytraFly");
		return CATEGORY;
	}

	protected VolytraFlySettings() {
		super("VolytraFly", "Specifically designed to maximise elytrafly capabilities and speed on 6b6t", category());
	}

	protected boolean isVisualsOn() {
		return speedometer.getValue() || fuelGauge.getValue() || modeLights.getValue() || volytraAssistant.getValue()
			|| futureSight.getValue() != FutureSightMode.Off;
	}

	protected void registerAllSettings() {
		sgGeneral.addSubSettings(startSpeed, horizontalSpeed, accelerationPlateau, accelerationStep, verticalStartSpeed, verticalSpeed, verticalAccelerationPlateau, verticalAccelerationStep, fallMultiplier, accelerateUpward, autoTakeOff, stopInWater, dontGoIntoUnloadedChunks, noCrash, crashLookAhead, instaDrop, limitMaxHeight, maxHeight, rubberbandSpeedCap, rubberbandSpeedCapThreshold);
		sgMapping.addSubSettings(mappingMode, mappingRenderRadius, exploration);
		sgBuilding.addSubSettings(buildingMode, buildingModeDistance, buildingModeMinSpeed, schematicTargeting, schematicShulkerSeek);
		sgBypass.addSubSettings(bypassMode);
		sgEndless.addSubSettings(endlessElytra, endlessOnlyWhenHovering);
		sgAvoidance.addSubSettings(playerAvoidance, avoidanceRadius, avoidanceIgnoreFriends, predictiveAvoidance, avoidWitherSkulls, witherSkullRadius, avoidArrows, arrowRadius, avoidBlocks, blockAvoidanceRadius, avoidanceLateral, otherAvoidedEntities, otherEntitiesRadius);
		sgLanding.addSubSettings(antiSlam, antiSlamDistance, antiSlamMinDistance, antiSlamMinSpeed);
		sgInventory.addSubSettings(replace, replaceDurability, chestSwap, autoReplenish, replenishSlot);
		sgAutopilot.addSubSettings(autoPilot, useFireworks, autoPilotFireworkDelay, autoPilotMinimumHeight);
		sgAutohighway.addSubSettings(autohighway, highwayDirection);
		sgAutonav.addSubSettings(autonav, gotoX, gotoZ, navButton, autonavCloseMap, avoidLava, avoidWater, autonavArrivalRadius, prioritiseHighways);
		sgOverdrive.addSubSettings(overdrive);
		sgVisuals.addSubSettings(autoArrangeHud, speedometer, speedometerScale, modeLights, fuelGauge, fuelGaugeScale, volytraAssistant, futureSight, autonavRoute, navProgress, mappingVisual, explorationVisual, crtOverlay, speedometerColor, greenColor);
		sgKeybinds.addSubSettings(mappingModeKeybind, buildingModeKeybind, bypassModeKeybind, endlessElytraKeybind, playerAvoidanceKeybind, antiSlamKeybind, autoPilotKeybind, autohighwayKeybind, overdriveKeybind, autonavKeybind, autonavGoKeybind, cancelKeybind);
		applyDisplayNames();
		this.registerSettings(sgGeneral, sgMapping, sgBuilding, sgBypass, sgEndless, sgAvoidance, sgLanding, sgInventory, sgAutopilot, sgAutohighway, sgAutonav, sgOverdrive, sgVisuals, sgKeybinds);
	}

	/** Readable labels in the ClickGUI. Setting keys (used for saving and commands) are unchanged. */
	private void applyDisplayNames() {
		mappingModeKeybind.setDisplayName("Mapping Mode Key");
		buildingModeKeybind.setDisplayName("Building Mode Key");
		bypassModeKeybind.setDisplayName("Bypass Mode Key");
		endlessElytraKeybind.setDisplayName("Endless Elytra Key");
		playerAvoidanceKeybind.setDisplayName("Player Avoidance Key");
		antiSlamKeybind.setDisplayName("Anti Slam Key");
		autoPilotKeybind.setDisplayName("Autopilot Key");
		autohighwayKeybind.setDisplayName("Autohighway Key");
		overdriveKeybind.setDisplayName("Overdrive Key");
		autonavKeybind.setDisplayName("Autonav Key");
		autonavGoKeybind.setDisplayName("Autonav Go Key");
		cancelKeybind.setDisplayName("Cancel Autonav Key");
		mappingMode.setDisplayName("Mapping Mode");
		mappingRenderRadius.setDisplayName("Render Radius");
		exploration.setDisplayName("Exploration");
		buildingMode.setDisplayName("Building Mode");
		buildingModeDistance.setDisplayName("Distance");
		buildingModeMinSpeed.setDisplayName("Minimum Speed");
		schematicTargeting.setDisplayName("Schematic Targeting");
		schematicShulkerSeek.setDisplayName("Shulker Seek");
		bypassMode.setDisplayName("Bypass Mode");
		endlessElytra.setDisplayName("Endless Elytra");
		endlessOnlyWhenHovering.setDisplayName("Only When Hovering");
		playerAvoidance.setDisplayName("Player Avoidance");
		avoidanceRadius.setDisplayName("Player Radius");
		avoidanceIgnoreFriends.setDisplayName("Ignore Friends");
		predictiveAvoidance.setDisplayName("Predictive Avoidance");
		avoidWitherSkulls.setDisplayName("Avoid Wither Skulls");
		witherSkullRadius.setDisplayName("Wither Skull Radius");
		avoidArrows.setDisplayName("Avoid Arrows");
		arrowRadius.setDisplayName("Arrow Radius");
		avoidBlocks.setDisplayName("Avoid Blocks");
		blockAvoidanceRadius.setDisplayName("Block Radius");
		avoidanceLateral.setDisplayName("Sidestep");
		otherAvoidedEntities.setDisplayName("Other Entities");
		otherEntitiesRadius.setDisplayName("Other Entities Radius");
		antiSlam.setDisplayName("Anti Slam");
		antiSlamDistance.setDisplayName("Start Distance");
		antiSlamMinDistance.setDisplayName("Minimum Distance");
		antiSlamMinSpeed.setDisplayName("Minimum Speed");
		startSpeed.setDisplayName("Minimum Horizontal Speed");
		horizontalSpeed.setDisplayName("Maximum Horizontal Speed");
		accelerationPlateau.setDisplayName("Horizontal Acceleration Plateau");
		accelerationStep.setDisplayName("Horizontal Acceleration Step");
		verticalStartSpeed.setDisplayName("Minimum Vertical Speed");
		verticalSpeed.setDisplayName("Maximum Vertical Speed");
		verticalAccelerationPlateau.setDisplayName("Vertical Acceleration Plateau");
		verticalAccelerationStep.setDisplayName("Vertical Acceleration Step");
		fallMultiplier.setDisplayName("Fall Multiplier");
		accelerateUpward.setDisplayName("Accelerate Upward");
		autoTakeOff.setDisplayName("Auto Take Off");
		stopInWater.setDisplayName("Stop In Water");
		dontGoIntoUnloadedChunks.setDisplayName("No Unloaded Chunks");
		noCrash.setDisplayName("No Crash");
		crashLookAhead.setDisplayName("Crash Look Ahead");
		instaDrop.setDisplayName("Insta Drop");
		limitMaxHeight.setDisplayName("Limit Max Height");
		maxHeight.setDisplayName("Max Height");
		rubberbandSpeedCap.setDisplayName("Rubberband Speed Cap");
		rubberbandSpeedCapThreshold.setDisplayName("Rubberband Speed Cap Threshold");
		replace.setDisplayName("Elytra Replace");
		replaceDurability.setDisplayName("Replace Durability");
		chestSwap.setDisplayName("Chest Swap");
		autoReplenish.setDisplayName("Replenish Fireworks");
		replenishSlot.setDisplayName("Replenish Slot");
		autoPilot.setDisplayName("Autopilot");
		useFireworks.setDisplayName("Use Fireworks");
		autoPilotFireworkDelay.setDisplayName("Firework Delay");
		autoPilotMinimumHeight.setDisplayName("Minimum Height");
		autohighway.setDisplayName("Autohighway");
		highwayDirection.setDisplayName("Highway Direction");
		overdrive.setDisplayName("Overdrive");
		autonav.setDisplayName("Autonav");
		navButton.setDisplayName("Click Button");
		autonavCloseMap.setDisplayName("Close Map On Click");
		avoidLava.setDisplayName("Avoid Lava");
		avoidWater.setDisplayName("Avoid Water");
		autonavArrivalRadius.setDisplayName("Arrival Radius");
		prioritiseHighways.setDisplayName("Prioritise Highways");
		gotoX.setDisplayName("X Coordinate");
		gotoZ.setDisplayName("Z Coordinate");
		autoArrangeHud.setDisplayName("Auto Arrange HUD");
		speedometer.setDisplayName("Speedometer");
		speedometerScale.setDisplayName("Speedometer Scale");
		modeLights.setDisplayName("Switches");
		fuelGauge.setDisplayName("Fuel Gauge");
		fuelGaugeScale.setDisplayName("Fuel Gauge Scale");
		volytraAssistant.setDisplayName("Volytra Assistant");
		futureSight.setDisplayName("Future Sight");
		autonavRoute.setDisplayName("Autonav Route");
		navProgress.setDisplayName("Autonav Progress");
		mappingVisual.setDisplayName("Mapping Mode Visual");
		explorationVisual.setDisplayName("Exploration Visual");
		crtOverlay.setDisplayName("CRT Overlay");
		speedometerColor.setDisplayName("Primary Colour");
		greenColor.setDisplayName("Secondary Colour");
	}
}
