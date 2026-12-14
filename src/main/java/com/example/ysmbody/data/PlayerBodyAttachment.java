package com.example.ysmbody.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;

public class PlayerBodyAttachment implements INBTSerializable<CompoundTag> {
    private ItemStack equippedBody = ItemStack.EMPTY;
    private BlockPos lastSafePos = BlockPos.ZERO;
    private String lastSafeDim = "minecraft:overworld";
    private boolean excretionActive = false;
    private int excretionLastDuration = 0;
    private boolean prankExcretionActive = false;
    private int prankExcretionLastDuration = 0;
    private int climaxCooldownTicks = -1;
    private int postClimaxImmunityTicks = 0;
    private boolean charmClimaxActive = false;
    private boolean eggClimaxSustained = false;
    private int postTrainWeakTicks = 0;
    private int postTrainAfterglowTicks = 0;
    private int lewdArousal = 0;
    private int holyWaterUnlockTicks = 0;
    private int pendingLewdnessTicks = 0;
    private int storedClimaxTicks = 0;
    private int chastityReleaseTicks = 0;
    private int liveLewdnessPoints = -1;
    private int liveDildoChance = -1;
    private int liveBellChance = -1;
    private long fixedDildoPosLong = Long.MIN_VALUE;
    private int goblinControlState = 0; // 0=none, 1=clinging, 2=controlling

    public ItemStack getEquippedBody() {
        return equippedBody;
    }

    public void setEquippedBody(ItemStack stack) {
        this.equippedBody = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack;
    }

    public boolean hasBody() {
        return !equippedBody.isEmpty();
    }

    public BlockPos getLastSafePos() {
        return lastSafePos;
    }

    public String getLastSafeDim() {
        return lastSafeDim;
    }

    public void updateSafePos(BlockPos pos, String dim) {
        this.lastSafePos = pos;
        this.lastSafeDim = dim;
    }

    public boolean isExcretionActive() {
        return excretionActive;
    }

    public void setExcretionActive(boolean excretionActive) {
        this.excretionActive = excretionActive;
    }

    public int getExcretionLastDuration() {
        return excretionLastDuration;
    }

    public void setExcretionLastDuration(int excretionLastDuration) {
        this.excretionLastDuration = excretionLastDuration;
    }

    public boolean isPrankExcretionActive() {
        return prankExcretionActive;
    }

    public void setPrankExcretionActive(boolean prankExcretionActive) {
        this.prankExcretionActive = prankExcretionActive;
    }

    public int getPrankExcretionLastDuration() {
        return prankExcretionLastDuration;
    }

    public void setPrankExcretionLastDuration(int prankExcretionLastDuration) {
        this.prankExcretionLastDuration = prankExcretionLastDuration;
    }

    public int getClimaxCooldownTicks() {
        return climaxCooldownTicks;
    }

    public void setClimaxCooldownTicks(int climaxCooldownTicks) {
        this.climaxCooldownTicks = climaxCooldownTicks;
    }

    public int getPostClimaxImmunityTicks() {
        return postClimaxImmunityTicks;
    }

    public void setPostClimaxImmunityTicks(int postClimaxImmunityTicks) {
        this.postClimaxImmunityTicks = Math.max(0, postClimaxImmunityTicks);
    }

    public boolean isCharmClimaxActive() {
        return charmClimaxActive;
    }

    public void setCharmClimaxActive(boolean charmClimaxActive) {
        this.charmClimaxActive = charmClimaxActive;
    }

    public boolean isEggClimaxSustained() {
        return eggClimaxSustained;
    }

    public void setEggClimaxSustained(boolean eggClimaxSustained) {
        this.eggClimaxSustained = eggClimaxSustained;
    }

    public int getPostTrainWeakTicks() {
        return postTrainWeakTicks;
    }

    public void setPostTrainWeakTicks(int ticks) {
        this.postTrainWeakTicks = Math.max(0, ticks);
    }

    public int getPostTrainAfterglowTicks() {
        return postTrainAfterglowTicks;
    }

    public void setPostTrainAfterglowTicks(int ticks) {
        this.postTrainAfterglowTicks = Math.max(0, ticks);
    }

    public int getLewdArousal() {
        return lewdArousal;
    }

    public void setLewdArousal(int arousal) {
        this.lewdArousal = Math.max(0, Math.min(100, arousal));
    }

    public int getHolyWaterUnlockTicks() {
        return holyWaterUnlockTicks;
    }

    public void setHolyWaterUnlockTicks(int ticks) {
        this.holyWaterUnlockTicks = Math.max(0, ticks);
    }

    public int getPendingLewdnessTicks() {
        return pendingLewdnessTicks;
    }

    public void setPendingLewdnessTicks(int ticks) {
        this.pendingLewdnessTicks = Math.max(0, ticks);
    }

    public int getStoredClimaxTicks() {
        return storedClimaxTicks;
    }

    public void setStoredClimaxTicks(int ticks) {
        this.storedClimaxTicks = Math.max(0, ticks);
    }

    public int getChastityReleaseTicks() {
        return chastityReleaseTicks;
    }

