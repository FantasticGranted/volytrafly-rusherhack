/*
 * Ported from VolytraFly-Addon 0.1.3 by Volizray
 * (https://github.com/Volizray/VolytraFly-Addon), originally a Meteor Client addon.
 * That project is dedicated to the public domain under CC0 1.0.
 *
 * The original projects the route onto the screen and draws neon strips with
 * Meteor's Renderer2D. RusherHack's 3D renderer draws the same route as world
 * lines instead.
 */
package com.volytrafly.rusher.hud;

import com.volytrafly.rusher.flight.AutonavVisualState;
import com.volytrafly.rusher.flight.VolytraFly;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.rusherhack.client.api.Globals;
import org.rusherhack.client.api.events.render.EventRender3D;
import org.rusherhack.client.api.render.IRenderer3D;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Autonav route line */
public final class AutonavRouteVisual implements Globals {
	private static final int CORE_ALPHA = 235;
	private static final double WAITING_MIN_ALPHA = 0.25;
	private static final double WAITING_MAX_ALPHA = 0.6;
	private static final double PULSE_SPEED = 3.0;
	private static final int NO_ROUTE_RED = 255, NO_ROUTE_GREEN = 70, NO_ROUTE_BLUE = 70;

	private final CrtState crt = new CrtState();
	private final CrtState blockCrt = new CrtState();
	private BlockPos shownBlock;
	private final List<Vec3> route = new ArrayList<>();
	private final List<Vec3> fresh = new ArrayList<>();

	public void render(EventRender3D event, VolytraFly module) {
		Player self = mc.player;
		if (module == null || self == null || mc.level == null) return;

		BlockPos targetBlock = module.isToggled() ? module.getSchematicTargetBlock() : null;
		boolean live = module.isToggled() && (module.autonavRoute.getValue() || targetBlock != null) && module.getAutonavRoute(fresh);
		boolean pending = live && !route.isEmpty() && module.isAutonavRoutePending();
		if (live && !pending) {
			route.clear();
			route.addAll(fresh);
		}
		crt.update(live);
		if (!crt.visible()) route.clear();

		if (targetBlock != null) shownBlock = targetBlock;
		blockCrt.update(targetBlock != null);
		if (!blockCrt.visible()) shownBlock = null;

		boolean drawRoute = crt.visible() && route.size() >= 1;
		boolean drawBlock = blockCrt.visible() && shownBlock != null;
		if (!drawRoute && !drawBlock) return;

		Color setting = module.speedometerColor.getValue();
		int r = setting.getRed(), g = setting.getGreen(), b = setting.getBlue();
		IRenderer3D renderer = event.getRenderer();
		renderer.begin(event.getMatrixStack());
		renderer.setDepthTest(false);
		if (drawRoute) {
			double partial = event.getPartialTicks();
			Vec3 start = new Vec3(
				self.xOld + (self.getX() - self.xOld) * partial,
				self.yOld + (self.getY() - self.yOld) * partial + 0.1,
				self.zOld + (self.getZ() - self.zOld) * partial);
			AutonavVisualState state = live ? module.getAutonavVisualState() : AutonavVisualState.FLYING;
			double alphaScale = 1.0;
			if (state != AutonavVisualState.FLYING) {
				double pulse = 0.5 + 0.5 * Math.sin(System.nanoTime() / 1.0e9 * PULSE_SPEED);
				alphaScale = WAITING_MIN_ALPHA + (WAITING_MAX_ALPHA - WAITING_MIN_ALPHA) * pulse;
			}
			int rr = r, gg = g, bb = b;
			if (state == AutonavVisualState.NO_ROUTE) {
				rr = NO_ROUTE_RED;
				gg = NO_ROUTE_GREEN;
				bb = NO_ROUTE_BLUE;
			}
			int color = HudDraw.argb(rr, gg, bb, (int) Math.round(CORE_ALPHA * crt.alpha() * alphaScale));
			Vec3 prev = start;
			for (Vec3 p : route) {
				renderer.drawLine(prev, p, 2.5f, color);
				prev = p;
			}
			// destination ring on the ground plane
			Vec3 dest = route.get(route.size() - 1);
			Vec3 last = null;
			for (int i = 0; i <= 28; i++) {
				double a = 2 * Math.PI * i / 28;
				Vec3 p = dest.add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
				if (last != null) renderer.drawLine(last, p, 2.5f, color);
				last = p;
			}
		}
		if (drawBlock) {
			int color = HudDraw.argb(r, g, b, (int) Math.round(CORE_ALPHA * blockCrt.alpha()));
			renderer.drawBox(shownBlock, 1.0, true, false, color, 0);
		}
		renderer.end();
	}
}
