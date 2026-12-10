package com.example.ysmbody.logic;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class YsmBridge {
    private static Class<?> serverCapClass;
    private static Method serverGetOptionalMethod;
    private static Method serverGetModelIdMethod;
    private static Method serverGetTextureIdMethod;
    private static Method serverSetModelAndTexMethod;
    private static Method serverSetMandatoryMethod;
    private static Method serverBroadcastSyncMethod;
    private static boolean serverInit = false;

    private static Class<?> clientCapClass;
    private static Method clientGetOptionalMethod;
    private static Method clientSetModelAndTexMethod;
    private static Method clientSetTextureMethod;
    private static Method clientPlayExtraAnimMethod;
    private static Method clientTickMethod;
    private static Method clientAnimUpdateMethod;
    private static Field clientModelIdField;
    private static Field clientTextureIdField;
    private static Field clientLoadedModelField;
    private static Method clientGetExtraAnimNameMethod;
    private static boolean clientInit = false;

    private static final Logger LOGGER = LoggerFactory.getLogger("YsmBody");
    private static final Map<String, String> CLIENT_KNOWN_MODELS = new ConcurrentHashMap<>();
    private static final Set<String> CLIENT_FAILED_MODELS = ConcurrentHashMap.newKeySet();
    private static volatile int clientModelsRevision = 0;
    private static volatile long lastClientScanMs = 0L;
    private static volatile int lastLoggedPoolSize = -1;
    private static volatile Map<String, String> cachedClientMap = Collections.emptyMap();

    public record SelectedModelInfo(String modelId, String textureId, String displayName) {}

    public static String normalizeTextureId(String rawTex) {
        if (rawTex == null || rawTex.isBlank() || "-".equals(rawTex)) {
            return "";
        }
        String t = rawTex.trim();
        if (t.toLowerCase().endsWith(".png")) {
            t = t.substring(0, t.length() - 4);
        }
        return t;
    }

    private static void initServer() {
        if (serverInit) return;
        serverInit = true;
        try {
            serverCapClass = Class.forName("com.elfmcys.yesstevemodel.O0o0OoOOooOo0O0OOoo0Oo00");
            serverGetOptionalMethod = serverCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0", Player.class);
            serverGetModelIdMethod = serverCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0");
            serverGetTextureIdMethod = serverCapClass.getMethod("OO000o0ooOooooOOOOO0Ooo0");
            serverSetModelAndTexMethod = serverCapClass.getMethod("oOo0OO0O0o000OO0O000oo0o", String.class, String.class);
            serverSetMandatoryMethod = serverCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0", boolean.class);
            serverBroadcastSyncMethod = serverCapClass.getMethod("OoooO0OO0000O00oo0Oo00OO");
        } catch (Throwable ignored) {
        }
    }

    private static void initClient() {
        if (clientInit) return;
        clientInit = true;
        try {
            clientCapClass = Class.forName("com.elfmcys.yesstevemodel.OoooO0OO0000O00oo0Oo00OO");
            clientGetOptionalMethod = clientCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0", Player.class);
            clientSetModelAndTexMethod = clientCapClass.getMethod("oOo0OO0O0o000OO0O000oo0o", String.class, String.class);
            clientSetTextureMethod = clientCapClass.getMethod("O0o0OoOOooOo0O0OOoo0Oo00", String.class);
            clientPlayExtraAnimMethod = clientCapClass.getMethod("OoooO0OO0000O00oo0Oo00OO", String.class);
            clientTickMethod = clientCapClass.getMethod("O0oo0O0O0O0oO0oooOOo00o0");
            clientAnimUpdateMethod = clientCapClass.getMethod("oOo0OO0O0o000OO0O000oo0o", float.class, boolean.class);

            Class<?> baseCapClass = Class.forName("com.elfmcys.yesstevemodel.o0o0OO0O00000oOo00o0oOOO");
            clientModelIdField = baseCapClass.getDeclaredField("oOo0OO0O0o000OO0O000oo0o");
            clientModelIdField.setAccessible(true);
            clientLoadedModelField = baseCapClass.getDeclaredField("oOoo00O0o0oO0o0oO00OO0O0");
            clientLoadedModelField.setAccessible(true);

            try {
                Class<?> wheelCapClass = Class.forName("com.elfmcys.yesstevemodel.OOoOoO0o0o0o000OO0o0ooo0");
                clientGetExtraAnimNameMethod = wheelCapClass.getMethod("OO0O0OooOoO000OooOO00O00");
            } catch (Throwable ignored2) {
            }

            Class<?> rootCapClass = Class.forName("com.elfmcys.yesstevemodel.OoO0oo0o0o0oOoo0oOOO0Ooo");
            for (Field f : rootCapClass.getDeclaredFields()) {
                if (f.getType() == String.class) {
                    f.setAccessible(true);
                    clientTextureIdField = f;
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static int getClientModelsRevision() {
        return clientModelsRevision;
    }

    private static final Map<String, String> CLIENT_KNOWN_DISPLAY_NAMES = new ConcurrentHashMap<>();

    public static String getClientKnownDisplayName(String modelId) {
        return modelId == null ? null : CLIENT_KNOWN_DISPLAY_NAMES.get(modelId);
    }

    public static void recordClientKnownModel(String modelId, String texId) {
        recordClientKnownModel(modelId, texId, null);
    }

    public static void recordClientKnownModel(String modelId, String texId, String displayName) {
        if (modelId != null && !modelId.isBlank() && !"default".equals(modelId)) {
            if (CLIENT_FAILED_MODELS.contains(modelId)) {
                return;
            }
            if (displayName != null && !displayName.isBlank()) {
                CLIENT_KNOWN_DISPLAY_NAMES.put(modelId, displayName);
            }
            if (YsmModelCatalog.isHollowExcludedModel(modelId, displayName != null ? displayName : CLIENT_KNOWN_DISPLAY_NAMES.get(modelId))) {
                if (CLIENT_KNOWN_MODELS.remove(modelId) != null) {
                    clientModelsRevision++;
                    cachedClientMap = Collections.emptyMap();
                }
                return;
            }
            String cleanTex = (texId == null || texId.isBlank()) ? "-" : texId;
            String prev = CLIENT_KNOWN_MODELS.get(modelId);
            if (prev == null || (!"-".equals(cleanTex) && !cleanTex.equals(prev))) {
                CLIENT_KNOWN_MODELS.put(modelId, cleanTex);
                clientModelsRevision++;
                cachedClientMap = Collections.emptyMap();
            }
        }
    }

    public static void markClientModelFailed(String modelId) {
        if (modelId == null || modelId.isBlank() || "default".equals(modelId)) return;
        boolean newlyFailed = CLIENT_FAILED_MODELS.add(modelId);
        boolean removed = CLIENT_KNOWN_MODELS.remove(modelId) != null;
        if (newlyFailed || removed) {
            clientModelsRevision++;
            cachedClientMap = Collections.emptyMap();
        }
    }

    public static Map<String, String> buildClientSyncPayloadMap() {
        Map<String, String> valid = getClientKnownModelsMap();
        Map<String, String> payload = new HashMap<>(valid);
        for (String failed : CLIENT_FAILED_MODELS) {
            payload.put(failed, YsmModelCatalog.FAILED_MARKER);
        }
        if (valid.size() != lastLoggedPoolSize) {
            lastLoggedPoolSize = valid.size();
            LOGGER.info("[YsmBody] 客户端有效 YSM 模型池: {} 个 (已剔除无效键 {} 个)", valid.size(), CLIENT_FAILED_MODELS.size());
        }
        return payload;
    }

    public static Map<String, String> getClientKnownModelsMap() {
        long now = System.currentTimeMillis();
        if (!cachedClientMap.isEmpty() && (now - lastClientScanMs) < 10_000L) {
            return cachedClientMap;
        }
        getClientLoadedModelIds();
        Map<String, String> filtered = new HashMap<>();
        for (Map.Entry<String, String> e : CLIENT_KNOWN_MODELS.entrySet()) {
            if (!YsmModelCatalog.isHollowExcludedModel(e.getKey(), CLIENT_KNOWN_DISPLAY_NAMES.get(e.getKey()))) {
                filtered.put(e.getKey(), e.getValue());
            }
        }
        cachedClientMap = filtered;
        return cachedClientMap;
    }

    public static List<String> getClientLoadedModelIds() {
        long now = System.currentTimeMillis();
        if (!CLIENT_KNOWN_MODELS.isEmpty() && (now - lastClientScanMs) < 10_000L) {
            return new ArrayList<>(CLIENT_KNOWN_MODELS.keySet());
        }
        lastClientScanMs = now;

        Map<String, String> mapOut = new LinkedHashMap<>(CLIENT_KNOWN_MODELS);
        try {
            IModFileInfo modInfo = ModList.get().getModFileById("yes_steve_model");
            if (modInfo != null) {
                for (ModFileScanData.ClassData cd : modInfo.getFile().getScanResult().getClasses()) {
                    String clsName = cd.clazz().getClassName();
                    if (clsName.startsWith("com.elfmcys.yesstevemodel.")) {
                        try {
                            Class<?> cls = Class.forName(clsName, false, YsmBridge.class.getClassLoader());
                            YsmModelCatalog.extractMapsFromClassOrSingletons(cls, mapOut);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        // 已移除直接扫描硬盘 .ysm/.zip 文件名的逻辑，防止与内部真实模型 ID 不一致的假文件名污染空体怪皮肤池
        for (Map.Entry<String, String> e : mapOut.entrySet()) {
            recordClientKnownModel(e.getKey(), e.getValue());
        }
        cachedClientMap = new HashMap<>(CLIENT_KNOWN_MODELS);
        return new ArrayList<>(CLIENT_KNOWN_MODELS.keySet());
    }

    public static String getClientPlayerCurrentAnim(Player player) {
        initClient();
        if (player == null) return "idle";
        if (player.isSwimming()) return "swim";
        if (player.isSleeping()) return "sleep";
        if (player.isFallFlying()) return "fly";
        if (player.isShiftKeyDown()) return "sneak";
        if (clientGetOptionalMethod != null && clientGetExtraAnimNameMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) clientGetOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    Object res = clientGetExtraAnimNameMethod.invoke(opt.get());
                    if (res instanceof String s && !s.isBlank()) {
                        return s;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return "idle";
    }

    public static String getServerPlayerYsmModelId(ServerPlayer player) {
        initServer();
        if (serverGetOptionalMethod != null && serverGetModelIdMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) serverGetOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    String m = (String) serverGetModelIdMethod.invoke(opt.get());
                    return m == null ? "" : m;
                }
            } catch (Throwable ignored) {
            }
        }
        return "";
    }

    public static String getServerPlayerYsmTextureId(ServerPlayer player) {
        initServer();
        if (serverGetOptionalMethod != null && serverGetTextureIdMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) serverGetOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    String t = (String) serverGetTextureIdMethod.invoke(opt.get());
                    return normalizeTextureId(t);
                }
            } catch (Throwable ignored) {
            }
        }
        return "";
    }

    /**
     * Enforces the player's possessed body model on the client so clicking cards in YSM's GUI
     * NEVER changes the player's actual character model without purchasing & entering a body.
     */
    public static void enforceClientPlayerYsm(Player player, String modelId, String textureId) {
        initClient();
        if (clientGetOptionalMethod == null || clientSetModelAndTexMethod == null) return;
        try {
            Optional<?> opt = (Optional<?>) clientGetOptionalMethod.invoke(null, player);
            if (opt == null || opt.isEmpty()) return;
            Object cap = opt.get();

            String targetModel = (modelId == null || modelId.isBlank()) ? "default" : modelId;
            String targetTex = normalizeTextureId(textureId);

            String currentModel = "";
            if (clientModelIdField != null) {
                Object m = clientModelIdField.get(cap);
                if (m instanceof String s) currentModel = s;
            }
            String currentTex = "";
            if (clientTextureIdField != null) {
                Object t = clientTextureIdField.get(cap);
                if (t instanceof String s) currentTex = normalizeTextureId(s);
            }

            Object loadedObj = clientLoadedModelField != null ? clientLoadedModelField.get(cap) : null;
            if (!targetModel.equals(currentModel) || loadedObj == null) {
                clientSetModelAndTexMethod.invoke(cap, targetModel, targetTex);
                if (clientTickMethod != null) {
                    clientTickMethod.invoke(cap);
                }
            } else if (!targetTex.isEmpty() && !targetTex.equals(currentTex) && clientSetTextureMethod != null) {
                clientSetTextureMethod.invoke(cap, targetTex);
            }
            if ("default".equals(targetModel) && defaultModelRef == null && clientLoadedModelField != null) {
                Object loaded = clientLoadedModelField.get(cap);
                if (loaded != null) {
                    defaultModelRef = loaded;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static volatile Object defaultModelRef = null;

    public static boolean isDefaultModelRefMissing() {
        return defaultModelRef == null;
    }

    /**
     * 预先在假人实体上用 "default" 捕获 YSM 默认模型对象引用，
     * 避免 defaultModelRef 长期为 null 导致默认皮肤回退检测失效。
     */
    public static void ensureDefaultModelRef(Player dummy) {
        if (defaultModelRef != null) return;
        initClient();
        if (clientGetOptionalMethod == null || clientSetModelAndTexMethod == null || clientLoadedModelField == null) return;
        try {
            Optional<?> opt = (Optional<?>) clientGetOptionalMethod.invoke(null, dummy);
            if (opt == null || opt.isEmpty()) return;
            Object cap = opt.get();
            clientSetModelAndTexMethod.invoke(cap, "default", "");
            if (clientTickMethod != null) {
                clientTickMethod.invoke(cap);
            }
            Object loaded = clientLoadedModelField.get(cap);
            if (loaded != null) {
                defaultModelRef = loaded;
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 在 YSM 真正执行完 render 之后再次校验实体当前加载的模型是否为非默认模型。
     */
    public static boolean isPlayerLoadedNonDefault(Player player) {
        initClient();
        if (clientGetOptionalMethod == null) return false;
        try {
            Optional<?> opt = (Optional<?>) clientGetOptionalMethod.invoke(null, player);
            if (opt == null || opt.isEmpty()) return false;
            return isLoadedNonDefault(opt.get());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isLoadedNonDefault(Object cap) {
        try {
            if (clientLoadedModelField == null) return true;
            Object loaded = clientLoadedModelField.get(cap);
            if (loaded == null) return false;
            if (defaultModelRef != null && loaded == defaultModelRef) {
                return false;
            }
            if (clientModelIdField != null) {
                Object m = clientModelIdField.get(cap);
                if (m instanceof String s && ("default".equals(s) || s.isBlank())) {
                    if (defaultModelRef == null) {
                        defaultModelRef = loaded;
                    }
                    return false;
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean updateClientPlayerYsm(Player player, String modelId, String textureId, String extraAnim, float partialTick, boolean freezeAnimation) {
        initClient();
        if (clientGetOptionalMethod == null || clientSetModelAndTexMethod == null) return false;
        try {
            Optional<?> opt = (Optional<?>) clientGetOptionalMethod.invoke(null, player);
            if (opt == null || opt.isEmpty()) return false;
            Object cap = opt.get();

            String targetModel = (modelId == null || modelId.isBlank()) ? "default" : modelId;
            String targetTex = normalizeTextureId(textureId);
            if (targetTex.isEmpty()) {
                String knownTex = CLIENT_KNOWN_MODELS.get(targetModel);
                if (knownTex != null && !knownTex.isBlank() && !"-".equals(knownTex)) {
                    targetTex = normalizeTextureId(knownTex);
                }
            }

            String currentModel = "";
            if (clientModelIdField != null) {
                Object m = clientModelIdField.get(cap);
                if (m instanceof String s) currentModel = s;
            }
            Object loadedObj = clientLoadedModelField != null ? clientLoadedModelField.get(cap) : null;

            if (!targetModel.equals(currentModel) || loadedObj == null) {
                String[] texCandidates = targetTex.isEmpty() ? new String[]{"", "default"} : new String[]{targetTex, ""};
                String[] modelCandidates = targetModel.contains("/")
                        ? new String[]{targetModel}
                        : new String[]{targetModel, "custom/" + targetModel, "auth/" + targetModel, "default/" + targetModel};

                boolean loaded = false;
                for (String mCand : modelCandidates) {
                    for (String tCand : texCandidates) {
                        clientSetModelAndTexMethod.invoke(cap, mCand, tCand);
                        if (isLoadedNonDefault(cap)) {
                            loaded = true;
                            break;
                        }
                    }
                    if (loaded) break;
                }
            } else if (!targetTex.isEmpty() && clientSetTextureMethod != null) {
                clientSetTextureMethod.invoke(cap, targetTex);
            }

            if (extraAnim != null && !extraAnim.isEmpty() && !"idle".equals(extraAnim) && clientPlayExtraAnimMethod != null) {
                try {
                    clientPlayExtraAnimMethod.invoke(cap, extraAnim);
                } catch (Throwable ignoredAnim) {
                }
            }

            if (clientTickMethod != null) {
                try {
                    clientTickMethod.invoke(cap);
                } catch (Throwable ignoredTick) {
                }
            }
            if (clientAnimUpdateMethod != null) {
                try {
                    clientAnimUpdateMethod.invoke(cap, freezeAnimation ? 0.0F : partialTick, !freezeAnimation);
                } catch (Throwable ignoredUpd) {
                }
            }
            return isLoadedNonDefault(cap);
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static SelectedModelInfo extractFromModelCardWidget(Object widget) {
        if (widget == null) return null;
        try {
            if (!widget.getClass().getName().equals("com.elfmcys.yesstevemodel.ooOoOO0o0OO0oo0O0OOo00O0")) {
                return null;
            }
            Field previewField = widget.getClass().getDeclaredField("OO000o0ooOooooOOOOO0Ooo0");
            previewField.setAccessible(true);
            Object previewObj = previewField.get(widget);
            if (previewObj == null) return null;

            Method mIdMethod = previewObj.getClass().getMethod("O000OOo000oOOo0OO0oo0o0O");
            Method texMethod = previewObj.getClass().getMethod("oO0o0O0OoOOooooOo00O0o0o");
            String modelId = (String) mIdMethod.invoke(previewObj);
            String texId = (String) texMethod.invoke(previewObj);

            String displayName = modelId;
            try {
                Field nameField = widget.getClass().getDeclaredField("OO0Oo0O00OOOo0oOo0oooooO");
                nameField.setAccessible(true);
                Object comp = nameField.get(widget);
                if (comp instanceof Component c) {
                    String s = c.getString();
                    if (s != null && !s.isBlank()) {
                        displayName = s;
                    }
                }
            } catch (Throwable ignored) {
            }

            if (modelId != null && !modelId.isBlank()) {
                return new SelectedModelInfo(modelId, (texId == null || texId.isBlank()) ? "-" : texId, displayName);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static SelectedModelInfo extractFromPreviewSubScreen(Object screen) {
        if (screen == null) return null;
        try {
            if (!screen.getClass().getName().equals("com.elfmcys.yesstevemodel.OoO0O0O00OO00oooO0OOOoOO")) {
                return null;
            }
            Field previewField = screen.getClass().getDeclaredField("oOo0OO0O0o000OO0O000oo0o");
            previewField.setAccessible(true);
            Object previewObj = previewField.get(screen);
            if (previewObj == null) return null;

            Method mIdMethod = previewObj.getClass().getMethod("O000OOo000oOOo0OO0oo0o0O");
            String modelId = (String) mIdMethod.invoke(previewObj);

            String texId = "-";
            try {
                Field texField = screen.getClass().getDeclaredField("O0O0o0Oo0Oo00O0OooO00oOo");
                texField.setAccessible(true);
                Object t = texField.get(screen);
                if (t instanceof String s && !s.isBlank()) {
                    texId = s;
                }
            } catch (Throwable ignored) {
            }

            if (modelId != null && !modelId.isBlank()) {
                return new SelectedModelInfo(modelId, texId, modelId);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void applyModelToPlayer(ServerPlayer player, String modelId, String textureId) {
        if (modelId == null || modelId.isBlank()) return;
        String cleanTex = normalizeTextureId(textureId);

        initServer();
        if (serverGetOptionalMethod != null && serverSetModelAndTexMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) serverGetOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    Object cap = opt.get();
                    String targetTex = cleanTex;
                    if (targetTex.isEmpty() && serverGetTextureIdMethod != null) {
                        String existingTex = (String) serverGetTextureIdMethod.invoke(cap);
                        targetTex = normalizeTextureId(existingTex);
                    }
                    serverSetModelAndTexMethod.invoke(cap, modelId, targetTex);
                    if (serverSetMandatoryMethod != null) {
                        serverSetMandatoryMethod.invoke(cap, true);
                    }
                    if (serverBroadcastSyncMethod != null) {
                        serverBroadcastSyncMethod.invoke(cap);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        String cmdTex = cleanTex.isEmpty() ? "-" : cleanTex;
        String safeModel = modelId.contains(" ") ? "\"" + modelId + "\"" : modelId;
        String safeTex = cmdTex.contains(" ") ? "\"" + cmdTex + "\"" : cmdTex;
        String cmd = "ysm model set " + player.getGameProfile().getName() + " " + safeModel + " " + safeTex + " true";
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                cmd
        );
    }
}
