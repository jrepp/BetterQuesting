package betterquesting.compat;

import betterquesting.compat.mc.ItemStack;

/**
 * Slots of live stacks: current item ids, with damage only for items that wear out. Stacks returned by
 * {@link #getStackInSlot} are copies, changes go through the other methods.
 */
public interface InventoryPlayer
{
    int getSizeInventory();
    ItemStack getStackInSlot(int slot);
    /** Takes up to this many items out of the slot and returns them. */
    ItemStack decrStackSize(int slot, int count);
    void setInventorySlotContents(int slot, ItemStack stack);
    /** Moves as much of the stack as fits into the inventory, shrinking it by that amount. */
    void addItemStackToInventory(ItemStack stack);
}
