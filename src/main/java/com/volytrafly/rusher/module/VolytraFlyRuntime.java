/*
 * Flight, autopilot, highway, avoidance, and HUD behaviour ported from
 * VolytraFly-Addon by Volizray (https://github.com/Volizray/VolytraFly-Addon),
 * originally a Meteor Client addon. That project is dedicated to the public
 * domain under CC0 1.0. See the LICENSE and NOTICE files in this repository.
 */

package com.volytrafly.rusher.module;

import com.volytrafly.rusher.flight.VolytraFly;
import com.volytrafly.rusher.hud.AutonavRouteVisual;
import com.volytrafly.rusher.hud.FutureSightVisual;
import com.volytrafly.rusher.hud.MappingVisual;
import org.rusherhack.client.api.Globals;
import org.rusherhack.client.api.events.client.EventUpdate;
import org.rusherhack.client.api.events.player.EventMove;
import org.rusherhack.client.api.events.render.EventRender3D;
import org.rusherhack.core.event.stage.Stage;
import org.rusherhack.core.event.subscribe.Subscribe;

/**
 * Listeners that must keep running after the module is toggled off.
 * Meteor subscribed these on the global event bus from {@code onDeactivate};
 * a toggled-off RusherHack module does not receive events, so they live here.
 * The ground chest-swap and insta-drop logic itself is the ported FlightBase code.
 */
public final class VolytraFlyRuntime implements Globals {
	private final FutureSightVisual futureSight = new FutureSightVisual();
	private final AutonavRouteVisual route = new AutonavRouteVisual();
	private final MappingVisual mapping = new MappingVisual();

	@Subscribe(stage = Stage.PRE)
	private void onMove(EventMove event) {
		VolytraFly module = VolytraFly.get();
		if (module == null) return;
		module.tickGroundListener();
	}

	@Subscribe(stage = Stage.POST)
	private void onTick(EventUpdate event) {
		VolytraFly module = VolytraFly.get();
		futureSight.tick(module);
		mapping.tick(module);
		if (module != null) module.tickInstaDropListener();
	}

	@Subscribe(stage = Stage.POST)
	private void onRender3D(EventRender3D event) {
		VolytraFly module = VolytraFly.get();
		futureSight.render(event, module);
		route.render(event, module);
		mapping.render(event, module);
	}
}
