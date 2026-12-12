package com.example.ysmbody.block;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.item.LoveJuiceBottleItem;
import com.example.ysmbody.menu.LoveJuiceCollectorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class LoveJuiceCollectorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MAX_FLUID_ML = 1500;
    public static final int BOTTLE_COST_ML = 300;
    public static final int BOTTLE_TIME_TICKS = 60;

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int fluidAmount = 0;
    private boolean collectEnabled = true;
    private int bottleProgress = 0;
    private boolean highPurity = false;

    private final List<String> sourceKeys = new ArrayList<>();
    private final List<String> sourceNames = new ArrayList<>();

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> fluidAmount;
                case 1 -> collectEnabled ? 1 : 0;
                case 2 -> bottleProgress;
                case 3 -> sourceNames.size() > 1 ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> fluidAmount = Math.max(0, Math.min(MAX_FLUID_ML, value));
                case 1 -> collectEnabled = (value != 0);
                case 2 -> bottleProgress = Math.max(0, Math.min(BOTTLE_TIME_TICKS, value));
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public LoveJuiceCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(YsmBodyMod.LOVE_JUICE_COLLECTOR_BE.get(), pos, state);
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    public Container getDropContainer() {
        SimpleContainer c = new SimpleContainer(2);
        c.setItem(0, items.get(0).copy());
        c.setItem(1, items.get(1).copy());
        return c;
    }

    public int getFluidAmount() {
        return fluidAmount;
    }

    public boolean isCollectEnabled() {
        return collectEnabled;
    }

    public void setCollectEnabled(boolean enabled) {
        this.collectEnabled = enabled;
        syncToClients();
    }

    public boolean isMixed() {
        return sourceNames.size() > 1;
    }

    public String getCurrentLiquidDisplayName() {
        if (fluidAmount <= 0 || sourceNames.isEmpty()) {
            return "空";
        }
        if (sourceNames.size() == 1) {
            return sourceNames.get(0) + (this.highPurity ? "的浓厚淫水" : "的普通淫水");
        }
        return String.join("与", sourceNames) + "的混合淫水";
    }

    public void emptyFluid() {
        this.fluidAmount = 0;
        this.sourceKeys.clear();
        this.sourceNames.clear();
        this.bottleProgress = 0;
        this.highPurity = false;
        syncToClients();
    }

    public void emptyHalfFluid() {
        if (this.fluidAmount <= 0) return;
        this.fluidAmount = this.fluidAmount / 2;
        if (this.fluidAmount <= 0) {
            this.fluidAmount = 0;
            this.sourceKeys.clear();
            this.sourceNames.clear();
            this.bottleProgress = 0;
            this.highPurity = false;
        }
        syncToClients();
    }

    public void receiveClimaxFluid(int climaxLevel, String bodyKey, String ownerName) {
        receiveClimaxFluid(climaxLevel, bodyKey, ownerName, false);
    }

    public void receiveClimaxFluid(int climaxLevel, String bodyKey, String ownerName, boolean isHighPurity) {
        if (!collectEnabled) return;
        if (fluidAmount >= MAX_FLUID_ML) return;
        int addMl = (climaxLevel >= 2) ? 50 : 30;
        String safeName = (ownerName == null || ownerName.isBlank()) ? "未知" : ownerName;
        String safeKey = (bodyKey == null || bodyKey.isBlank()) ? ("name:" + safeName) : bodyKey;

        if (fluidAmount <= 0) {
            this.highPurity = isHighPurity;
        } else if (!isHighPurity) {
            this.highPurity = false;
        }

        if (!sourceKeys.contains(safeKey)) {
            sourceKeys.add(safeKey);
            sourceNames.add(safeName);
            if (sourceNames.size() > 1) {
                this.highPurity = false;
            }
        }

        this.fluidAmount = Math.min(MAX_FLUID_ML, this.fluidAmount + addMl);
        syncToClients();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LoveJuiceCollectorBlockEntity be) {
        if (!(level instanceof ServerLevel srvLevel)) return;

        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        if (be.collectEnabled
                && aboveState.getBlock() instanceof BodyPodBlock podBlock
                && podBlock.getPodType() == BodyPodBlock.PodType.BRAINWASH
                && aboveState.getValue(BodyPodBlock.HALF) == DoubleBlockHalf.LOWER) {
            BlockPos basePos = BodyPodBlock.getBasePos(abovePos, aboveState);
            if (level.getBlockEntity(basePos) instanceof BodyPodBlockEntity podBe
                    && podBe.isTrainingActive()
                    && podBe.getSeatedPlayer() == null
                    && !podBe.getStoredBody().isEmpty()) {
                int dur = Math.max(100, podBe.getWaveDuration());
                int buildupEnd = (int) ((dur - 40) * 0.72f);
                if (podBe.getWavePhase() == 1 && podBe.getWaveTimer() == buildupEnd) {
                    ItemStack stored = podBe.getStoredBody();
                    BodyContents c = stored.get(YsmBodyMod.BODY_CONTENTS.get());
                    String bKey = (c != null && !c.bodyUuid().isBlank()) ? ("uuid:" + c.bodyUuid()) : "stored_body";
                    String oName = (c != null && !c.getEffectiveOverheadName().isBlank()) ? c.getEffectiveOverheadName() : "无名身体";
                    boolean level2 = podBe.getPunishmentLevel() >= 2 || podBe.getTrainingProgress() > 0.5f;
                    boolean isHighPurity = (c != null && c.lewdnessLevel() >= 24);
                    be.receiveClimaxFluid(level2 ? 2 : 1, bKey, oName, isHighPurity);
                }
            }
        }

        ItemStack input = be.items.get(0);
        ItemStack output = be.items.get(1);
        boolean canBottle = be.fluidAmount >= BOTTLE_COST_ML
                && !input.isEmpty()
                && input.is(Items.GLASS_BOTTLE);

        ItemStack candidateResult = canBottle ? be.createBottledItem() : ItemStack.EMPTY;
        if (canBottle && !candidateResult.isEmpty() && canAcceptOutput(output, candidateResult)) {
            be.bottleProgress++;
            if (be.bottleProgress >= BOTTLE_TIME_TICKS) {
                be.bottleProgress = 0;
                input.shrink(1);
                if (output.isEmpty()) {
                    be.items.set(1, candidateResult);
                } else {
                    output.grow(1);
                }
                be.fluidAmount -= BOTTLE_COST_ML;
                if (be.fluidAmount <= 0) {
                    be.fluidAmount = 0;
                    be.sourceKeys.clear();
                    be.sourceNames.clear();
                    be.highPurity = false;
                }
                srvLevel.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.85F, 1.05F);
                be.syncToClients();
            } else if (be.bottleProgress % 10 == 0) {
                be.setChanged();
            }
        } else if (be.bottleProgress != 0) {
            be.bottleProgress = 0;
            be.setChanged();
        }
    }

    private static boolean canAcceptOutput(ItemStack currentOut, ItemStack result) {
        if (currentOut.isEmpty()) return true;
        if (!ItemStack.isSameItemSameComponents(currentOut, result)) return false;
        return currentOut.getCount() + result.getCount() <= currentOut.getMaxStackSize();
    }

    private ItemStack createBottledItem() {
        boolean makeThick = this.highPurity && sourceNames.size() == 1;
        ItemStack stack = new ItemStack(makeThick
                ? YsmBodyMod.THICK_LOVE_JUICE_BOTTLE.get()
                : YsmBodyMod.LOVE_JUICE_BOTTLE.get());
        if (!sourceNames.isEmpty()) {
            stack.set(YsmBodyMod.LOVE_JUICE_OWNER.get(), String.join(LoveJuiceBottleItem.MIXED_SEP, sourceNames));
        } else {
            stack.set(YsmBodyMod.LOVE_JUICE_OWNER.get(), "");
        }
        if (!makeThick && sourceNames.size() != 1) {
            stack.set(YsmBodyMod.MIXED_JUICE.get(), true);
        }
        return stack;
    }

    public static String resolvePlayerBodyKey(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (c != null) {
                if (c.hollowBody()) {
                    return "hollow:" + player.getUUID();
                }
                if (c.bodyUuid() != null && !c.bodyUuid().isBlank()) {
                    return "uuid:" + c.bodyUuid();
                }
            }
        }
        return "player:" + player.getUUID();
    }

    public static String resolvePlayerBodyOwnerName(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents c = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (c != null) {
                if (c.hollowBody()) {
                    return "空体怪（" + player.getGameProfile().getName() + "）";
                }
                String name = c.getEffectiveOverheadName();
                if (name != null && !name.isBlank()) {
                    return name;
                }
            }
        }
        return player.getGameProfile().getName();
    }

    public void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        tag.putInt("FluidAmount", fluidAmount);
        tag.putBoolean("CollectEnabled", collectEnabled);
        tag.putInt("BottleProgress", bottleProgress);
        tag.putBoolean("HighPurity", highPurity);

        ListTag keysTag = new ListTag();
        for (String k : sourceKeys) keysTag.add(StringTag.valueOf(k));
        tag.put("SourceKeys", keysTag);

        ListTag namesTag = new ListTag();
        for (String n : sourceNames) namesTag.add(StringTag.valueOf(n));
        tag.put("SourceNames", namesTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.fluidAmount = Math.max(0, Math.min(MAX_FLUID_ML, tag.getInt("FluidAmount")));
        this.collectEnabled = !tag.contains("CollectEnabled") || tag.getBoolean("CollectEnabled");
        this.bottleProgress = Math.max(0, Math.min(BOTTLE_TIME_TICKS, tag.getInt("BottleProgress")));
        this.highPurity = tag.getBoolean("HighPurity");

        this.sourceKeys.clear();
        this.sourceNames.clear();
        if (tag.contains("SourceKeys", Tag.TAG_LIST)) {
            ListTag keysTag = tag.getList("SourceKeys", Tag.TAG_STRING);
            for (int i = 0; i < keysTag.size(); i++) {
                this.sourceKeys.add(keysTag.getString(i));
            }
        }
        if (tag.contains("SourceNames", Tag.TAG_LIST)) {
            ListTag namesTag = tag.getList("SourceNames", Tag.TAG_STRING);
            for (int i = 0; i < namesTag.size(); i++) {
                this.sourceNames.add(namesTag.getString(i));
            }
        }
        if (this.sourceNames.isEmpty() && !tag.getBoolean("Mixed")) {
            String legacyName = tag.getString("SourceOwnerName");
            String legacyKey = tag.getString("SourceKey");
            if (legacyName != null && !legacyName.isBlank()) {
                this.sourceNames.add(legacyName);
                this.sourceKeys.add(legacyKey != null && !legacyKey.isBlank() ? legacyKey : ("name:" + legacyName));
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ysmbody.love_juice_collector");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        return new LoveJuiceCollectorMenu(containerId, playerInv, this, this.dataAccess);
    }
}
