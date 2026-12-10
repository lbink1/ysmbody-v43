package com.example.ysmbody.client;

import com.example.ysmbody.block.LoveJuiceCollectorBlockEntity;
import com.example.ysmbody.menu.LoveJuiceCollectorMenu;
import com.example.ysmbody.network.UpdateLoveJuiceCollectorPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

public class LoveJuiceCollectorScreen extends AbstractContainerScreen<LoveJuiceCollectorMenu> {
    private Button toggleCollectBtn;
    private Button halfEmptyBtn;
    private Button emptyBtn;

    public LoveJuiceCollectorScreen(LoveJuiceCollectorMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 216;
        this.imageHeight = 190;
    }

    @Override
    protected void init() {
        super.init();
        int left = this.leftPos;
        int top = this.topPos;

        toggleCollectBtn = Button.builder(Component.empty(), b -> {
            PacketDistributor.sendToServer(new UpdateLoveJuiceCollectorPayload(this.menu.getBlockPos().asLong(), 0));
        }).bounds(left + 10, top + 82, 102, 18).build();

        halfEmptyBtn = Button.builder(Component.literal("§e排一半"), b -> {
            PacketDistributor.sendToServer(new UpdateLoveJuiceCollectorPayload(this.menu.getBlockPos().asLong(), 2));
        }).bounds(left + 116, top + 82, 46, 18).build();

        emptyBtn = Button.builder(Component.literal("§c排空"), b -> {
            PacketDistributor.sendToServer(new UpdateLoveJuiceCollectorPayload(this.menu.getBlockPos().asLong(), 1));
        }).bounds(left + 166, top + 82, 40, 18).build();

        this.addRenderableWidget(toggleCollectBtn);
        this.addRenderableWidget(halfEmptyBtn);
        this.addRenderableWidget(emptyBtn);
        refreshButtons();
    }

    private void refreshButtons() {
        boolean collecting = this.menu.isCollectEnabled();
        if (toggleCollectBtn != null) {
            toggleCollectBtn.setMessage(Component.literal(collecting ? "§a接收洗脑舱爱液: 开" : "§7接收洗脑舱爱液: 关"));
        }
        boolean hasFluid = this.menu.getFluidAmount() > 0;
        if (halfEmptyBtn != null) {
            halfEmptyBtn.active = hasFluid;
        }
        if (emptyBtn != null) {
            emptyBtn.active = hasFluid;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    private String resolveLiquidTitle() {
        int fluid = this.menu.getFluidAmount();
        if (fluid <= 0) return "§7当前液体: 空";
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = this.menu.getBlockPos();
        if (mc.level != null && mc.level.getBlockEntity(pos) instanceof LoveJuiceCollectorBlockEntity be) {
            return "§d当前液体: " + be.getCurrentLiquidDisplayName();
        }
        return this.menu.isMixed() ? "§d当前液体: 混合淫水" : "§d当前液体: 淫水";
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;

        graphics.fill(left, top, left + this.imageWidth, top + this.imageHeight, 0xEE181322);
        graphics.renderOutline(left, top, this.imageWidth, this.imageHeight, 0xFFFF66B2);

        int barX = left + 16;
        int barY = top + 34;
        int barW = this.imageWidth - 32;
        int barH = 14;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF281E34);
        graphics.renderOutline(barX, barY, barW, barH, 0xFFAA5588);

        int fluid = this.menu.getFluidAmount();
        if (fluid > 0) {
            int fillW = Math.max(2, (int) ((fluid / (float) LoveJuiceCollectorBlockEntity.MAX_FLUID_ML) * (barW - 2)));
            int fillColor = this.menu.isMixed() ? 0xFFE8B838 : 0xFFFF88CC;
            graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, fillColor);
        }

        int arrowX = left + 88;
        int arrowY = top + 60;
        int arrowW = 40;
        int arrowH = 8;
        graphics.fill(arrowX, arrowY, arrowX + arrowW, arrowY + arrowH, 0xFF2A2236);
        graphics.renderOutline(arrowX, arrowY, arrowW, arrowH, 0xFF6B5580);
        int prog = this.menu.getBottleProgress();
        if (prog > 0) {
            int pw = (int) ((prog / (float) LoveJuiceCollectorBlockEntity.BOTTLE_TIME_TICKS) * (arrowW - 2));
            graphics.fill(arrowX + 1, arrowY + 1, arrowX + 1 + pw, arrowY + arrowH - 1, 0xFFFF66B2);
        }

        for (Slot s : this.menu.slots) {
            int sx = left + s.x - 1;
            int sy = top + s.y - 1;
            graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF241E2E);
            graphics.renderOutline(sx, sy, 18, 18, 0xFF5A4A6E);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(this.font, "§d§l爱液收集器", this.imageWidth / 2, 7, 0xFFFFFF);
        graphics.drawCenteredString(this.font, resolveLiquidTitle(), this.imageWidth / 2, 21, 0xFFFFFF);

        int fluid = this.menu.getFluidAmount();
        graphics.drawCenteredString(this.font, "§f" + fluid + " / " + LoveJuiceCollectorBlockEntity.MAX_FLUID_ML + " ml", this.imageWidth / 2, 37, 0xFFFFFF);

        graphics.drawString(this.font, "§7玻璃瓶", 26, 60, 0xAAAAAA);
        graphics.drawString(this.font, "§7成品", 158, 60, 0xAAAAAA);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
