package com.example.ysmbody.menu;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.block.LoveJuiceCollectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

public class LoveJuiceCollectorMenu extends AbstractContainerMenu {
    private final BlockPos blockPos;
    @org.jetbrains.annotations.Nullable
    private final LoveJuiceCollectorBlockEntity blockEntity;
    private final Container container;
    private final ContainerData data;

    public LoveJuiceCollectorMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv,
                extraData != null ? playerInv.player.level().getBlockEntity(extraData.readBlockPos()) : null,
                new SimpleContainerData(4));
    }

    public LoveJuiceCollectorMenu(int containerId, Inventory playerInv, @org.jetbrains.annotations.Nullable BlockEntity be, ContainerData data) {
        super(YsmBodyMod.LOVE_JUICE_COLLECTOR_MENU.get(), containerId);
        this.blockEntity = (be instanceof LoveJuiceCollectorBlockEntity collector) ? collector : null;
        this.blockPos = be != null ? be.getBlockPos() : BlockPos.ZERO;
        this.data = data;

        if (this.blockEntity != null) {
            this.container = new Container() {
                @Override
                public int getContainerSize() { return 2; }
                @Override
                public boolean isEmpty() {
                    return blockEntity.getItems().get(0).isEmpty() && blockEntity.getItems().get(1).isEmpty();
                }
                @Override
                public ItemStack getItem(int slot) { return blockEntity.getItems().get(slot); }
                @Override
                public ItemStack removeItem(int slot, int amount) {
                    ItemStack stack = blockEntity.getItems().get(slot);
                    if (stack.isEmpty()) return ItemStack.EMPTY;
                    ItemStack split = stack.split(amount);
                    setChanged();
                    return split;
                }
                @Override
                public ItemStack removeItemNoUpdate(int slot) {
                    ItemStack old = blockEntity.getItems().get(slot);
                    blockEntity.getItems().set(slot, ItemStack.EMPTY);
                    return old;
                }
                @Override
                public void setItem(int slot, ItemStack stack) {
                    blockEntity.getItems().set(slot, stack);
                    setChanged();
                }
                @Override
                public void setChanged() {
                    blockEntity.setChanged();
                }
                @Override
                public boolean stillValid(Player player) {
                    return player.distanceToSqr(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) <= 64.0;
                }
                @Override
                public void clearContent() {
                    blockEntity.getItems().clear();
                    setChanged();
                }
            };
        } else {
            this.container = new SimpleContainer(2);
        }

        // Slot 0: Glass bottle input
        this.addSlot(new Slot(this.container, 0, 56, 56) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.GLASS_BOTTLE);
            }
        });

        // Slot 1: Bottled love juice output
        this.addSlot(new Slot(this.container, 1, 128, 56) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 20 + col * 18, 108 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 20 + col * 18, 166));
        }

        this.addDataSlots(this.data);
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    @org.jetbrains.annotations.Nullable
    public LoveJuiceCollectorBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public int getFluidAmount() {
        return data.get(0);
    }

    public boolean isCollectEnabled() {
        return data.get(1) != 0;
    }

    public int getBottleProgress() {
        return data.get(2);
    }

    public boolean isMixed() {
        return data.get(3) != 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            copy = raw.copy();
            if (index == 0 || index == 1) {
                if (!this.moveItemStackTo(raw, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (raw.is(Items.GLASS_BOTTLE)) {
                    if (!this.moveItemStackTo(raw, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (raw.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }
}
