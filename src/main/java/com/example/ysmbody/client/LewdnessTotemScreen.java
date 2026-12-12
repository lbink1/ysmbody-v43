package com.example.ysmbody.client;

import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.network.UpdateLewdnessTotemPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

public class LewdnessTotemScreen extends Screen {
    private final boolean mainHand;
    private int targetLevel;
    private final boolean hasTarget;

    public LewdnessTotemScreen(boolean mainHand, int currentLevel, boolean hasTarget) {
        super(Component.literal("淫乱图腾 - 选择淫乱等级"));
        this.mainHand = mainHand;
        this.targetLevel = Mth.clamp(currentLevel, 0, BodyContents.MAX_LEWDNESS_LEVEL);
        this.hasTarget = hasTarget;
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 240;
        int panelH = 156;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        this.addRenderableWidget(Button.builder(Component.literal("-5"), b -> setLv(targetLevel - 5))
                .bounds(left + 14, top + 46, 36, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("-1"), b -> setLv(targetLevel - 1))
                .bounds(left + 54, top + 46, 36, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+1"), b -> setLv(targetLevel + 1))
                .bounds(left + 150, top + 46, 36, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+5"), b -> setLv(targetLevel + 5))
                .bounds(left + 190, top + 46, 36, 20).build());

        int[] presets = {0, 6, 13, 19, 25};
        int pw = 40;
        for (int i = 0; i < presets.length; i++) {
            final int pLv = presets[i];
            this.addRenderableWidget(Button.builder(Component.literal("Lv." + pLv), b -> setLv(pLv))
                    .bounds(left + 14 + i * 43, top + 76, pw, 18).build());
        }

        this.addRenderableWidget(Button.builder(Component.literal("§d§l确认设置"), b -> {
            PacketDistributor.sendToServer(new UpdateLewdnessTotemPayload(mainHand, targetLevel));
            this.onClose();
        }).bounds(left + 20, top + 114, 94, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("取消"), b -> this.onClose())
                .bounds(left + 126, top + 114, 94, 22).build());
    }

    private void setLv(int lv) {
        this.targetLevel = Mth.clamp(lv, 0, BodyContents.MAX_LEWDNESS_LEVEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelW = 240;
        int panelH = 156;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        graphics.fill(left, top, left + panelW, top + panelH, 0xEE181224);
        graphics.renderOutline(left, top, panelW, panelH, 0xFFFF66B2);

        graphics.drawCenteredString(this.font, "§d§l淫乱图腾 (创造专属)", this.width / 2, top + 10, 0xFFFFFF);
        if (!hasTarget) {
            graphics.drawCenteredString(this.font, "§c提示: 当前目标未穿戴身体", this.width / 2, top + 24, 0xFF6666);
        } else {
            graphics.drawCenteredString(this.font, "§7选择目标身体的淫乱等级 (Lv.0 ~ Lv." + BodyContents.MAX_LEWDNESS_LEVEL + ")", this.width / 2, top + 24, 0xCCCCCC);
        }
        graphics.drawCenteredString(this.font, "§d§lLv." + targetLevel + " §7/ Lv." + BodyContents.MAX_LEWDNESS_LEVEL,
                this.width / 2, top + 52, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
