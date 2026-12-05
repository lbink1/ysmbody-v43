package com.example.ysmbody.client;

import com.example.ysmbody.network.UpdateBrainwashRemotePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class BrainwashRemoteScreen extends Screen {
    private final long podPosLong;
    private boolean locked;
    private boolean autoStart;
    private boolean trainingActive;
    private boolean doorOpen;
    private int durationMinutes;

    private Button lockBtn;
    private Button autoBtn;
    private Button durationBtn;
    private Button trainBtn;
    private Button doorBtn;

    public BrainwashRemoteScreen(long podPosLong, boolean locked, boolean autoStart, boolean trainingActive, boolean doorOpen, int durationMinutes) {
        super(Component.translatable("gui.ysmbody.brainwash_remote_title"));
        this.podPosLong = podPosLong;
        this.locked = locked;
        this.autoStart = autoStart;
        this.trainingActive = trainingActive;
        this.doorOpen = doorOpen;
        this.durationMinutes = Math.max(3, Math.min(8, durationMinutes));
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 220;
        int panelH = 184;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        lockBtn = Button.builder(Component.empty(), b -> {
            locked = !locked;
            PacketDistributor.sendToServer(new UpdateBrainwashRemotePayload(podPosLong, 0));
            refreshButtons();
        }).bounds(left + 20, top + 34, 180, 20).build();

        autoBtn = Button.builder(Component.empty(), b -> {
            autoStart = !autoStart;
            PacketDistributor.sendToServer(new UpdateBrainwashRemotePayload(podPosLong, 1));
            refreshButtons();
        }).bounds(left + 20, top + 60, 180, 20).build();

        durationBtn = Button.builder(Component.empty(), b -> {
            durationMinutes = (durationMinutes >= 8) ? 3 : (durationMinutes + 1);
            PacketDistributor.sendToServer(new UpdateBrainwashRemotePayload(podPosLong, 4));
            refreshButtons();
        }).bounds(left + 20, top + 86, 180, 20).build();

        trainBtn = Button.builder(Component.empty(), b -> {
            trainingActive = !trainingActive;
            if (trainingActive) doorOpen = false;
            PacketDistributor.sendToServer(new UpdateBrainwashRemotePayload(podPosLong, 2));
            refreshButtons();
        }).bounds(left + 20, top + 112, 180, 20).build();

        doorBtn = Button.builder(Component.empty(), b -> {
            doorOpen = !doorOpen;
            if (doorOpen) trainingActive = false;
            PacketDistributor.sendToServer(new UpdateBrainwashRemotePayload(podPosLong, 3));
            refreshButtons();
        }).bounds(left + 20, top + 138, 180, 20).build();

        this.addRenderableWidget(lockBtn);
        this.addRenderableWidget(autoBtn);
        this.addRenderableWidget(durationBtn);
        this.addRenderableWidget(trainBtn);
        this.addRenderableWidget(doorBtn);
        refreshButtons();
    }

    private void refreshButtons() {
        lockBtn.setMessage(Component.literal(locked ? "§c舱门上锁: 已锁定 (禁止挣脱)" : "§a舱门上锁: 未锁定"));
        autoBtn.setMessage(Component.literal(autoStart ? "§d启动模式: 自动开启 (关门即调教)" : "§e启动模式: 手动开启 (需遥控启动)"));
        durationBtn.setMessage(Component.literal("§b调教时长: " + durationMinutes + " 分钟 (点击切换 3-8分钟)"));
        trainBtn.setMessage(Component.literal(trainingActive ? "§d§l调教状态: 进行中 (点击停止)" : "§7调教状态: 未运行 (点击手动开启)"));
        doorBtn.setMessage(Component.literal(doorOpen ? "§b远程舱门: 当前开启 (点击关闭)" : "§7远程舱门: 当前关闭 (点击开启)"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelW = 220;
        int panelH = 184;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        graphics.fill(left, top, left + panelW, top + panelH, 0xEE181224);
        graphics.renderOutline(left, top, panelW, panelH, 0xFFFF66B2);

        graphics.drawCenteredString(this.font, "§d§l洗脑舱遥控器", this.width / 2, top + 12, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