    public void setChastityReleaseTicks(int ticks) {
        this.chastityReleaseTicks = Math.max(0, ticks);
    }

    public int getLiveLewdnessPoints() {
        return liveLewdnessPoints;
    }

    public void setLiveLewdnessPoints(int points) {
        this.liveLewdnessPoints = points < 0 ? -1 : Math.min(BodyContents.MAX_LEWDNESS_POINTS, points);
    }

    public int getLiveDildoChance() {
        return liveDildoChance;
    }

    public void setLiveDildoChance(int chance) {
        this.liveDildoChance = chance < 0 ? -1 : Math.min(100, chance);
    }

    public int getLiveBellChance() {
        return liveBellChance;
    }

    public void setLiveBellChance(int chance) {
        this.liveBellChance = chance < 0 ? -1 : Math.min(20, chance);
    }

    public long getFixedDildoPosLong() {
        return fixedDildoPosLong;
    }

    public boolean isOnFixedDildo() {
        return fixedDildoPosLong != Long.MIN_VALUE;
    }

    public BlockPos getFixedDildoPos() {
        return isOnFixedDildo() ? BlockPos.of(fixedDildoPosLong) : null;
    }

    public void setFixedDildoPosLong(long posLong) {
        this.fixedDildoPosLong = posLong;
    }

    public void clearFixedDildo() {
        this.fixedDildoPosLong = Long.MIN_VALUE;
    }

    public int getGoblinControlState() {
        return goblinControlState;
    }

    public void setGoblinControlState(int state) {
        this.goblinControlState = Math.max(0, Math.min(2, state));
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        if (!equippedBody.isEmpty()) {
            tag.put("EquippedBody", equippedBody.save(provider));
        }
        tag.putLong("LastSafePos", lastSafePos.asLong());
        tag.putString("LastSafeDim", lastSafeDim);
        tag.putBoolean("ExcretionActive", excretionActive);
        tag.putInt("ExcretionLastDuration", excretionLastDuration);
        tag.putBoolean("PrankExcretionActive", prankExcretionActive);
        tag.putInt("PrankExcretionLastDuration", prankExcretionLastDuration);
        tag.putInt("ClimaxCooldownTicks", climaxCooldownTicks);
        tag.putInt("PostClimaxImmunityTicks", postClimaxImmunityTicks);
        tag.putBoolean("CharmClimaxActive", charmClimaxActive);
        tag.putBoolean("EggClimaxSustained", eggClimaxSustained);
        tag.putInt("PostTrainWeakTicks", postTrainWeakTicks);
        tag.putInt("PostTrainAfterglowTicks", postTrainAfterglowTicks);
        tag.putInt("PendingLewdnessTicks", pendingLewdnessTicks);
        tag.putInt("StoredClimaxTicks", storedClimaxTicks);
        tag.putInt("ChastityReleaseTicks", chastityReleaseTicks);
        tag.putInt("LiveLewdnessPoints", liveLewdnessPoints);
        tag.putInt("LiveDildoChance", liveDildoChance);
        tag.putInt("LiveBellChance", liveBellChance);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        if (tag.contains("EquippedBody")) {
            this.equippedBody = ItemStack.parseOptional(provider, tag.getCompound("EquippedBody"));
        } else {
            this.equippedBody = ItemStack.EMPTY;
        }
        if (tag.contains("LastSafePos")) {
            this.lastSafePos = BlockPos.of(tag.getLong("LastSafePos"));
        }
        if (tag.contains("LastSafeDim")) {
            this.lastSafeDim = tag.getString("LastSafeDim");
        }
        this.excretionActive = tag.getBoolean("ExcretionActive");
        this.excretionLastDuration = tag.getInt("ExcretionLastDuration");
        this.prankExcretionActive = tag.getBoolean("PrankExcretionActive");
        this.prankExcretionLastDuration = tag.getInt("PrankExcretionLastDuration");
        this.climaxCooldownTicks = tag.contains("ClimaxCooldownTicks") ? tag.getInt("ClimaxCooldownTicks") : -1;
        this.postClimaxImmunityTicks = tag.getInt("PostClimaxImmunityTicks");
        this.charmClimaxActive = tag.getBoolean("CharmClimaxActive");
        this.eggClimaxSustained = tag.getBoolean("EggClimaxSustained");
        this.postTrainWeakTicks = tag.getInt("PostTrainWeakTicks");
        this.postTrainAfterglowTicks = tag.getInt("PostTrainAfterglowTicks");
        this.pendingLewdnessTicks = Math.max(0, tag.getInt("PendingLewdnessTicks"));
        this.storedClimaxTicks = Math.max(0, tag.getInt("StoredClimaxTicks"));
        this.chastityReleaseTicks = Math.max(0, tag.getInt("ChastityReleaseTicks"));
        this.liveLewdnessPoints = tag.contains("LiveLewdnessPoints") ? tag.getInt("LiveLewdnessPoints") : -1;
        this.liveDildoChance = tag.contains("LiveDildoChance") ? tag.getInt("LiveDildoChance") : -1;
        this.liveBellChance = tag.contains("LiveBellChance") ? tag.getInt("LiveBellChance") : -1;
    }
}
