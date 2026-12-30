/*
 * Inventory helpers standing in for Meteor Client's InvUtils, ported for the
 * RusherHack plugin. Original addon by Volizray (CC0 1.0).
 */
package com.volytrafly.rusher.compat;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.rusherhack.client.api.Globals;
import org.rusherhack.client.api.utils.InventoryUtils;

import java.util.function.Predicate;

/**
 * Slot numbers are player-inventory indices, the same numbering Meteor's
 * {@code FindItemResult.slot()} uses: 0-8 hotbar, 9-35 main inventory, 40 offhand.
 */
public final class Inv implements Globals {
	private Inv() {}

	public record FindItemResult(int slot) {
		public boolean found() {
			return slot >= 0;
		}
	}

	private static int menuToInventory(int menuSlot) {
		if (menuSlot >= 36 && menuSlot <= 44) return menuSlot - 36;
		if (menuSlot == 45) return 40;
		return menuSlot;
	}

	/** Meteor {@code InvUtils.find(predicate)}: main inventory, hotbar and offhand. */
	public static FindItemResult find(Predicate<ItemStack> predicate) {
		if (mc.player == null) return new FindItemResult(-1);
		int menuSlot = InventoryUtils.findItem(predicate, false, true);
		return new FindItemResult(menuSlot < 0 ? -1 : menuToInventory(menuSlot));
	}

	/** Meteor {@code InvUtils.findInHotbar(item)}: hotbar first, then offhand. */
	public static FindItemResult findInHotbar(net.minecraft.world.item.Item item) {
		if (mc.player == null) return new FindItemResult(-1);
		int hotbar = InventoryUtils.findItemHotbar(item);
		if (hotbar >= 0) return new FindItemResult(hotbar);
		if (mc.player.getOffhandItem().is(item)) return new FindItemResult(40);
		return new FindItemResult(-1);
	}

	public static boolean isHotbar(int slot) {
		return slot >= 0 && slot <= 8;
	}

	public static boolean isOffhand(int slot) {
		return slot == 40;
	}

	private static int inventoryToMenu(int slot) {
		if (slot >= 0 && slot <= 8) return slot + 36;
		if (slot == 40) return 45;
		return slot;
	}

	/**
	 * Meteor {@code InvUtils.move().from(slot).toArmor(2)}: swaps the stack in the
		 * inventory slot with the chest armour slot.
	 */
	public static void moveToChestArmor(int inventorySlot) {
		if (mc.player == null || inventorySlot < 0) return;
		int chest = InventoryUtils.getInventorySlot(EquipmentSlot.CHEST);
		int from = inventoryToMenu(inventorySlot);
		if (from == chest) return;
		if (inventorySlot >= 0 && inventorySlot <= 8) {
			InventoryUtils.swapSlots(chest, inventorySlot);
			return;
		}
		// pickup from source, click chest, put whatever was worn back
		InventoryUtils.clickSlot(from, false);
		InventoryUtils.clickSlot(chest, false);
		InventoryUtils.clickSlot(from, false);
	}

	/** Meteor {@code InvUtils.move().from(slot).toHotbar(hotbarIndex)}. */
	public static void moveToHotbar(int inventorySlot, int hotbarIndex) {
		if (mc.player == null || inventorySlot < 0) return;
		InventoryUtils.swapSlots(inventoryToMenu(inventorySlot), hotbarIndex);
	}
}
