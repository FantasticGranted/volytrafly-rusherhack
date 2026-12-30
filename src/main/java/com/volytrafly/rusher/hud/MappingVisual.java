/*
 * Ported from VolytraFly-Addon 0.1.3 by Volizray
 * (https://github.com/Volizray/VolytraFly-Addon), originally a Meteor Client addon.
 * That project is dedicated to the public domain under CC0 1.0.
 *
 * The original projects the chunk outlines and shading onto the screen with
 * Meteor's Renderer2D. Here the same chunk sets are drawn on the flat surface at
 * the bottom of the world with RusherHack's 3D renderer.
 */
package com.volytrafly.rusher.hud;

import com.volytrafly.rusher.flight.VolytraFly;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import org.rusherhack.client.api.Globals;
import org.rusherhack.client.api.events.render.EventRender3D;
import org.rusherhack.client.api.render.IRenderer3D;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

/** Mapping Mode visuals (mapping-mode-visual and exploration-visual) */
public final class MappingVisual implements Globals {
	private static final int CORE_ALPHA = 235;
	private static final int SHADE_ALPHA = 44;
	private static final int MAX_SURVEYED_CHUNKS = 4_000_000;
	private static final int SCAN_INTERVAL_TICKS = 4;
	private static final int LOADED_SCAN_INTERVAL_TICKS = 2;

	private final CrtState edgeCrt = new CrtState();
	private ClientLevel trackedWorld;
	private final Set<Long> surveyed = new HashSet<>();
	private final Set<Long> loaded = new HashSet<>();
	private boolean surveyWasOn;
	private int scanTicks, loadedScanTicks;

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}

	private static int keyX(long k) {
		return (int) (k >> 32);
	}

	private static int keyZ(long k) {
		return (int) k;
	}

	public void tick(VolytraFly module) {
		ClientLevel world = mc.level;
		Player self = mc.player;
		if (world != trackedWorld) {
			surveyed.clear();
			loaded.clear();
			trackedWorld = world;
		}
		if (module == null || world == null || self == null) return;

		if (module.isToggled() && module.mappingMode.getValue() && module.mappingVisual.getValue()
			&& ++loadedScanTicks % LOADED_SCAN_INTERVAL_TICKS == 0) {
			int radius = Math.max(0, module.mappingRenderRadius.getValue());
			int cx = (int) Math.floor(self.getX()) >> 4;
			int cz = (int) Math.floor(self.getZ()) >> 4;
			Set<Long> now = new HashSet<>();
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (dx * dx + dz * dz > radius * radius) continue;
					if (world.getChunkSource().hasChunk(cx + dx, cz + dz)) now.add(key(cx + dx, cz + dz));
				}
			}
			loaded.clear();
			loaded.addAll(now);
		}

		if (module.exploration.getValue()) {
			surveyWasOn = true;
		} else {
			if (surveyWasOn) {
				surveyWasOn = false;
				surveyed.clear();
			}
			return;
		}

		if (!module.isToggled() || !module.mappingMode.getValue() || !module.mappingVisual.getValue() || !module.explorationVisual.getValue()) return;
		if (++scanTicks % SCAN_INTERVAL_TICKS != 0) return;
		int radius = Math.max(0, module.mappingRenderRadius.getValue());
		int cx = (int) Math.floor(self.getX()) >> 4;
		int cz = (int) Math.floor(self.getZ()) >> 4;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > radius * radius) continue;
				if (surveyed.size() >= MAX_SURVEYED_CHUNKS) return;
				if (!world.getChunkSource().hasChunk(cx + dx, cz + dz)) continue;
				surveyed.add(key(cx + dx, cz + dz));
			}
		}
	}

	public void render(EventRender3D event, VolytraFly module) {
		Player self = mc.player;
		if (module == null || self == null || mc.level == null) return;
		boolean edgesLive = module.isToggled() && module.mappingMode.getValue() && module.mappingVisual.getValue();
		boolean drawShade = edgesLive && module.exploration.getValue() && module.explorationVisual.getValue() && !surveyed.isEmpty();
		edgeCrt.update(edgesLive);
		boolean drawEdges = edgeCrt.visible();
		if (!drawEdges && !drawShade) return;

		double y = mc.level.getMinY();
		Color setting = module.speedometerColor.getValue();
		int r = setting.getRed(), g = setting.getGreen(), b = setting.getBlue();
		IRenderer3D renderer = event.getRenderer();
		renderer.begin(event.getMatrixStack());
		renderer.setDepthTest(false);
		if (drawShade) {
			int shade = HudDraw.argb(r, g, b, SHADE_ALPHA);
			for (long k : surveyed) {
				double x0 = keyX(k) * 16.0, z0 = keyZ(k) * 16.0;
				renderer.drawQuad(x0, y, z0, x0 + 16, y, z0, x0 + 16, y, z0 + 16, x0, y, z0 + 16, shade);
			}
		}
		if (drawEdges) {
			boolean withSurvey = module.exploration.getValue() && module.explorationVisual.getValue();
			Set<Long> set = withSurvey ? surveyed : loaded;
			int color = HudDraw.argb(r, g, b, (int) Math.round(CORE_ALPHA * edgeCrt.alpha()));
			for (long k : set) {
				int cx = keyX(k), cz = keyZ(k);
				double x0 = cx * 16.0, z0 = cz * 16.0, x1 = x0 + 16, z1 = z0 + 16;
				if (!set.contains(key(cx, cz - 1))) renderer.drawLine(x0, y, z0, x1, y, z0, 2f, color);
				if (!set.contains(key(cx + 1, cz))) renderer.drawLine(x1, y, z0, x1, y, z1, 2f, color);
				if (!set.contains(key(cx, cz + 1))) renderer.drawLine(x1, y, z1, x0, y, z1, 2f, color);
				if (!set.contains(key(cx - 1, cz))) renderer.drawLine(x0, y, z1, x0, y, z0, 2f, color);
			}
		}
		renderer.end();
	}
}
