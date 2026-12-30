/*
 * Ported from VolytraFly-Addon 0.1.3 by Volizray
 * (https://github.com/Volizray/VolytraFly-Addon), originally a Meteor Client addon.
 * That project is dedicated to the public domain under CC0 1.0.
 */
package com.volytrafly.rusher.hud;

import com.volytrafly.rusher.flight.VolytraFly;
import org.rusherhack.client.api.feature.hud.HudElement;
import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.render.font.IFontRenderer;

import java.awt.Color;

/** Autonav progress bar, neon box like the assistant, sits right above it */
public class AutonavProgressHud extends HudElement {
	private static final String TITLE = "Autonav";
	private static final double SAMPLE_PROGRESS = 0.42;
	private static final double SAMPLE_ETA_SECONDS = 95;
	private static final int[] SAMPLE_DESTINATION = {1200, -3400};
	private static final long LIVE_GRACE_MS = 1500;

	private final CrtState crt = new CrtState();
	private double shownProgress = 0;
	private long lastLiveMs;
	private long lastNanos;

	public AutonavProgressHud() {
		super("VolytraFly Autonav Progress", "A loading bar showing how far along the way Autonav is, with an estimated time of arrival");
	}

	@Override
	public boolean shouldDrawBackground() {
		return false;
	}

	@Override
	public void renderContent(RenderContext context, double mouseX, double mouseY) {
		VolytraFly module = VolytraFly.get();
		boolean live = module != null && module.navProgress.getValue() && module.isAutonavProgressLive() && module.isToggled();
		crt.update(live);
		if (!crt.visible()) {
			if (isToggled() && !live) setToggled(false);
			return;
		}

		long now = System.nanoTime();
		double dt = lastNanos == 0 ? 0.016 : (now - lastNanos) / 1.0e9;
		lastNanos = now;

		double target = live ? module.getAutonavProgress() : SAMPLE_PROGRESS;
		double eta = live ? module.getAutonavEtaSeconds() : SAMPLE_ETA_SECONDS;
		long nowMs = System.currentTimeMillis();
		if (live) lastLiveMs = nowMs;
		if (!live) {
			// new trip starts from an empty bar, but not after a short blip
			if (nowMs - lastLiveMs > LIVE_GRACE_MS) shownProgress = 0;
		} else shownProgress += (target - shownProgress) * Math.min(1.0, Math.max(0, dt) * 6.0);
		double progress = Math.max(0, Math.min(1, shownProgress));

		double width = getWidth();
		double height = getHeight();
		IRenderer2D renderer = getRenderer();
		IFontRenderer font = getFontRenderer();
		Color base = module != null ? module.speedometerColor.getValue() : new Color(255, 128, 0);
		double alpha = crt.alpha();
		int border = HudDraw.withAlpha(HudDraw.argb(base.getRed(), base.getGreen(), base.getBlue(), 230), alpha);
		if (crt.linePhase()) {
			renderer.drawRectangle(0, height / 2, width * crt.lineFraction(), 2, border);
			return;
		}
		renderer.drawRoundedRectangle(1, 1, width - 2, height - 2, 8, 1.5f, 0, border);

		int title = HudDraw.withAlpha(HudDraw.argb(HudDraw.mix(base.getRed(), 0, 0.35), HudDraw.mix(base.getGreen(), 0, 0.35), HudDraw.mix(base.getBlue(), 0, 0.35), 220), alpha);
		int body = HudDraw.withAlpha(HudDraw.argb(HudDraw.mix(base.getRed(), 255, 0.25), HudDraw.mix(base.getGreen(), 255, 0.25), HudDraw.mix(base.getBlue(), 255, 0.25), 255), alpha);
		font.drawString(TITLE, 12, 8, title, false);

		int[] dest = live ? module.getAutonavDestination() : SAMPLE_DESTINATION;
		if (dest != null) {
			double room = width - 24 - font.getStringWidth(TITLE) - 8;
			String coords = "X " + dest[0] + "  Z " + dest[1];
			if (font.getStringWidth(coords) > room) coords = dest[0] + ", " + dest[1];
			if (font.getStringWidth(coords) <= room) {
				font.drawString(coords, width - 12 - font.getStringWidth(coords), 8, body, false);
			}
		}

		double textY = 8 + font.getFontHeight() + 4;
		boolean arrived = live && module.getAutonavProgress() >= 1.0;
		String percent = (int) Math.floor(progress * 100 + 1.0E-6) + "%";
		String etaText = arrived ? "Arrived" : eta < 0 ? "ETA --" : "ETA " + formatDuration(eta);
		font.drawString(percent, 12, textY, body, false);
		font.drawString(etaText, width - 12 - font.getStringWidth(etaText), textY, body, false);

		double barY = textY + font.getFontHeight() + 4;
		double barHeight = 6;
		double barWidth = width - 24;
		int track = HudDraw.withAlpha(HudDraw.argb(HudDraw.mix(base.getRed(), 0, 0.7), HudDraw.mix(base.getGreen(), 0, 0.7), HudDraw.mix(base.getBlue(), 0, 0.7), 170), alpha);
		renderer.drawRectangle(12, barY, barWidth, barHeight, track);
		double fillWidth = barWidth * progress;
		if (fillWidth >= 0.5) {
			renderer.drawRectangle(12, barY, fillWidth, barHeight, border);
			int core = HudDraw.withAlpha(HudDraw.argb(HudDraw.mix(base.getRed(), 255, 0.6), HudDraw.mix(base.getGreen(), 255, 0.6), HudDraw.mix(base.getBlue(), 255, 0.6), 190), alpha);
			renderer.drawRectangle(12, barY + barHeight * 0.2, fillWidth, Math.max(0.5, barHeight * 0.25), core);
		}
		if (module == null || module.crtOverlay.getValue()) HudDraw.scanlines(renderer, width, height, 0.75 * alpha);
		if (module != null && module.autoArrangeHud.getValue()) arrange(module);
	}

	private void arrange(VolytraFly module) {
		SpeedometerHud speedometer = VolytraHuds.speedometer;
		if (speedometer == null || !speedometer.isToggled()) return;
		double inset = SpeedometerHud.DIAL_INSET * (speedometer.getWidth() / SpeedometerHud.BASE_SIZE);
		double support = speedometer.getStartY();
		ModeLightsHud lights = VolytraHuds.lights;
		if (lights != null && lights.isToggled() && module.modeLights.getValue()) support = lights.getStartY();
		VolytraAssistantHud assistant = VolytraHuds.assistant;
		if (assistant != null && assistant.isToggled() && module.volytraAssistant.getValue()) support = assistant.getStartY();
		setStartX(speedometer.getStartX() + inset);
		setStartY(support - getScaledHeight() - 6);
	}

	static String formatDuration(double seconds) {
		long total = Math.max(0, Math.round(seconds));
		if (total < 60) return total + "s";
		if (total < 3600) return (total / 60) + "m " + String.format("%02d", total % 60) + "s";
		return (total / 3600) + "h " + String.format("%02d", (total % 3600) / 60) + "m";
	}

	@Override
	public double getWidth() {
		VolytraFly module = VolytraFly.get();
		double speedometerScale = module != null ? module.speedometerScale.getValue() : 2.0;
		return Math.max(180, SpeedometerHud.DIAL_RADIUS * 2 * speedometerScale);
	}

	@Override
	public double getHeight() {
		return 8 + getFontRenderer().getFontHeight() * 2 + 4 + 4 + 6 + 8;
	}
}
