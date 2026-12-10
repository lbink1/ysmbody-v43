package com.example.ysmbody.menu;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.ClarityCharmItem;
import com.example.ysmbody.entity.HollowBodyEntity;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BodyStatusMenu extends AbstractContainerMenu {
    private final Player player;
    private final SimpleContainer specialContainer;

    public BodyStatusMenu(int containerId, Inventory playerInv) {
        super(YsmBodyMod.BODY_STATUS_MENU.get(), containerId);
        this.player = playerInv.player;
        this.specialContainer = new SimpleContainer(3) {
            @Override
            public void setChanged() {
                super.setChanged();
                saveSpecialSlotToBody();
            }
        };

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                if (!contents.specialSlot().isEmpty()) {
                    this.specialContainer.setItem(0, contents.specialSlot().copy());
                }
                if (!contents.charmSlot().isEmpty()) {
                    this.specialContainer.setItem(1, contents.charmSlot().copy());
                }
                if (!contents.chastitySlot().isEmpty()) {
                    this.specialContainer.setItem(2, contents.chastitySlot().copy());
                }
            }
        }

        // Slot 0: 玩具栏 (x=76, y=68)
        this.addSlot(new Slot(this.specialContainer, 0, 76, 68) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PlayerBodyAttachment curAtt = player.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody() || BodyLogicHandler.isWearingHollowBody(player)) return false;
                return isToyAccessory(stack);
            }

            @Override
            public boolean mayPickup(Player p) {
                PlayerBodyAttachment curAtt = p.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody()) return false;
                return !isSpecialSlotLocked(p, this.getItem());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 1: 符文栏 (x=112, y=68)
        this.addSlot(new Slot(this.specialContainer, 1, 112, 68) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PlayerBodyAttachment curAtt = player.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody() || BodyLogicHandler.isWearingHollowBody(player)) return false;
                return isCharmAccessory(stack);
            }

            @Override
            public boolean mayPickup(Player p) {
                PlayerBodyAttachment curAtt = p.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody()) return false;
                return !isSpecialSlotLocked(p, this.getItem());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 2: 贞操带栏 (x=148, y=68)
        this.addSlot(new Slot(this.specialContainer, 2, 148, 68) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PlayerBodyAttachment curAtt = player.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody() || BodyLogicHandler.isWearingHollowBody(player)) return false;
                return isChastityAccessory(stack);
            }

            @Override
            public boolean mayPickup(Player p) {
                PlayerBodyAttachment curAtt = p.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody()) return false;
                return !isSpecialSlotLocked(p, this.getItem());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player Inventory (3 rows of 9) -> aligned at x=40, y=112 in 240x194 panel
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 40 + col * 18, 112 + row * 18));
            }
        }

        // Player Hotbar (9 slots) -> aligned at x=40, y=170
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 40 + col * 18, 170));
        }
    }

    public static boolean isToyAccessory(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(YsmBodyMod.VIBRATOR_EGG.get())
                || stack.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())
                || stack.is(YsmBodyMod.DILDO.get())
                || stack.is(YsmBodyMod.VIBRATING_DILDO.get()));
    }

    public static boolean isCharmAccessory(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof AphrodisiacCharmItem
                || stack.getItem() instanceof ClarityCharmItem);
    }

    public static boolean isChastityAccessory(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(YsmBodyMod.CHASTITY_LOCK.get())) return true;
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return id.contains("chastity");
    }

    public static boolean hasChastityLockEquipped(Player p) {
        if (p == null) return false;
        var att = p.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        var c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return c != null && !c.chastitySlot().isEmpty() && c.chastitySlot().is(YsmBodyMod.CHASTITY_LOCK.get());
    }

    public static boolean isSpecialAccessory(ItemStack stack) {
        return isToyAccessory(stack) || isCharmAccessory(stack) || isChastityAccessory(stack);
    }

    public static boolean isSpecialSlotLocked(Player p, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(YsmBodyMod.CHASTITY_LOCK.get())) {
            return true; // 只有贞操锁钥匙才能解除贞操锁
        }
        if (hasChastityLockEquipped(p)) {
            return true; // 装备着贞操锁时，另一个特殊栏位的物品无法拆卸
        }
        if (p != null && (BodyLogicHandler.isWearingHollowBody(p)
                || HollowBodyEntity.isBrainwashLeggings(p.getItemBySlot(EquipmentSlot.LEGS)))) {
            return true;
        }
        if (stack.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get()) || stack.is(YsmBodyMod.VIBRATING_DILDO.get())) {
            RemoteEggData data = stack.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            return data != null && data.locked();
        }
        if (stack.getItem() instanceof AphrodisiacCharmItem charm && charm.isForced()) {
            // Forced aphrodisiac charm can only be removed by self if holding Mystic Totem in offhand
            return p == null || !p.getOffhandItem().is(YsmBodyMod.MYSTIC_TOTEM.get()) || !YsmBodyMod.isValidNewTotem(p.getOffhandItem());
        }
        if (p != null && BodyLogicHandler.getBodyLewdnessLevel(p) >= 30 && !BodyLogicHandler.hasHolyWaterUnlock(p)) {
            return true;
        }
        return false;
    }

    public void refreshFromAttachment() {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            ItemStack latest0 = (contents != null) ? contents.specialSlot().copy() : ItemStack.EMPTY;
            ItemStack latest1 = (contents != null) ? contents.charmSlot().copy() : ItemStack.EMPTY;
            ItemStack latest2 = (contents != null) ? contents.chastitySlot().copy() : ItemStack.EMPTY;
            if (!ItemStack.matches(this.specialContainer.getItem(0), latest0)) {
                this.specialContainer.setItem(0, latest0);
            }
            if (!ItemStack.matches(this.specialContainer.getItem(1), latest1)) {
                this.specialContainer.setItem(1, latest1);
            }
            if (!ItemStack.matches(this.specialContainer.getItem(2), latest2)) {
                this.specialContainer.setItem(2, latest2);
            }
        } else {
            for (int i = 0; i < 3; i++) {
                if (!this.specialContainer.getItem(i).isEmpty()) {
                    this.specialContainer.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    private void saveSpecialSlotToBody() {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;
        ItemStack body = att.getEquippedBody();
        BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return;

        ItemStack cur0 = this.specialContainer.getItem(0).copy();
        ItemStack cur1 = this.specialContainer.getItem(1).copy();
        ItemStack cur2 = this.specialContainer.getItem(2).copy();
        if (!ItemStack.matches(contents.specialSlot(), cur0)
                || !ItemStack.matches(contents.charmSlot(), cur1)
                || !ItemStack.matches(contents.chastitySlot(), cur2)) {
            ItemStack updatedBody = body.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(),
                    contents.withSpecialSlot(cur0).withCharmSlot(cur1).withChastitySlot(cur2));
            att.setEquippedBody(updatedBody);
            if (player instanceof ServerPlayer serverPlayer) {
                BodyLogicHandler.syncPlayerState(serverPlayer);
            }
        }
    }

    @Override
    public void removed(Player player) {
        saveSpecialSlotToBody();
        super.removed(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            itemstack = slotStack.copy();
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            if (index >= 0 && index <= 2) {
                if (isSpecialSlotLocked(player, slotStack)) {
                    return ItemStack.EMPTY;
                }
                if (!this.moveItemStackTo(slotStack, 3, 39, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!att.hasBody()) {
                    return ItemStack.EMPTY;
                }
                if (isToyAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 0, 1, false)) return ItemStack.EMPTY;
                } else if (isCharmAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 1, 2, false)) return ItemStack.EMPTY;
                } else if (isChastityAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 2, 3, false)) return ItemStack.EMPTY;
                } else {
                    return ItemStack.EMPTY;
                }
            }

            if (slotStack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return itemstack;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (slotId >= 0 && slotId <= 2) {
            if (!att.hasBody()) {
                return;
            }
            ItemStack currentSlot = this.specialContainer.getItem(slotId);
            if (isSpecialSlotLocked(player, currentSlot)) {
                return;
            }
            if (clickType == ClickType.SWAP) {
                ItemStack swapTarget = (button == 40) ? player.getOffhandItem() : player.getInventory().getItem(button);
                if (!swapTarget.isEmpty()) {
                    boolean allowed = (slotId == 0 && isToyAccessory(swapTarget))
                            || (slotId == 1 && isCharmAccessory(swapTarget))
                            || (slotId == 2 && isChastityAccessory(swapTarget));
                    if (!allowed) return;
                }
            }
        }
        if (!att.hasBody() && slotId >= 3 && slotId <= 29) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        if (slot.index >= 0 && slot.index <= 2) {
            if (!player.getData(YsmBodyMod.PLAYER_BODY).hasBody() || isSpecialSlotLocked(player, slot.getItem())) {
                return false;
            }
        }
        return super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
