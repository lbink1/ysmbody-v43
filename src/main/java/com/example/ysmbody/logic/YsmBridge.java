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
            if (YsmModelCatalog.isShopHiddenModel(modelId, displayName != null ? displayName : CLIENT_KNOWN_DISPLAY_NAMES.get(modelId))) {
                recordClientGoblinModel(modelId, texId);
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

    private static final Map<Player, String> DUMMY_APPLIED_MODEL_TEX =
            Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static boolean isEquivalentModelId(String target, String current) {
        if (target == null || current == null || current.isEmpty()) return false;
        if (target.equals(current)) return true;
        String tNorm = target.endsWith(".ysm") ? target.substring(0, target.length() - 4) : target;
        String cNorm = current.endsWith(".ysm") ? current.substring(0, current.length() - 4) : current;
        if (tNorm.equals(cNorm)) return true;
        if (cNorm.endsWith("/" + tNorm) || tNorm.endsWith("/" + cNorm)) return true;
        return false;
    }

    public static boolean updateClientPlayerYsm(Player player, String modelId, String textureId, String extraAnim, float partialTick, boolean freezeAnimation) {
        return updateClientPlayerYsm(player, modelId, textureId, extraAnim, partialTick, freezeAnimation, true);
    }

    public static boolean updateClientPlayerYsm(Player player, String modelId, String textureId, String extraAnim, float partialTick, boolean freezeAnimation, boolean shouldTick) {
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
            String currentTex = "";
            if (clientTextureIdField != null) {
                Object t = clientTextureIdField.get(cap);
                if (t instanceof String s) currentTex = normalizeTextureId(s);
            }
            Object loadedObj = clientLoadedModelField != null ? clientLoadedModelField.get(cap) : null;

            String desiredKey = targetModel + "|" + targetTex;
            String prevApplied = DUMMY_APPLIED_MODEL_TEX.get(player);
            boolean alreadyLoaded = loadedObj != null
                    && (desiredKey.equals(prevApplied) || isEquivalentModelId(targetModel, currentModel))
                    && ("default".equals(targetModel) || isLoadedNonDefault(cap));

            boolean modelChanged = !alreadyLoaded;
            if (modelChanged) {
                String[] texCandidates = targetTex.isEmpty() ? new String[]{"", "default"} : new String[]{targetTex, ""};
                String[] modelCandidates;
                if ("goblin".equalsIgnoreCase(targetModel) || "_goblin".equalsIgnoreCase(targetModel)) {
                    modelCandidates = new String[]{
                            targetModel, "_goblin", "goblin",
                            "custom/goblin", "auth/goblin", "default/goblin",
                            "custom/_goblin", "auth/_goblin", "default/_goblin",
                            "goblin.ysm", "custom/goblin.ysm", "auth/goblin.ysm"
                    };
                } else {
                    modelCandidates = targetModel.contains("/")
                            ? new String[]{targetModel}
                            : new String[]{targetModel, "custom/" + targetModel, "auth/" + targetModel, "default/" + targetModel};
                }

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
                if (loaded || "default".equals(targetModel)) {
                    DUMMY_APPLIED_MODEL_TEX.put(player, desiredKey);
                }
            } else if (!targetTex.isEmpty() && !targetTex.equals(currentTex) && !desiredKey.equals(prevApplied) && clientSetTextureMethod != null) {
                clientSetTextureMethod.invoke(cap, targetTex);
                DUMMY_APPLIED_MODEL_TEX.put(player, desiredKey);
            }

            if (extraAnim != null && !extraAnim.isEmpty() && !"idle".equals(extraAnim) && clientPlayExtraAnimMethod != null) {
                try {
                    clientPlayExtraAnimMethod.invoke(cap, extraAnim);
                } catch (Throwable ignoredAnim) {
                }
            }

            if (clientTickMethod != null && (modelChanged || (!freezeAnimation && shouldTick))) {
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

    private static volatile String clientGoblinModelId = "";
    private static volatile String clientGoblinTextureId = "-";
    private static volatile String clientGoblinHugModelId = "";
    private static volatile String clientGoblinHugTextureId = "-";

    private static boolean isGoblinHugVariantId(String modelId) {
        if (modelId == null) return false;
        String low = modelId.toLowerCase(java.util.Locale.ROOT);
        return low.contains("goblin") && (low.contains("hug") || low.contains("noweapon") || low.contains("no_weapon") || low.contains("unarmed"));
    }

    public static void recordClientGoblinModel(String modelId, String texId) {
        if (modelId == null || modelId.isBlank()) return;
        String cleanTex = (texId == null || texId.isBlank()) ? "-" : texId;
        if (isGoblinHugVariantId(modelId)) {
            if (clientGoblinHugModelId.isEmpty() || !"-".equals(cleanTex)) {
                clientGoblinHugModelId = modelId;
                if (!"-".equals(cleanTex)) {
                    clientGoblinHugTextureId = cleanTex;
                }
            }
            return;
        }
        if (clientGoblinModelId.isEmpty() || !"-".equals(cleanTex)) {
            clientGoblinModelId = modelId;
            if (!"-".equals(cleanTex)) {
                clientGoblinTextureId = cleanTex;
            }
        }
    }

    public static String getClientGoblinModelId() {
        if (clientGoblinModelId.isEmpty()) {
            getClientLoadedModelIds();
        }
        return clientGoblinModelId.isEmpty() ? "goblin" : clientGoblinModelId;
    }

    public static String getClientGoblinTextureId() {
        return clientGoblinTextureId == null || clientGoblinTextureId.isBlank() ? "-" : clientGoblinTextureId;
    }

    public static boolean hasClientGoblinHugModel() {
        if (clientGoblinHugModelId.isEmpty()) {
            getClientLoadedModelIds();
        }
        return !clientGoblinHugModelId.isEmpty();
    }

    public static String getClientGoblinHugModelId() {
        return hasClientGoblinHugModel() ? clientGoblinHugModelId : getClientGoblinModelId();
    }

    public static String getClientGoblinHugTextureId() {
        if (hasClientGoblinHugModel()) {
            return (clientGoblinHugTextureId == null || clientGoblinHugTextureId.isBlank()) ? "-" : clientGoblinHugTextureId;
        }
        return getClientGoblinTextureId();
    }

    private static final class CubeFilterHandle {
        final String boneName;
        final Object bone;
        final Field containerField;
        final boolean isList;
        final List<Object> originalListRef;
        final List<Object> allCubes;
        final List<Object> keptCubes;
        final Object originalArray;
        final Object keptArray;
        boolean mutatingListInPlace = false;

        CubeFilterHandle(String boneName, Object bone, Field containerField,
                         List<Object> originalListRef, List<Object> allCubes, List<Object> keptCubes) {
            this.boneName = boneName;
            this.bone = bone;
            this.containerField = containerField;
            this.isList = true;
            this.originalListRef = originalListRef;
            this.allCubes = allCubes;
            this.keptCubes = keptCubes;
            this.originalArray = null;
            this.keptArray = null;
        }

        CubeFilterHandle(String boneName, Object bone, Field containerField,
                         Object originalArray, Object keptArray) {
            this.boneName = boneName;
            this.bone = bone;
            this.containerField = containerField;
            this.isList = false;
            this.originalListRef = null;
            this.allCubes = null;
            this.keptCubes = null;
            this.originalArray = originalArray;
            this.keptArray = keptArray;
        }

        void applyHide(boolean hide) {
            try {
                if (isList) {
                    if (hide) {
                        try {
                            originalListRef.clear();
                            originalListRef.addAll(keptCubes);
                            mutatingListInPlace = true;
                        } catch (UnsupportedOperationException uoe) {
                            mutatingListInPlace = false;
                            containerField.set(bone, keptCubes);
                        }
                    } else {
                        if (mutatingListInPlace) {
                            originalListRef.clear();
                            originalListRef.addAll(allCubes);
                        } else {
                            containerField.set(bone, originalListRef);
                        }
                    }
                } else {
                    containerField.set(bone, hide ? keptArray : originalArray);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static final class WeaponBoneHandle {
        final Object bone;
        final List<CubeFilterHandle> cubeFilters = new ArrayList<>();
        Method setHiddenMethod;
        Field hiddenField;
        boolean savedHidden = false;

        WeaponBoneHandle(Object bone) {
            this.bone = bone;
        }
    }

    private static final Map<Object, List<WeaponBoneHandle>> GOBLIN_WEAPON_CACHE =
            Collections.synchronizedMap(new java.util.IdentityHashMap<>());
    private static volatile boolean loggedGoblinBonesOnce = false;

    private static boolean isCoreBodyBoneName(String low) {
        return low.equals("root") || low.equals("all") || low.equals("main")
                || low.equals("head") || low.equals("body") || low.equals("torso")
                || low.equals("chest") || low.equals("waist") || low.equals("pelvis")
                || low.equals("hip") || low.equals("hips") || low.equals("neck")
                || low.equals("leftarm") || low.equals("rightarm") || low.equals("left_arm") || low.equals("right_arm")
                || low.equals("leftleg") || low.equals("rightleg") || low.equals("left_leg") || low.equals("right_leg")
                || low.equals("lefthand") || low.equals("righthand") || low.equals("left_hand") || low.equals("right_hand")
                || low.equals("leftfoot") || low.equals("rightfoot") || low.equals("left_foot") || low.equals("right_foot")
                || low.equals("armr") || low.equals("arml") || low.equals("legr") || low.equals("legl")
                || low.equals("arm_r") || low.equals("arm_l") || low.equals("r_arm") || low.equals("l_arm")
                || low.equals("handr") || low.equals("handl") || low.equals("hand_r") || low.equals("hand_l")
                || low.contains("ear") || low.contains("eye") || low.contains("mouth") || low.contains("nose")
                || low.contains("hair") || low.contains("brow") || low.contains("tail")
                || low.contains("forearm") || low.contains("upperarm") || low.contains("shoulder")
                || low.contains("elbow") || low.contains("wrist") || low.contains("finger") || low.contains("thumb")
                || low.contains("thigh") || low.contains("calf") || low.contains("shin") || low.contains("knee")
                || low.contains("cloth") || low.contains("skirt") || low.contains("pant") || low.contains("shoe")
                || low.contains("sleeve") || low.contains("cuff") || low.contains("belt") || low.contains("loin")
                || low.contains("dick") || low.contains("penis") || low.contains("cock") || low.contains("crotch");
    }

    private static boolean isWeaponBoneName(String rawName) {
        if (rawName == null || rawName.isBlank()) return false;
        String low = rawName.trim().toLowerCase(java.util.Locale.ROOT);
        if (isCoreBodyBoneName(low)) return false;
        String[] kws = {
                "weapon", "sword", "dagger", "knife", "blade", "club", "stick", "axe", "hammer",
                "spear", "lance", "staff", "wand", "mace", "shield", "bow", "gun", "tool", "prop",
                "item", "locator", "pick", "scythe", "halberd", "katana", "bat", "cudgel", "rod",
                "wuqi", "jian", "dao", "fu", "bang", "chui", "dun", "gong", "mao",
                "武器", "剑", "刀", "斧", "棒", "杖", "盾", "匕首", "矛", "锤", "木棒", "道具"
        };
        for (String kw : kws) {
            if (low.contains(kw)) return true;
        }
        return false;
    }

    private static boolean isArmOrHandBoneName(String rawName) {
        if (rawName == null) return false;
        String low = rawName.trim().toLowerCase(java.util.Locale.ROOT);
        return low.contains("arm") || low.contains("hand") || low.contains("wrist")
                || low.contains("elbow") || low.contains("forearm") || low.contains("sleeve")
                || low.contains("手") || low.contains("臂") || low.contains("腕") || low.contains("袖");
    }

    private static String extractBoneName(Object bone) {
        if (bone == null) return null;
        try {
            for (Class<?> c = bone.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    if (f.getType() == String.class) {
                        f.setAccessible(true);
                        Object v = f.get(bone);
                        if (v instanceof String s && !s.isBlank() && s.length() <= 64) {
                            return s;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static List<Object> extractChildBones(Object bone) {
        List<Object> children = new ArrayList<>();
        if (bone == null) return children;
        Class<?> boneCls = bone.getClass();
        try {
            for (Class<?> c = boneCls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object v = f.get(bone);
                    if (v instanceof List<?> list && !list.isEmpty()) {
                        Object first = list.get(0);
                        if (first != null && (boneCls.isInstance(first) || first.getClass().isAssignableFrom(boneCls))) {
                            children.addAll(list);
                        }
                    } else if (v != null && v.getClass().isArray() && !v.getClass().getComponentType().isPrimitive()) {
                        Object[] arr = (Object[]) v;
                        if (arr.length > 0 && arr[0] != null && boneCls.isInstance(arr[0])) {
                            Collections.addAll(children, arr);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return children;
    }

    private static boolean extractVertexPoint(Object vertex, float[] outXyz) {
        if (vertex == null) return false;
        try {
            for (Class<?> c = vertex.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object val = f.get(vertex);
                    if (val instanceof org.joml.Vector3f v3f) {
                        outXyz[0] = v3f.x;
                        outXyz[1] = v3f.y;
                        outXyz[2] = v3f.z;
                        return true;
                    } else if (val instanceof net.minecraft.world.phys.Vec3 v3d) {
                        outXyz[0] = (float) v3d.x;
                        outXyz[1] = (float) v3d.y;
                        outXyz[2] = (float) v3d.z;
                        return true;
                    }
                }
            }
            // Fallback: 3 consecutive float fields (x, y, z) on vertex object
            float[] floats = new float[3];
            int count = 0;
            for (Class<?> c = vertex.getClass(); c != null && c != Object.class && count < 3; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    if (f.getType() == float.class) {
                        f.setAccessible(true);
                        floats[count++] = f.getFloat(vertex);
                        if (count == 3) break;
                    }
                }
            }
            if (count == 3) {
                outXyz[0] = floats[0];
                outXyz[1] = floats[1];
                outXyz[2] = floats[2];
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * 通过反射读取任意 YSM/GeckoLib/Bedrock Cube 的 3D 顶点包围盒: [minX, minY, minZ, maxX, maxY, maxZ]
     */
    private static float[] extractCubeBounds(Object cube) {
        if (cube == null) return null;
        if (cube instanceof String || cube instanceof Number || cube instanceof Boolean) return null;
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
        int vertexCount = 0;
        float[] tmp = new float[3];

        try {
            for (Class<?> c = cube.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object qContainer = f.get(cube);
                    List<Object> quads = toElementList(qContainer, 1, 12);
                    if (quads == null) continue;

                    for (Object quad : quads) {
                        if (quad == null) continue;
                        for (Class<?> qc = quad.getClass(); qc != null && qc != Object.class; qc = qc.getSuperclass()) {
                            for (Field qf : qc.getDeclaredFields()) {
                                if (java.lang.reflect.Modifier.isStatic(qf.getModifiers())) continue;
                                qf.setAccessible(true);
                                Object vContainer = qf.get(quad);
                                List<Object> verts = toElementList(vContainer, 3, 6);
                                if (verts == null) continue;
                                for (Object vert : verts) {
                                    if (extractVertexPoint(vert, tmp)) {
                                        if (Float.isFinite(tmp[0]) && Float.isFinite(tmp[1]) && Float.isFinite(tmp[2])) {
                                            if (tmp[0] < minX) minX = tmp[0];
                                            if (tmp[1] < minY) minY = tmp[1];
                                            if (tmp[2] < minZ) minZ = tmp[2];
                                            if (tmp[0] > maxX) maxX = tmp[0];
                                            if (tmp[1] > maxY) maxY = tmp[1];
                                            if (tmp[2] > maxZ) maxZ = tmp[2];
                                            vertexCount++;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        if (vertexCount >= 4) {
            return new float[]{minX, minY, minZ, maxX, maxY, maxZ};
        }
        return null;
    }

    private static List<Object> toElementList(Object container, int minSize, int maxSize) {
        if (container == null) return null;
        if (container instanceof List<?> list) {
            if (list.size() < minSize || list.size() > maxSize) return null;
            List<Object> out = new ArrayList<>(list.size());
            out.addAll(list);
            return out;
        }
        if (container.getClass().isArray() && !container.getClass().getComponentType().isPrimitive()) {
            Object[] arr = (Object[]) container;
            if (arr.length < minSize || arr.length > maxSize) return null;
            List<Object> out = new ArrayList<>(arr.length);
            Collections.addAll(out, arr);
            return out;
        }
        return null;
    }

    private static List<Field> findCubeContainerFields(Object bone) {
        List<Field> fields = new ArrayList<>();
        if (bone == null) return fields;
        Class<?> boneCls = bone.getClass();
        try {
            for (Class<?> c = boneCls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object val = f.get(bone);
                    if (val instanceof List<?> list && !list.isEmpty()) {
                        Object first = list.get(0);
                        if (first != null && !boneCls.isInstance(first) && extractCubeBounds(first) != null) {
                            fields.add(f);
                        }
                    } else if (val != null && val.getClass().isArray() && !val.getClass().getComponentType().isPrimitive()) {
                        Object[] arr = (Object[]) val;
                        if (arr.length > 0 && arr[0] != null && !boneCls.isInstance(arr[0]) && extractCubeBounds(arr[0]) != null) {
                            fields.add(f);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return fields;
    }

    private static WeaponBoneHandle buildFullBoneHideHandle(String boneName, Object bone) {
        WeaponBoneHandle h = new WeaponBoneHandle(bone);
        Class<?> boneCls = bone.getClass();
        try {
            for (Method m : boneCls.getMethods()) {
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class) {
                    String mn = m.getName().toLowerCase(java.util.Locale.ROOT);
                    if (mn.equals("sethidden") || mn.equals("setchildrenhidden") || mn.equals("setcubeshidden")) {
                        h.setHiddenMethod = m;
                        break;
                    }
                }
            }
            for (Class<?> c = boneCls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    String fn = f.getName().toLowerCase(java.util.Locale.ROOT);
                    if (f.getType() == boolean.class && (fn.equals("hidden") || fn.equals("ishidden") || fn.equals("dontrender"))) {
                        h.hiddenField = f;
                    }
                }
            }
            for (Field f : findCubeContainerFields(bone)) {
                Object val = f.get(bone);
                if (val instanceof List<?> rawList) {
                    @SuppressWarnings("unchecked")
                    List<Object> listRef = (List<Object>) rawList;
                    h.cubeFilters.add(new CubeFilterHandle(boneName, bone, f, listRef, new ArrayList<>(listRef), Collections.emptyList()));
                } else if (val != null && val.getClass().isArray()) {
                    Object emptyArr = java.lang.reflect.Array.newInstance(val.getClass().getComponentType(), 0);
                    h.cubeFilters.add(new CubeFilterHandle(boneName, bone, f, val, emptyArr));
                }
            }
        } catch (Throwable ignored) {
        }
        return h;
    }

    /**
     * 在手臂/手部骨骼内部执行方块（Cube）级过滤：
     * 找出作为手臂主体的方块，自动剔除向前/向后突出或伸出手外侧的武器方块，保留手臂与袖子本身。
     */
    private static WeaponBoneHandle buildArmCubeFilterHandle(String boneName, Object bone, Set<Integer> manualHideIndices, StringBuilder debugOut) {
        WeaponBoneHandle h = new WeaponBoneHandle(bone);
        try {
            for (Field f : findCubeContainerFields(bone)) {
                Object val = f.get(bone);
                List<Object> allCubes;
                boolean isList = val instanceof List<?>;
                if (isList) {
                    @SuppressWarnings("unchecked")
                    List<Object> listRef = (List<Object>) val;
                    allCubes = new ArrayList<>(listRef);
                } else if (val != null && val.getClass().isArray()) {
                    Object[] arr = (Object[]) val;
                    allCubes = new ArrayList<>(arr.length);
                    Collections.addAll(allCubes, arr);
                } else {
                    continue;
                }

                if (allCubes.size() <= 1 && (manualHideIndices == null || manualHideIndices.isEmpty())) {
                    if (debugOut != null && allCubes.size() == 1) {
                        float[] b = extractCubeBounds(allCubes.get(0));
                        if (b != null) {
                            debugOut.append(String.format("  [0] x[%.2f..%.2f] y[%.2f..%.2f] z[%.2f..%.2f] [KEPT-ONLY]\n",
                                    b[0], b[3], b[1], b[4], b[2], b[5]));
                        }
                    }
                    continue;
                }

                List<float[]> boundsList = new ArrayList<>(allCubes.size());
                for (Object cube : allCubes) {
                    boundsList.add(extractCubeBounds(cube));
                }

                Set<Integer> hiddenSet = new java.util.HashSet<>();
                if (manualHideIndices != null && !manualHideIndices.isEmpty()) {
                    hiddenSet.addAll(manualHideIndices);
                } else {
                    // 1. 选出最像手臂主体的核心方块（紧凑、偏竖直、Z 轴居中且靠近肩部/枢轴）
                    int armIdx = -1;
                    float bestScore = Float.NEGATIVE_INFINITY;
                    for (int i = 0; i < boundsList.size(); i++) {
                        float[] b = boundsList.get(i);
                        if (b == null) continue;
                        float dx = Math.max(1e-4F, b[3] - b[0]);
                        float dy = Math.max(1e-4F, b[4] - b[1]);
                        float dz = Math.max(1e-4F, b[5] - b[2]);
                        float cx = (b[0] + b[3]) * 0.5F;
                        float cz = (b[2] + b[5]) * 0.5F;
                        float xzMax = Math.max(dx, dz);
                        float xzMin = Math.min(dx, dz);
                        float xzRatio = xzMax / xzMin;

                        float score = 0.0F;
                        // 手臂主体在 Y 轴方向通常高于或接近 X/Z，且 X/Z 截面近似方形
                        if (dy >= xzMax * 0.75F) score += 20.0F;
                        if (xzRatio <= 1.85F) score += 15.0F;
                        else score -= xzRatio * 6.0F;
                        // 越靠近 Z=0 中心轴、越靠近上方（大 maxY）越可能是手臂而不是手上伸出的武器
                        score -= Math.abs(cz) * 4.0F;
                        score -= Math.abs(cx) * 0.8F;
                        score += b[4] * 1.2F;
                        score += Math.min(dx * dy * dz, 1000.0F) * 0.01F;
                        if (score > bestScore) {
                            bestScore = score;
                            armIdx = i;
                        }
                    }

                    if (armIdx >= 0 && boundsList.get(armIdx) != null) {
                        float[] a = boundsList.get(armIdx);
                        float aDx = Math.max(1e-4F, a[3] - a[0]);
                        float aDy = Math.max(1e-4F, a[4] - a[1]);
                        float aDz = Math.max(1e-4F, a[5] - a[2]);
                        float armThick = Math.max(aDx, aDz);
                        float zMargin = armThick * 0.45F;
                        float xMargin = armThick * 0.80F;
                        float yBelowMargin = Math.max(aDy * 0.25F, armThick * 0.65F);

                        for (int i = 0; i < boundsList.size(); i++) {
                            if (i == armIdx) continue;
                            float[] b = boundsList.get(i);
                            if (b == null) continue;
                            float cDx = Math.max(1e-4F, b[3] - b[0]);
                            float cDy = Math.max(1e-4F, b[4] - b[1]);
                            float cDz = Math.max(1e-4F, b[5] - b[2]);

                            boolean protrudesZ = (b[2] < a[2] - zMargin) || (b[5] > a[5] + zMargin);
                            boolean elongatedZ = (cDz > armThick * 1.40F) && (cDz > cDy * 1.10F);
                            boolean hangsBelowHand = (b[1] < a[1] - yBelowMargin);
                            boolean protrudesX = (b[0] < a[0] - xMargin) || (b[3] > a[3] + xMargin);

                            if (protrudesZ || elongatedZ || hangsBelowHand || protrudesX) {
                                hiddenSet.add(i);
                            }
                        }
                    }
                }

                List<Object> kept = new ArrayList<>(allCubes.size());
                for (int i = 0; i < allCubes.size(); i++) {
                    boolean hideThis = hiddenSet.contains(i);
                    if (!hideThis) {
                        kept.add(allCubes.get(i));
                    }
                    if (debugOut != null) {
                        float[] b = boundsList.get(i);
                        if (b != null) {
                            debugOut.append(String.format("  [%d] x[%.2f..%.2f] y[%.2f..%.2f] z[%.2f..%.2f] sz(%.2fx%.2fx%.2f) %s\n",
                                    i, b[0], b[3], b[1], b[4], b[2], b[5],
                                    b[3] - b[0], b[4] - b[1], b[5] - b[2],
                                    hideThis ? "[HIDDEN]" : "[KEPT]"));
                        }
                    }
                }

                if (!hiddenSet.isEmpty()) {
                    if (isList) {
                        @SuppressWarnings("unchecked")
                        List<Object> listRef = (List<Object>) val;
                        h.cubeFilters.add(new CubeFilterHandle(boneName, bone, f, listRef, allCubes, kept));
                    } else {
                        Object keptArr = java.lang.reflect.Array.newInstance(val.getClass().getComponentType(), kept.size());
                        for (int k = 0; k < kept.size(); k++) {
                            java.lang.reflect.Array.set(keptArr, k, kept.get(k));
                        }
                        h.cubeFilters.add(new CubeFilterHandle(boneName, bone, f, val, keptArr));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return h;
    }

    /**
     * 读取可选的手动覆写文件 config/ysmbody_goblin_hide.txt
     * 格式每行一条：
     *   BoneName              -> 隐藏整个骨骼
     *   BoneName:0,1,3,4      -> 仅隐藏该骨骼内指定编号的方块
     */
    private static Map<String, Set<Integer>> loadManualGoblinHideRules() {
        Map<String, Set<Integer>> rules = new LinkedHashMap<>();
        try {
            Path cfg = FMLPaths.CONFIGDIR.get().resolve("ysmbody_goblin_hide.txt");
            if (!Files.isRegularFile(cfg)) return rules;
            for (String rawLine : Files.readAllLines(cfg)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int colon = line.indexOf(':');
                if (colon < 0) {
                    rules.put(line.toLowerCase(java.util.Locale.ROOT), Collections.emptySet());
                } else {
                    String bName = line.substring(0, colon).trim().toLowerCase(java.util.Locale.ROOT);
                    String idxPart = line.substring(colon + 1).trim();
                    Set<Integer> idxSet = new java.util.HashSet<>();
                    for (String tok : idxPart.split("[,\\s]+")) {
                        if (!tok.isEmpty()) {
                            try {
                                idxSet.add(Integer.parseInt(tok));
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                    if (!bName.isEmpty() && !idxSet.isEmpty()) {
                        rules.put(bName, idxSet);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return rules;
    }

    private static void collectBoneSubtree(Object rootBone, java.util.IdentityHashMap<Object, Boolean> outSet, int depth) {
        if (rootBone == null || depth > 10 || outSet.containsKey(rootBone)) return;
        outSet.put(rootBone, Boolean.TRUE);
        for (Object child : extractChildBones(rootBone)) {
            collectBoneSubtree(child, outSet, depth + 1);
        }
    }

    private static void scanForBoneNodes(Object obj, int depth, java.util.IdentityHashMap<Object, Boolean> visited,
                                         Map<String, Object> namedBones) {
        if (obj == null || depth > 10 || visited.containsKey(obj)) return;
        Class<?> cls = obj.getClass();
        String clsName = cls.getName();
        if (cls.isPrimitive() || clsName.startsWith("java.lang.") || clsName.startsWith("net.minecraft.")
                || clsName.startsWith("org.joml.")) {
            return;
        }
        visited.put(obj, Boolean.TRUE);

        if (obj instanceof Map<?, ?> map) {
            if (map.size() <= 2000) {
                for (Map.Entry<?, ?> e : map.entrySet()) {
                    if (e.getKey() instanceof String k && e.getValue() != null
                            && !(e.getValue() instanceof String) && !(e.getValue() instanceof Number)) {
                        if (!findCubeContainerFields(e.getValue()).isEmpty() || !extractChildBones(e.getValue()).isEmpty()) {
                            namedBones.putIfAbsent(k, e.getValue());
                        }
                    }
                    scanForBoneNodes(e.getValue(), depth + 1, visited, namedBones);
                }
            }
            return;
        }
        if (obj instanceof java.util.Collection<?> col) {
            if (col.size() <= 2000) {
                for (Object item : col) {
                    scanForBoneNodes(item, depth + 1, visited, namedBones);
                }
            }
            return;
        }
        if (cls.isArray()) {
            if (!cls.getComponentType().isPrimitive()) {
                Object[] arr = (Object[]) obj;
                if (arr.length <= 2000) {
                    for (Object item : arr) {
                        scanForBoneNodes(item, depth + 1, visited, namedBones);
                    }
                }
            }
            return;
        }

        String maybeName = extractBoneName(obj);
        if (maybeName != null && !maybeName.isBlank()
                && (!findCubeContainerFields(obj).isEmpty() || !extractChildBones(obj).isEmpty())) {
            namedBones.putIfAbsent(maybeName, obj);
        }

        for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(obj);
                    if (v != null) {
                        scanForBoneNodes(v, depth + 1, visited, namedBones);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static List<WeaponBoneHandle> findOrBuildWeaponHandles(Object loadedModel) {
        if (loadedModel == null) return Collections.emptyList();
        List<WeaponBoneHandle> cached = GOBLIN_WEAPON_CACHE.get(loadedModel);
        if (cached != null) return cached;

        Map<String, Object> namedBones = new LinkedHashMap<>();
        scanForBoneNodes(loadedModel, 0, new java.util.IdentityHashMap<>(), namedBones);
        Map<String, Set<Integer>> manualRules = loadManualGoblinHideRules();

        List<WeaponBoneHandle> handles = new ArrayList<>();
        java.util.IdentityHashMap<Object, Boolean> fullyHiddenBones = new java.util.IdentityHashMap<>();
        List<String> summaryLogs = new ArrayList<>();
        StringBuilder cubeDump = new StringBuilder();

        if (!manualRules.isEmpty()) {
            for (Map.Entry<String, Object> e : namedBones.entrySet()) {
                String low = e.getKey().trim().toLowerCase(java.util.Locale.ROOT);
                if (!manualRules.containsKey(low)) continue;
                Set<Integer> idxs = manualRules.get(low);
                if (idxs.isEmpty()) {
                    collectBoneSubtree(e.getValue(), fullyHiddenBones, 0);
                    summaryLogs.add(e.getKey() + "(FULL)");
                } else {
                    cubeDump.append("Bone '").append(e.getKey()).append("' (manual):\n");
                    WeaponBoneHandle ch = buildArmCubeFilterHandle(e.getKey(), e.getValue(), idxs, cubeDump);
                    if (!ch.cubeFilters.isEmpty()) {
                        handles.add(ch);
                        summaryLogs.add(e.getKey() + idxs);
                    }
                }
            }
        } else {
            // Tier 1: Explicit weapon bones (if any)
            for (Map.Entry<String, Object> e : namedBones.entrySet()) {
                if (isWeaponBoneName(e.getKey())) {
                    collectBoneSubtree(e.getValue(), fullyHiddenBones, 0);
                    summaryLogs.add(e.getKey() + "(BONE)");
                }
            }

            // Tier 2: Non-core child bones under arm/hand bones
            for (Map.Entry<String, Object> e : namedBones.entrySet()) {
                if (isArmOrHandBoneName(e.getKey())) {
                    for (Object child : extractChildBones(e.getValue())) {
                        String cn = extractBoneName(child);
                        if (cn != null && !isCoreBodyBoneName(cn.trim().toLowerCase(java.util.Locale.ROOT))) {
                            collectBoneSubtree(child, fullyHiddenBones, 0);
                            summaryLogs.add(cn + "(CHILD)");
                        }
                    }
                }
            }

            // Tier 3: Cube-level weapon filtering inside arm/hand bones (for weapons baked directly into arm bones!)
            boolean foundAnyArmBone = false;
            for (Map.Entry<String, Object> e : namedBones.entrySet()) {
                if (fullyHiddenBones.containsKey(e.getValue())) continue;
                if (isArmOrHandBoneName(e.getKey())) {
                    foundAnyArmBone = true;
                    cubeDump.append("Bone '").append(e.getKey()).append("':\n");
                    WeaponBoneHandle ch = buildArmCubeFilterHandle(e.getKey(), e.getValue(), null, cubeDump);
                    if (!ch.cubeFilters.isEmpty()) {
                        handles.add(ch);
                        summaryLogs.add(e.getKey() + "(CUBES)");
                    }
                }
            }

            // Fallback dump: if no arm bone names matched (e.g. generic bone1/bone2), log all multi-cube bones
            if (!foundAnyArmBone) {
                for (Map.Entry<String, Object> e : namedBones.entrySet()) {
                    if (fullyHiddenBones.containsKey(e.getValue())) continue;
                    cubeDump.append("Bone '").append(e.getKey()).append("':\n");
                    buildArmCubeFilterHandle(e.getKey(), e.getValue(), Collections.emptySet(), cubeDump);
                }
            }
        }

        for (Object b : fullyHiddenBones.keySet()) {
            String bn = extractBoneName(b);
            WeaponBoneHandle h = buildFullBoneHideHandle(bn == null ? "?" : bn, b);
            if (!h.cubeFilters.isEmpty() || h.setHiddenMethod != null || h.hiddenField != null) {
                handles.add(h);
            }
        }

        if (!loggedGoblinBonesOnce && !namedBones.isEmpty()) {
            loggedGoblinBonesOnce = true;
            LOGGER.info("[YsmBody] Goblin YSM bones discovered ({}): {} | weapon-hidden ({}): {}",
                    namedBones.size(), namedBones.keySet(), summaryLogs.size(), summaryLogs);
            if (!cubeDump.isEmpty()) {
                LOGGER.info("[YsmBody] Goblin cube layout:\n{}", cubeDump);
            }
        }

        GOBLIN_WEAPON_CACHE.put(loadedModel, handles);
        return handles;
    }

    public static void setGoblinWeaponBonesHidden(Player dummy, boolean hide) {
        initClient();
        if (clientGetOptionalMethod == null || clientLoadedModelField == null || dummy == null) return;
        try {
            Optional<?> opt = (Optional<?>) clientGetOptionalMethod.invoke(null, dummy);
            if (opt == null || opt.isEmpty()) return;
            Object cap = opt.get();
            Object loadedModel = clientLoadedModelField.get(cap);
            if (loadedModel == null) return;

            List<WeaponBoneHandle> handles = findOrBuildWeaponHandles(loadedModel);
            for (WeaponBoneHandle h : handles) {
                if (h.setHiddenMethod != null) {
                    try {
                        h.setHiddenMethod.invoke(h.bone, hide);
                    } catch (Throwable ignored) {
                    }
                }
                if (h.hiddenField != null) {
                    try {
                        if (hide) {
                            h.savedHidden = h.hiddenField.getBoolean(h.bone);
                            h.hiddenField.setBoolean(h.bone, true);
                        } else {
                            h.hiddenField.setBoolean(h.bone, h.savedHidden);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                for (CubeFilterHandle cf : h.cubeFilters) {
                    cf.applyHide(hide);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
