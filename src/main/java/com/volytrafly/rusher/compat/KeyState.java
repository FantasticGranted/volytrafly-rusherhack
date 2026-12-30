/*
 * Ported from VolytraFly-Addon by Volizray (CC0 1.0).
 */
package com.volytrafly.rusher.compat;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import static org.rusherhack.client.api.Globals.mc;

/** "is this key held", keeps the input API in one place (1.21.11 uses GLFW) */
public final class KeyState {
	private KeyState() {}

	public static boolean isDown(int key) {
		return InputConstants.isKeyDown(mc.getWindow(), key);
	}

	// GLFW works with screens open (Xaero's map), the game's handler as backup
	public static boolean mouseDown(int button) {
		boolean glfw = false;
		try {
			glfw = mc.getWindow() != null && GLFW.glfwGetMouseButton(mc.getWindow().handle(), button) == GLFW.GLFW_PRESS;
		} catch (RuntimeException ignored) {
			// fall back to the handler below
		}
		if (glfw) return true;
		var handler = mc.mouseHandler;
		return button == InputConstants.MOUSE_BUTTON_LEFT ? handler.isLeftPressed()
			: button == InputConstants.MOUSE_BUTTON_RIGHT ? handler.isRightPressed()
			: handler.isMiddlePressed();
	}
}
