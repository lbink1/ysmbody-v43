package com.example.ysmbody.menu;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.ChastityLockData;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.RemoteEggData;
import com.example.ysmbody.item.AphrodisiacCharmItem;
import com.example.ysmbody.item.ChastityLockItem;
import com.example.ysmbody.item.ClarityCharmItem;
import com.example.ysmbody.item.NippleBellClampsItem;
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
    private final SimpleContainer creativeBodyContainer;
    private boolean syncingCreativeBody = false;
    private boolean syncingSpecialSlots = false;

    public BodyStatusMenu(int containerId, Inventory playerInv) {
        super(YsmBodyMod.BODY_STATUS_MENU.get(), containerId);
        this.player = playerInv.player;
        this.specialContainer = new SimpleContainer(4) {
            @Override
            public void setChanged() {
                super.setChanged();
                saveSpecialSlotToBody();
            }
        };
        this.creativeBodyContainer = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                saveCreativeBodySlot();
            }
        };

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            this.syncingSpecialSlots = true;
            this.syncingCreativeBody = true;
            try {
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
                    if (!contents.nippleSlot().isEmpty()) {
                        this.specialContainer.setItem(3, contents.nippleSlot().copy());
                    }
                }
                if (player.getAbilities().instabuild) {
                    this.creativeBodyContainer.setItem(0, att.getEquippedBody().copy());
                }
            } finally {
                this.syncingSpecialSlots = false;
                this.syncingCreativeBody = false;
            }
        }

        // Slot 0: 玩具栏 (x=52, y=68) — 只要穿戴贞操带，无论是否上锁都无法取出玩具
        this.addSlot(new Slot(this.specialContainer, 0, 52, 68) {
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
                if (hasChastityEquipped(p)) return false;
                return !isSpecialSlotLocked(p, this.getItem());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 1: 符文栏 (x=92, y=68)
        this.addSlot(new Slot(this.specialContainer, 1, 92, 68) {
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

        // Slot 2: 贞操带栏 (x=132, y=68) — 未上锁可主动穿脱，锁上后不可主动穿脱
        this.addSlot(new Slot(this.specialContainer, 2, 132, 68) {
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
                return !isChastityLocked(this.getItem());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 3: 乳夹栏 (x=172, y=68) — 穿戴乳夹铃铛 / 震动乳夹铃铛（不受贞操带锁定，受遥控锁限制）
        this.addSlot(new Slot(this.specialContainer, 3, 172, 68) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PlayerBodyAttachment curAtt = player.getData(YsmBodyMod.PLAYER_BODY);
                if (!curAtt.hasBody() || BodyLogicHandler.isWearingHollowBody(player)) return false;
                return isNippleAccessory(stack);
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

        // Slot 4: 创造模式专属身体栏位 (x=21, y=25, 仅创造模式可交互)
        this.addSlot(new Slot(this.creativeBodyContainer, 0, 21, 25) {
            @Override
            public boolean isActive() {
                return player.getAbilities().instabuild;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return player.getAbilities().instabuild && !stack.isEmpty() && stack.is(YsmBodyMod.BODY_SHELL.get());
            }

            @Override
            public boolean mayPickup(Player p) {
                return p.getAbilities().instabuild;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player Inventory (3 rows of 9) -> slots 5..31
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 40 + col * 18, 112 + row * 18));
            }
        }

        // Player Hotbar (9 slots) -> slots 32..40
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

    public static boolean isNippleAccessory(ItemStack stack) {
        return stack != null && !stack.isEmpty() && (stack.getItem() instanceof NippleBellClampsItem
                || stack.is(YsmBodyMod.NIPPLE_BELL_CLAMPS.get())
                || stack.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get()));
    }

    public static boolean isChastityLocked(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(YsmBodyMod.CHASTITY_LOCK.get())) {
            ChastityLockData d = ChastityLockItem.getData(stack);
            return d.locked();
        }
        return false;
    }

    public static boolean hasChastityEquipped(Player p) {
        if (p == null) return false;
        var att = p.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        var c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return c != null && isChastityAccessory(c.chastitySlot());
    }

    public static boolean hasChastityLockEquipped(Player p) {
        if (p == null) return false;
        var att = p.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return false;
        var c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
        return c != null && !c.chastitySlot().isEmpty() && isChastityLocked(c.chastitySlot());
    }

    public static boolean isSpecialAccessory(ItemStack stack) {
        return isToyAccessory(stack) || isCharmAccessory(stack) || isChastityAccessory(stack) || isNippleAccessory(stack);
    }

    public static boolean isSpecialSlotLocked(Player p, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isChastityAccessory(stack)) {
            return isChastityLocked(stack);
        }
        if (isToyAccessory(stack) && hasChastityEquipped(p)) {
            return true; // 无论是否锁上贞操带都无法将体内的小玩具取出
        }
        if (p != null && (BodyLogicHandler.isWearingHollowBody(p)
                || (!isNippleAccessory(stack) && HollowBodyEntity.isBrainwashLeggings(p.getItemBySlot(EquipmentSlot.LEGS))))) {
            return true;
        }
        if (stack.is(YsmBodyMod.REMOTE_VIBRATOR_EGG.get())
                || stack.is(YsmBodyMod.VIBRATING_DILDO.get())
                || stack.is(YsmBodyMod.VIBRATING_NIPPLE_BELL_CLAMPS.get())) {
            RemoteEggData data = stack.get(YsmBodyMod.REMOTE_EGG_DATA.get());
            return data != null && data.locked();
        }
        if (stack.getItem() instanceof AphrodisiacCharmItem charm && charm.isForced()) {
            return p == null || !p.getOffhandItem().is(YsmBodyMod.MYSTIC_TOTEM.get()) || !YsmBodyMod.isValidNewTotem(p.getOffhandItem());
        }

        return false;
    }

    private void saveCreativeBodySlot() {
        if (syncingCreativeBody || !player.getAbilities().instabuild) return;
        syncingCreativeBody = true;
        try {
            ItemStack slotBody = this.creativeBodyContainer.getItem(0);
            if (player instanceof ServerPlayer sp) {
                PlayerBodyAttachment att = sp.getData(YsmBodyMod.PLAYER_BODY);
                if (slotBody.isEmpty() && att.hasBody()) {
                    BodyLogicHandler.detachBodyToWorldEntity(sp, sp.position());
                } else if (!slotBody.isEmpty() && !att.hasBody()) {
                    BodyLogicHandler.enterBody(sp, slotBody);
                } else if (!slotBody.isEmpty() && att.hasBody() && !ItemStack.matches(slotBody, att.getEquippedBody())) {
                    BodyLogicHandler.detachBodyToWorldEntity(sp, sp.position());
                    if (!sp.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
                        BodyLogicHandler.enterBody(sp, slotBody);
                    }
                }
            }
        } finally {
            syncingCreativeBody = false;
        }
    }

    public void refreshFromAttachment() {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        syncingSpecialSlots = true;
        try {
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                ItemStack latest0 = (contents != null) ? contents.specialSlot().copy() : ItemStack.EMPTY;
                ItemStack latest1 = (contents != null) ? contents.charmSlot().copy() : ItemStack.EMPTY;
                ItemStack latest2 = (contents != null) ? contents.chastitySlot().copy() : ItemStack.EMPTY;
                ItemStack latest3 = (contents != null) ? contents.nippleSlot().copy() : ItemStack.EMPTY;
                if (!ItemStack.matches(this.specialContainer.getItem(0), latest0)) {
                    this.specialContainer.setItem(0, latest0);
                }
                if (!ItemStack.matches(this.specialContainer.getItem(1), latest1)) {
                    this.specialContainer.setItem(1, latest1);
                }
                if (!ItemStack.matches(this.specialContainer.getItem(2), latest2)) {
                    this.specialContainer.setItem(2, latest2);
                }
                if (!ItemStack.matches(this.specialContainer.getItem(3), latest3)) {
                    this.specialContainer.setItem(3, latest3);
                }
                if (player.getAbilities().instabuild && !ItemStack.matches(this.creativeBodyContainer.getItem(0), att.getEquippedBody())) {
                    syncingCreativeBody = true;
                    try {
                        this.creativeBodyContainer.setItem(0, att.getEquippedBody().copy());
                    } finally {
                        syncingCreativeBody = false;
                    }
                }
            } else {
                for (int i = 0; i < 4; i++) {
                    if (!this.specialContainer.getItem(i).isEmpty()) {
                        this.specialContainer.setItem(i, ItemStack.EMPTY);
                    }
                }
                if (!this.creativeBodyContainer.getItem(0).isEmpty()) {
                    syncingCreativeBody = true;
                    try {
                        this.creativeBodyContainer.setItem(0, ItemStack.EMPTY);
                    } finally {
                        syncingCreativeBody = false;
                    }
                }
            }
        } finally {
            syncingSpecialSlots = false;
        }
    }

    private void saveSpecialSlotToBody() {
        if (syncingSpecialSlots) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;
        ItemStack body = att.getEquippedBody();
        BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) return;

        ItemStack cur0 = this.specialContainer.getItem(0).copy();
        ItemStack cur1 = this.specialContainer.getItem(1).copy();
        ItemStack cur2 = this.specialContainer.getItem(2).copy();
        ItemStack cur3 = this.specialContainer.getItem(3).copy();
        if (!ItemStack.matches(contents.specialSlot(), cur0)
                || !ItemStack.matches(contents.charmSlot(), cur1)
                || !ItemStack.matches(contents.chastitySlot(), cur2)
                || !ItemStack.matches(contents.nippleSlot(), cur3)) {
            ItemStack updatedBody = body.copy();
            updatedBody.set(YsmBodyMod.BODY_CONTENTS.get(),
                    contents.withSpecialSlot(cur0).withCharmSlot(cur1).withChastitySlot(cur2).withNippleSlot(cur3));
            att.setEquippedBody(updatedBody);
            if (!ItemStack.matches(contents.specialSlot(), cur0)) {
                att.setLiveDildoChance(-1);
            }
            if (!ItemStack.matches(contents.nippleSlot(), cur3)) {
                att.setLiveBellChance(-1);
            }
            if (!ItemStack.matches(contents.chastitySlot(), cur2)) {
                att.setStoredClimaxTicks(cur2.is(YsmBodyMod.CHASTITY_LOCK.get())
                        ? ChastityLockItem.getData(cur2).storedClimaxTicks() : 0);
            }
            if (player instanceof ServerPlayer serverPlayer) {
                BodyLogicHandler.syncPlayerState(serverPlayer);
                BodyLogicHandler.syncPostTrainState(serverPlayer);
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
            if (index >= 0 && index <= 3) {
                if (isSpecialSlotLocked(player, slotStack)) {
                    return ItemStack.EMPTY;
                }
                if (!this.moveItemStackTo(slotStack, 5, 41, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index == 4) {
                if (!player.getAbilities().instabuild) return ItemStack.EMPTY;
                if (!this.moveItemStackTo(slotStack, 5, 41, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (player.getAbilities().instabuild && slotStack.is(YsmBodyMod.BODY_SHELL.get())) {
                    if (!this.moveItemStackTo(slotStack, 4, 5, false)) return ItemStack.EMPTY;
                }
                if (!att.hasBody() || BodyLogicHandler.isWearingHollowBody(player)) {
                    return ItemStack.EMPTY;
                }
                if (isToyAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 0, 1, false)) return ItemStack.EMPTY;
                } else if (isCharmAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 1, 2, false)) return ItemStack.EMPTY;
                } else if (isChastityAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 2, 3, false)) return ItemStack.EMPTY;
                } else if (isNippleAccessory(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, 3, 4, false)) return ItemStack.EMPTY;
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
        if (slotId >= 0 && slotId <= 3) {
            if (!att.hasBody() || BodyLogicHandler.isWearingHollowBody(player)) {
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
                            || (slotId == 2 && isChastityAccessory(swapTarget))
                            || (slotId == 3 && isNippleAccessory(swapTarget));
                    if (!allowed) return;
                }
            }
        }
        if (!att.hasBody() && slotId >= 5 && slotId <= 31) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        if (slot.index >= 0 && slot.index <= 3) {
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
