package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.menu.BodyStatusMenu;
import com.example.ysmbody.entity.HollowBodyEntity;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.world.entity.EquipmentSlot;
import com.example.ysmbody.network.DetachBodyPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class BodyStatusScreen extends AbstractContainerScreen<BodyStatusMenu> {
    private static final String[] LEWD_EFFECT_DESCS = {
            "Lv.1 玩具触发高潮时间-10%",
            "Lv.2 无跳蛋也会自己滴水",
            "Lv.3 走路偶尔发出啾啾声",
            "Lv.4 洗脑舱更易高潮且更久",
            "Lv.5 高潮不应期减少50%",
            "Lv.6 玩具增益(蛋力量/茎速度/夹急迫)",
            "Lv.7 玩具高潮时长+5秒",
            "Lv.8 消除塞入道具的缓慢效果",
            "Lv.9 说话夹杂娇喘与♡",
            "Lv.10 入体自动高潮I (10秒)",
            "Lv.11 裆部发出粉色荧光",
            "Lv.12 空体怪移速变快",
            "Lv.13 村民交易折扣, 玩具商半价",
            "Lv.14 未塞激活玩具虚弱/疲劳I",
            "Lv.15 高潮期间获得生命恢复",
            "Lv.16 每5分钟公屏发淫语",
            "Lv.17 普通高潮直接升为高潮II",
            "Lv.18 说话被打断成淫叫",
            "Lv.19 穿护甲/裤子激烈运动累计高潮",
            "Lv.20 玩具高潮时长+15秒",
            "Lv.21 高潮期间无法离开身体",
            "Lv.22 入体自动高潮I (15秒)",
            "Lv.23 贞操带储存上限升至10分钟",
            "Lv.24 可产出浓厚淫水(效果翻倍)",
            "Lv.25 进入身体后全服务器播报"
    };

    private Button detachBtn;
    private Button effectsToggleBtn;
    private Button prevPageBtn;
    private Button nextPageBtn;
    private boolean showEffectsPanel = false;
    private int effectsPage = 0;
    private static final int EFFECTS_PER_PAGE = 10;

    public BodyStatusScreen(BodyStatusMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 240;
        this.imageHeight = 194;
    }

    @Override
    protected void init() {
        super.init();
        int left = this.leftPos;
        int top = this.topPos;

        detachBtn = Button.builder(Component.literal("脱离身体 (留在原地)"), b -> {
            PacketDistributor.sendToServer(new DetachBodyPayload());
            this.onClose();
        }).bounds(left + 20, top + 88, 200, 18).build();
        this.addRenderableWidget(detachBtn);

        effectsToggleBtn = Button.builder(Component.literal("§d淫乱效果"), b -> {
            showEffectsPanel = !showEffectsPanel;
            updateEffectNavButtons();
        }).bounds(left + 174, top + 24, 54, 18).build();
        this.addRenderableWidget(effectsToggleBtn);

        int pW = getEffectsPanelWidth();
        int panelLeft = getEffectsPanelLeft();
        prevPageBtn = Button.builder(Component.literal("<"), b -> {
            if (effectsPage > 0) effectsPage--;
            updateEffectNavButtons();
        }).bounds(panelLeft + 6, top + this.imageHeight - 22, 24, 16).build();

        nextPageBtn = Button.builder(Component.literal(">"), b -> {
            int maxPage = Math.max(0, (LEWD_EFFECT_DESCS.length - 1) / EFFECTS_PER_PAGE);
            if (effectsPage < maxPage) effectsPage++;
            updateEffectNavButtons();
        }).bounds(panelLeft + pW - 30, top + this.imageHeight - 22, 24, 16).build();

        this.addRenderableWidget(prevPageBtn);
        this.addRenderableWidget(nextPageBtn);
        updateEffectNavButtons();
    }

    private int getEffectsPanelWidth() {
        return 184;
    }

    private int getEffectsPanelLeft() {
        int pW = getEffectsPanelWidth();
        int rightX = this.leftPos + this.imageWidth + 4;
        if (rightX + pW <= this.width - 4) {
            return rightX;
        }
        // 屏幕较窄时将淫乱效果面板贴右对齐并保证左右边界完全在窗口内，避免翻页按钮超出屏幕
        return Math.max(4, this.width - pW - 4);
    }

    private void updateEffectNavButtons() {
        if (prevPageBtn == null || nextPageBtn == null) return;
        int pW = getEffectsPanelWidth();
        int pLeft = getEffectsPanelLeft();
        prevPageBtn.setX(pLeft + 6);
        prevPageBtn.setY(this.topPos + this.imageHeight - 22);
        nextPageBtn.setX(pLeft + pW - 30);
        nextPageBtn.setY(this.topPos + this.imageHeight - 22);
        prevPageBtn.visible = showEffectsPanel;
        nextPageBtn.visible = showEffectsPanel;
        int maxPage = Math.max(0, (LEWD_EFFECT_DESCS.length - 1) / EFFECTS_PER_PAGE);
        prevPageBtn.active = showEffectsPanel && effectsPage > 0;
        nextPageBtn.active = showEffectsPanel && effectsPage < maxPage;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;

        // Main container panel
        graphics.fill(left, top, left + this.imageWidth, top + this.imageHeight, 0xEE181C26);
        graphics.renderOutline(left, top, this.imageWidth, this.imageHeight, 0xFF6B7BA4);

        // Equipped body icon preview box (interactive slot in Creative Mode)
        int bodySlotX = left + 20;
        int bodySlotY = top + 24;
        graphics.fill(bodySlotX, bodySlotY, bodySlotX + 20, bodySlotY + 20, 0xFF2D3548);
        boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getAbilities().instabuild;
        graphics.renderOutline(bodySlotX, bodySlotY, 20, 20, isCreative ? 0xFFFFAA33 : 0xFF99B2E6);

        // 4 Special accessory slot frames: Slot 0 (玩具), Slot 1 (符文), Slot 2 (贞操带), Slot 3 (乳夹)
        int[] spXs = {left + 51, left + 91, left + 131, left + 171};
        int[] spColors = {0xFFE582B5, 0xFF64D2FF, 0xFFFF66B2, 0xFFFFCC44};
        int spY = top + 67;
        for (int i = 0; i < 4; i++) {
            graphics.fill(spXs[i], spY, spXs[i] + 18, spY + 18, 0xFF262D3F);
            graphics.renderOutline(spXs[i], spY, 18, 18, spColors[i]);
        }

        // Player inventory & hotbar slot backgrounds (slots 5..40)
        for (int i = 5; i < this.menu.slots.size(); i++) {
            Slot s = this.menu.slots.get(i);
            int sx = left + s.x - 1;
            int sy = top + s.y - 1;
            graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF232836);
            graphics.renderOutline(sx, sy, 18, 18, 0xFF4A5572);
        }

        // Side panel for viewing unlocked lewdness effects (clamped inside screen bounds)
        if (showEffectsPanel) {
            int pX = getEffectsPanelLeft();
            int pW = getEffectsPanelWidth();
            graphics.fill(pX, top, pX + pW, top + this.imageHeight, 0xF2181224);
            graphics.renderOutline(pX, top, pW, this.imageHeight, 0xFFFF66B2);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(this.font, "§b§l当前身体状态", this.imageWidth / 2, 8, 0xFFFFFF);
        graphics.drawCenteredString(this.font, "§d玩具", 60, 56, 0xE582B5);
        graphics.drawCenteredString(this.font, "§b符文", 100, 56, 0x64D2FF);
        graphics.drawCenteredString(this.font, "§d贞操带", 140, 56, 0xFF66B2);
        graphics.drawCenteredString(this.font, "§e乳夹", 180, 56, 0xFFCC44);

        Minecraft mc = Minecraft.getInstance();
        int curLewdLv = 0;
        if (mc.player != null) {
            PlayerBodyAttachment att = mc.player.getData(YsmBodyMod.PLAYER_BODY);
            ItemStack body = att.getEquippedBody();
            int bodySlotX = 20;
            int bodySlotY = 24;

            if (!body.isEmpty()) {
                if (!mc.player.getAbilities().instabuild) {
                    if (HollowBodyEntity.isBrainwashHelmet(mc.player.getItemBySlot(EquipmentSlot.HEAD))) {
                        graphics.fill(bodySlotX + 2, bodySlotY + 2, bodySlotX + 18, bodySlotY + 18, 0xFF2A1424);
                        graphics.drawCenteredString(this.font, "§d♥", bodySlotX + 10, bodySlotY + 6, 0xFFFF66B2);
                    } else {
                        graphics.renderItem(body, bodySlotX + 2, bodySlotY + 2);
                    }
                }
                BodyContents contents = body.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    int livePts = att.getLiveLewdnessPoints() >= 0 ? att.getLiveLewdnessPoints() : contents.lewdnessPoints();
                    curLewdLv = Math.min(BodyContents.MAX_LEWDNESS_LEVEL, livePts / BodyContents.POINTS_PER_LEWDNESS_LEVEL);
                    int ptsInLv = livePts % BodyContents.POINTS_PER_LEWDNESS_LEVEL;
                    graphics.drawString(this.font, "§f模型: §e" + contents.modelDisplayName(), bodySlotX + 26, bodySlotY - 1, 0xFFFFFF);
                    graphics.drawString(this.font, "§f署名: §6" + contents.getEffectiveOverheadName(), bodySlotX + 26, bodySlotY + 9, 0xFFFFFF);
                    String lewdText = curLewdLv >= BodyContents.MAX_LEWDNESS_LEVEL
                            ? ("§d淫乱度: Lv." + curLewdLv + " §5(MAX)")
                            : ("§d淫乱度: Lv." + curLewdLv + " §7(" + ptsInLv + "/" + BodyContents.POINTS_PER_LEWDNESS_LEVEL + ")");
                    graphics.drawString(this.font, lewdText, bodySlotX + 26, bodySlotY + 19, 0xFFFFFF);

                    if (BodyLogicHandler.isInTrainingPod(mc.player)) {
                        detachBtn.setMessage(Component.literal("§d♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡♡"));
                        detachBtn.active = false;
                    } else if (contents.bindingCursed()) {
                        detachBtn.setMessage(Component.literal("§c此身体已被诅咒，无法脱离附身"));
                        detachBtn.active = false;
                    } else if (att.getGoblinControlState() == 2) {
                        detachBtn.setMessage(Component.literal("§c§l脱离身体反击哥布林!"));
                        detachBtn.active = true;
                    } else if (curLewdLv >= 21 && mc.player.hasEffect(YsmBodyMod.CLIMAX_EFFECT)) {
                        detachBtn.setMessage(Component.literal("§c高潮时无法离开这具身体"));
                        detachBtn.active = false;
                    } else if (mc.player.hasEffect(YsmBodyMod.SOUL_BINDING_EFFECT)) {
                        detachBtn.setMessage(Component.literal("§c我无法离开这具身体"));
                        detachBtn.active = false;
                    } else {
                        detachBtn.setMessage(Component.literal("脱离身体 (留在原地)"));
                        detachBtn.active = true;
                    }
                }
            } else {
                graphics.drawString(this.font, "§7当前状态: §a史莱姆灵魂形态", bodySlotX + 26, bodySlotY + 2, 0xAAAAAA);
                graphics.drawString(this.font, "§7右键地上的身体或盔甲架进入", bodySlotX + 26, bodySlotY + 13, 0x888888);
                detachBtn.setMessage(Component.literal("当前未穿戴身体"));
                detachBtn.active = false;
            }
        }

        if (showEffectsPanel) {
            int pX = getEffectsPanelLeft() - this.leftPos;
            int pW = getEffectsPanelWidth();
            graphics.drawCenteredString(this.font, "§d§l身体淫乱效果 §7(Lv." + curLewdLv + "/" + BodyContents.MAX_LEWDNESS_LEVEL + ")", pX + pW / 2, 8, 0xFFFFFF);
            int start = effectsPage * EFFECTS_PER_PAGE;
            int end = Math.min(LEWD_EFFECT_DESCS.length, start + EFFECTS_PER_PAGE);
            int y = 24;
            for (int i = start; i < end; i++) {
                int reqLv = i + 1;
                boolean unlocked = curLewdLv >= reqLv;
                String line = (unlocked ? "§d✔ " : "§8✖ ") + LEWD_EFFECT_DESCS[i];
                graphics.drawString(this.font, line, pX + 5, y, unlocked ? 0xFF99DD : 0x666666);
                y += 14;
            }
            int totalPages = (LEWD_EFFECT_DESCS.length + EFFECTS_PER_PAGE - 1) / EFFECTS_PER_PAGE;
            graphics.drawCenteredString(this.font, "§7" + (effectsPage + 1) + "/" + totalPages, pX + pW / 2, this.imageHeight - 18, 0xAAAAAA);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !mc.player.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
            // Lock 4 special slots and main inventory slots (5..31) while in slime form
            for (int i = 0; i <= 31; i++) {
                if (i == 4 && mc.player.getAbilities().instabuild) continue;
                Slot s = this.menu.slots.get(i);
                graphics.fill(this.leftPos + s.x, this.topPos + s.y, this.leftPos + s.x + 16, this.topPos + s.y + 16, 0xCC3A1010);
                graphics.drawCenteredString(this.font, "§c×", this.leftPos + s.x + 8, this.topPos + s.y + 4, 0xFF5555);
            }
        }

        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
