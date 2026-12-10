package com.example.ysmbody.client;

import com.example.ysmbody.network.TeleportWildBodyPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class UniversalTeleporterScreen extends Screen {
    private static final int PER_PAGE = 6;

    private final boolean mainHand;
    private final List<String> targetKeys;
    private final List<String> labels;
    private int page = 0;

    public UniversalTeleporterScreen(boolean mainHand, List<String> targetKeys, List<String> labels) {
        super(Component.literal("万能传送器 - 选择遗落在外的身体"));
        this.mainHand = mainHand;
        this.targetKeys = targetKeys;
        this.labels = labels;
    }

    @Override
    protected void init() {
        super.init();
        rebuildPageButtons();
    }

    private void rebuildPageButtons() {
        this.clearWidgets();
        int panelW = 320;
        int panelH = 210;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        int total = Math.min(targetKeys.size(), labels.size());
        int totalPages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int start = page * PER_PAGE;
        int end = Math.min(total, start + PER_PAGE);

        for (int i = start; i < end; i++) {
            int row = i - start;
            String key = targetKeys.get(i);
            String label = labels.get(i);
            Button btn = Button.builder(Component.literal(label), b -> {
                PacketDistributor.sendToServer(new TeleportWildBodyPayload(this.mainHand, key));
                this.onClose();
            }).bounds(left + 12, top + 30 + row * 24, panelW - 24, 20).build();
            this.addRenderableWidget(btn);
        }

        Button prevBtn = Button.builder(Component.literal("上一页"), b -> {
            if (page > 0) {
                page--;
                rebuildPageButtons();
            }
        }).bounds(left + 12, top + panelH - 28, 64, 20).build();
        prevBtn.active = page > 0;
        this.addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal("下一页"), b -> {
            if (page + 1 < totalPages) {
                page++;
                rebuildPageButtons();
            }
        }).bounds(left + panelW - 76, top + panelH - 28, 64, 20).build();
        nextBtn.active = page + 1 < totalPages;
        this.addRenderableWidget(nextBtn);

        Button closeBtn = Button.builder(Component.literal("取消"), b -> this.onClose())
                .bounds(left + (panelW - 60) / 2, top + panelH - 28, 60, 20).build();
        this.addRenderableWidget(closeBtn);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelW = 320;
        int panelH = 210;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        graphics.fill(left, top, left + panelW, top + panelH, 0xEE141824);
        graphics.renderOutline(left, top, panelW, panelH, 0xFF64B5F6);

        int total = Math.min(targetKeys.size(), labels.size());
        int totalPages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
        graphics.drawCenteredString(this.font,
                "§b§l万能传送器 §7(共发现 " + total + " 具 · 第 " + (page + 1) + "/" + totalPages + " 页)",
                this.width / 2, top + 10, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
