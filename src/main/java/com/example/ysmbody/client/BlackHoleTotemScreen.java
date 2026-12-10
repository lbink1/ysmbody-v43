package com.example.ysmbody.client;

import com.example.ysmbody.item.BlackHoleTotemItem;
import com.example.ysmbody.network.UpdateBlackHoleTotemPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class BlackHoleTotemScreen extends Screen {
    private static final String[] STRENGTH_NAMES = {"弱", "中", "强", "极强", "黑洞", "超级黑洞"};
    private static final String[] RANGE_NAMES = {"小 (5格)", "中 (15格)", "大 (25格)", "超大 (40格)"};

    private final boolean mainHand;
    private int strengthTier; // 1..6
    private int rangeTier;    // 1..4

    private final Button[] strengthBtns = new Button[6];
    private final Button[] rangeBtns = new Button[4];

    public BlackHoleTotemScreen(boolean mainHand, int mode) {
        super(Component.translatable("gui.ysmbody.black_hole_totem_title"));
        this.mainHand = mainHand;
        int normalized = BlackHoleTotemItem.normalizeMode(mode);
        this.strengthTier = BlackHoleTotemItem.getStrengthTier(normalized);
        this.rangeTier = BlackHoleTotemItem.getRangeTier(normalized);
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 264;
        int panelH = 162;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        // 6 strength buttons (2 rows x 3 columns)
        int btnW = 76;
        int btnH = 20;
        int gapX = 6;
        for (int i = 0; i < 6; i++) {
            final int tier = i + 1;
            int col = i % 3;
            int row = i / 3;
            int x = left + 12 + col * (btnW + gapX);
            int y = top + 38 + row * 24;
            strengthBtns[i] = Button.builder(Component.literal(STRENGTH_NAMES[i]), b -> {
                this.strengthTier = tier;
                sendUpdate();
                refreshButtons();
            }).bounds(x, y, btnW, btnH).build();
            this.addRenderableWidget(strengthBtns[i]);
        }

        // 4 range buttons (2 rows x 2 columns)
        int rBtnW = 117;
        for (int i = 0; i < 4; i++) {
            final int tier = i + 1;
            int col = i % 2;
            int row = i / 2;
            int x = left + 12 + col * (rBtnW + 6);
            int y = top + 106 + row * 24;
            rangeBtns[i] = Button.builder(Component.literal(RANGE_NAMES[i]), b -> {
                this.rangeTier = tier;
                sendUpdate();
                refreshButtons();
            }).bounds(x, y, rBtnW, btnH).build();
            this.addRenderableWidget(rangeBtns[i]);
        }

        refreshButtons();
    }

    private void refreshButtons() {
        for (int i = 0; i < 6; i++) {
            boolean selected = (i + 1 == this.strengthTier);
            String prefix = selected ? (i == 5 ? "§c§l▶ " : "§d§l▶ ") : "§7";
            strengthBtns[i].setMessage(Component.literal(prefix + STRENGTH_NAMES[i]));
        }
        for (int i = 0; i < 4; i++) {
            boolean selected = (i + 1 == this.rangeTier);
            String prefix = selected ? "§b§l▶ " : "§7";
            rangeBtns[i].setMessage(Component.literal(prefix + RANGE_NAMES[i]));
        }
    }

    private void sendUpdate() {
        int encoded = BlackHoleTotemItem.encodeMode(this.rangeTier, this.strengthTier);
        PacketDistributor.sendToServer(new UpdateBlackHoleTotemPayload(this.mainHand, encoded));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelW = 264;
        int panelH = 162;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        graphics.fill(left, top, left + panelW, top + panelH, 0xEE141020);
        graphics.renderOutline(left, top, panelW, panelH, 0xFF9B4DFF);

        graphics.drawCenteredString(this.font, "§d§l黑洞图腾参数设置", this.width / 2, top + 10, 0xFFFFFF);
        graphics.drawString(this.font, "§e吸力档位:", left + 12, top + 26, 0xFFFFFF);
        graphics.drawString(this.font, "§b吸引范围:", left + 12, top + 94, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
