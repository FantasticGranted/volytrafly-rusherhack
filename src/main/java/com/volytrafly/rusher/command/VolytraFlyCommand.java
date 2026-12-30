/*
 * RusherHack has no button setting, so the addon's Autonav "Go" button is also
 * offered as a command. The Go keybind is ported as well.
 */
package com.volytrafly.rusher.command;

import com.volytrafly.rusher.flight.VolytraFly;
import org.rusherhack.client.api.feature.command.Command;
import org.rusherhack.core.command.annotations.CommandExecutor;

import java.util.Optional;

public class VolytraFlyCommand extends Command {
	public VolytraFlyCommand() {
		super("volytrafly", "VolytraFly Autonav: fly to the coords set in the Autonav settings, or to given coords");
	}

	/** Same as the addon's Go button. */
	@CommandExecutor
	@CommandExecutor.Argument({"go"})
	private String go(String literal) {
		VolytraFly module = VolytraFly.get();
		if (module == null) return "VolytraFly is not loaded.";
		module.goToTypedCoords();
		return null;
	}

	@CommandExecutor
	@CommandExecutor.Argument({"go", "x", "z"})
	private String goTo(String literal, int x, int z) {
		VolytraFly module = VolytraFly.get();
		if (module == null) return "VolytraFly is not loaded.";
		module.gotoX.setValue(x);
		module.gotoZ.setValue(z);
		module.goToTypedCoords();
		return null;
	}
}
