# VolytraFly for RusherHack

RusherHack plugin that ports [VolytraFly-Addon](https://github.com/Volizray/VolytraFly-Addon) by Volizray. That addon is a Meteor Client module for maximising elytra flight. It is dedicated to the public domain under [CC0 1.0](LICENSE). This repository keeps that dedication and reimplements the module with RusherHack's plugin, module, setting, and event APIs. The Gradle layout follows [RusherDevelopment/example-plugin](https://github.com/RusherDevelopment/example-plugin). See [NOTICE](NOTICE) for the attribution notes carried over from the addon.

Version 0.1.1 of this plugin was a port of VolytraFly-Addon 0.1.1. Version 0.1.3 brings it up to VolytraFly-Addon 0.1.3, using the addon's `1.21.11` branch (commit `fe793bd`, same 0.1.3 feature set as `main`).

## What changed in 0.1.3

- The flight code is now the addon's own 0.1.3 classes (`FlightPhysics`, `FlightAvoidance`, `FlightDurability`, `FlightRecovery`, `FlightAssistant`, `FlightAutonav`, `FlightAutohighway`, `FlightSchematic`, `FlightSurvey`, `FlightHighway`, `FlightBase`), with Meteor calls replaced by RusherHack ones. The old single-file `VolytraFlyModule` is gone.
- New from 0.1.3: Endless Elytra, Autonav (typed coords, Xaero world map clicks, route planning, arrival), Schematic Targeting and Shulker Seek, Exploration, Autohighway (replaces the 0.1.1 Highway Mode), Overdrive, predictive player avoidance, avoidance of other entity types, and the Future Sight mode setting (Off / On / Ignore friends).
- Removed upstream: the `acceleration-delay` setting (now a fixed one-tick delay) and the old highway intelligence setting.
- New visuals: Autonav progress bar HUD, Autonav route line, Mapping Mode chunk outlines and Exploration shading. The mode switches HUD now shows the ten 0.1.3 modes.
- RusherHack has no button setting, so the Autonav "Go" button is also available as the command `*volytrafly go` (or `*volytrafly go <x> <z>`). The Go keybind is ported as well.

## ClickGUI organisation (0.1.3.1)

The plugin registers one module, `VolytraFly`. In 0.1.3 it was in RusherHack's built-in Movement category. It now has its own ClickGUI category, **VolytraFly**, registered with `ModuleCategory.getOrRegister("VolytraFly")`, the same call the Volytra Utils port uses for its "Volytra Utils" category. The five HUD elements (speedometer, fuel gauge, mode switches, assistant, Autonav progress) are still registered as HUD elements, not modules.

Settings keep their keys, so saved configs and commands still work, but each one now has a readable display name in the ClickGUI (for example `maximum-horizontal-speed` shows as "Maximum Horizontal Speed"). They stay in the same 14 collapsible groups, in the same order: General, Mapping, Building Mode, Bypass Mode, Endless Elytra, Player Avoidance System, Landing, Inventory, Autopilot, Autohighway, Autonav, Overdrive, Visuals, Keybinds. No setting default or flight behaviour changed.

## What was ported

One movement module, `VolytraFly`, registered from `com.volytrafly.rusher.VolytraFlyPlugin`, plus five HUD elements (speedometer, elytra fuel gauge, mode switches, the Volytra assistant, and Autonav progress) and one command. Future Sight, the Autonav route and the mapping visuals are drawn from the same plugin listener during 3D render. The original addon has no custom mixins; this plugin does not add any.

Settings use the same names and groups as the Meteor module (General, Mapping, Building Mode, Bypass Mode, Endless Elytra, Player Avoidance System, Landing, Inventory, Autopilot, Autohighway, Autonav, Overdrive, Visuals, Keybinds). Groups are `NullSetting` parents, which is how the RusherHack API nests settings. Mode keybinds are `BindSetting`s. Toggles listen for key and mouse presses while no screen is open.

Flight behaviour follows the addon:

- Plateau acceleration curve, including the 15-tick rewind after a position correction while gliding.
- Rubberband speed cap.
- Bypass mode, Mapping mode, Building mode, anti-slam, no-crash, unloaded-chunk blocking, water handling, max height and fall multiplier, as in the addon.
- Auto takeoff.
- Insta-drop and the WaitForGround chest swap keep running after the module is turned off. RusherHack only delivers module events while the module is toggled, so those two, plus the visuals, live on a listener the plugin subscribes for the whole session.
- Autonav, Autohighway, schematic targeting, exploration and overdrive use the addon's own logic.
- Player avoidance skips friends (RusherHack's relation manager) and can avoid other entity types.
- Fireworks, elytra replacement and chest swap use inventory clicks through RusherHack's inventory utilities.

## Build

Java 21. From this directory:

```bash
./gradlew build
```

The plugin jar is `build/libs/volytrafly-0.1.3.1.jar`.

### Install

From the [rusherhack-plugins readme](https://github.com/RusherDevelopment/rusherhack-plugins?tab=readme-ov-file#installation), which the example plugin README points to:

1. Plugins only load in RusherHack developer mode. Add the JVM argument `-Drusherhack.enablePlugins=true` to the Minecraft launch.
2. Create the folder `.minecraft/rusherhack/plugins/` if it does not exist.
3. Put `volytrafly-0.1.3.1.jar` in that folder.
4. Start the game. Plugins load on startup. `*reload` reloads regular plugins.

`./gradlew runPlugin` is the template's client launch task. It refuses to start until `lib/rusherhack-loader.jar` is present, and that loader is not part of this repository. The jar above was produced with `./gradlew build`. The client was not launched from here, so flight behaviour, packet timing and HUD drawing were not checked in-game.

### Toolchain

This project builds against Minecraft 1.21.11 and the `rusherhack-api` 1.21.11 snapshot.

| | Example plugin | This port |
| --- | --- | --- |
| Minecraft / `rusherhack-api` | 1.21.4 | 1.21.11-SNAPSHOT |
| Fabric Loom | 1.9-SNAPSHOT | 1.14.10 |
| Gradle | 8.11 | 9.2.0 |
| Parchment | 1.21.4:2025.03.23 | 1.21.11:2025.12.20 |
| Fabric loader | 0.17.2 | 0.17.2 |
| Java | 21 | 21 |

## Not one-to-one

These pieces follow the addon's behaviour as far as the RusherHack API goes, and then stop:

- **Custom Meteor menu.** The addon's custom settings menu, panels, tabs, speed profile widgets and the `meteor-style`, `menu-width` and `recommended-font` settings are Meteor UI code. The same settings are shown in ordinary RusherHack setting groups. The Autonav Go button is replaced by the Go keybind and the `*volytrafly go` command.
- **Autonav route and mapping visuals.** The addon projects these onto the screen with Meteor's 2D renderer and draws neon strips. This port draws the same route and chunk edges as lines, and the surveyed-chunk shading as flat quads, at the bottom of the world with RusherHack's 3D renderer. The CRT glow is not reproduced.
- **CRT phosphor.** Meteor's HUD renderer draws arbitrary triangles, and the original CRT effect is a triangle phosphor sink. The dials are stroked arcs, the scanlines use the rectangle scanline call, and power-on / power-off follows the original timeline.
- **Future Sight projection.** The addon projects a screen-space ring with Meteor `NametagUtils`. This port draws a camera-facing ring in the world with `IRenderer3D` lines and depth test off. The prediction math is the same, including the 0.1.3 rule that only players within 64 blocks get the falling simulation.
- **HUD chrome.** RusherHack's HUD handler draws a background rectangle before `renderContent`, so each element has a panel the Meteor HUD does not.
- **Per-string font scale.** `IFontRenderer.drawString` has no scale argument. Speedometer and fuel size come from the element width and height, multiplied by the module's scale settings.
- **Default scale.** The defaults are the 1080p-equivalent constants: speedometer `2.0`, fuel gauge `1.25`.
- **Auto-arrange.** Elements are moved by their screen positions. Meteor anchors are not available.
- **Flashback.** The addon hides its HUD while the Flashback replay mod is playing. That check is omitted.
- **Chest swap.** Meteor calls its own `ChestSwap` module. The click sequence here is local.
- **Movement event.** This port calls `EventMove.setMotion` where Meteor writes the movement vector, and assumes RusherHack applies that vector the same way. That was not confirmed in a running client.
- **Physical key state.** Whether a movement key is held is read through RusherHack's `IMixinKeyMapping`, falling back to `KeyMapping.isDown()`.

The original icon is at `src/main/resources/assets/volytrafly/icon.png`.
