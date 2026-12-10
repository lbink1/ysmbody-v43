package com.example.ysmbody.logic;

import com.example.ysmbody.data.ShopSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class YsmModelCatalog {
    public record ModelEntry(String modelId, String textureId) {}

    public static final String FAILED_MARKER = "__FAILED__";

    private static final Map<String, String> RUNTIME_DISCOVERED_MODELS = new ConcurrentHashMap<>();
    private static final Set<String> REJECTED_MODEL_IDS = ConcurrentHashMap.newKeySet();
    private static final Set<String> NON_MODEL_KEYWORDS = Set.of(
            "idle", "walk", "run", "sneak", "sneaking", "swim", "swimming",
            "fly", "flying", "elytra", "jump", "sit", "sleep", "sleeping",
            "climb", "climbing", "ride", "riding", "boat", "attack",
            "use_mainhand", "use_offhand", "swing_hand", "hurt", "death", "die",
            "gui", "head", "body", "left_arm", "right_arm", "left_leg", "right_leg",
            "root", "all", "main", "arm", "armor", "tac", "tacz", "gun", "arrow"
    );
    private static List<ModelEntry> cachedModels = null;
    private static long lastScanMs = 0L;

    private static String stripModelKey(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.ROOT);
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0) s = s.substring(slash + 1);
        int colon = s.lastIndexOf(':');
        if (colon >= 0) s = s.substring(colon + 1);
        if (s.endsWith(".ysm")) s = s.substring(0, s.length() - 4);
        return s;
    }

    private static boolean isGoblinOrUnknownModel(String raw) {
        if (raw == null || raw.isBlank()) return false;
        String low = raw.trim().toLowerCase(Locale.ROOT);
        String stripped = stripModelKey(raw);
        return "goblin".equals(stripped)
                || "_goblin".equals(stripped)
                || "0401_minecraft_unknown-".equals(stripped)
                || low.contains("goblin.ysm")
                || low.contains("0401_minecraft_unknown-.ysm")
                || low.contains("0401_minecraft_unknown-");
    }

    public static boolean isShopHiddenModel(String modelId, String displayName) {
        if (modelId != null && !modelId.isBlank()) {
            String low = modelId.trim().toLowerCase(Locale.ROOT);
            String stripped = stripModelKey(modelId);
            if ("goblin".equals(stripped) || "_goblin".equals(stripped)
                    || low.endsWith("goblin.ysm") || low.contains("goblin")) {
                return true;
            }
        }
        if (displayName != null && !displayName.isBlank()) {
            String lowDisp = displayName.trim().toLowerCase(Locale.ROOT);
            String strippedDisp = stripModelKey(displayName);
            if ("goblin".equals(strippedDisp) || "_goblin".equals(strippedDisp)
                    || lowDisp.contains("goblin")) {
                return true;
            }
        }
        return false;
    }

    public static boolean isHollowExcludedModel(String modelId, String displayName) {
        return isGoblinOrUnknownModel(modelId) || isGoblinOrUnknownModel(displayName);
    }

    public static void registerDiscoveredModels(Map<String, String> models) {
        if (models == null || models.isEmpty()) return;
        boolean changed = false;
        for (Map.Entry<String, String> e : models.entrySet()) {
            String m = e.getKey();
            if (m == null || m.isBlank() || "default".equals(m)) continue;
            String val = e.getValue();
            if (FAILED_MARKER.equals(val)) {
                boolean newlyRejected = REJECTED_MODEL_IDS.add(m);
                boolean removed = RUNTIME_DISCOVERED_MODELS.remove(m) != null;
                if (newlyRejected || removed) {
                    changed = true;
                }
                continue;
            }
            if (REJECTED_MODEL_IDS.contains(m) || isHollowExcludedModel(m, null) || !isValidModelIdCandidate(m)) {
                continue;
            }
            String tex = (val == null || val.isBlank()) ? "-" : val;
            String prev = RUNTIME_DISCOVERED_MODELS.get(m);
            if (prev == null || (!"-".equals(tex) && !tex.equals(prev))) {
                RUNTIME_DISCOVERED_MODELS.put(m, tex);
                changed = true;
            }
        }
        if (changed) {
            lastScanMs = 0L;
        }
    }

    public static boolean hasVerifiedModels() {
        return !RUNTIME_DISCOVERED_MODELS.isEmpty();
    }

    public static boolean isRuntimeVerifiedIfAvailable(String modelId) {
        if (modelId == null || modelId.isBlank() || "default".equals(modelId)) return false;
        if (REJECTED_MODEL_IDS.contains(modelId) || isHollowExcludedModel(modelId, null)) return false;
        if (RUNTIME_DISCOVERED_MODELS.isEmpty()) return true;
        return RUNTIME_DISCOVERED_MODELS.containsKey(modelId);
    }

    public static ModelEntry pickRandomModel(ServerLevel level) {
        List<ModelEntry> pool = getAvailableModels(level);
        if (pool.isEmpty()) {
            return new ModelEntry("default", "-");
        }
        return pool.get(level.random.nextInt(pool.size()));
    }

    public static synchronized List<ModelEntry> getAvailableModels(ServerLevel level) {
        long now = System.currentTimeMillis();
        boolean hasRealCached = cachedModels != null && cachedModels.stream().anyMatch(m -> !"default".equals(m.modelId()));
        if (hasRealCached && (now - lastScanMs) < 15_000L) {
            return cachedModels;
        }
        lastScanMs = now;
        Map<String, String> found = new LinkedHashMap<>(RUNTIME_DISCOVERED_MODELS);
        scanYsmInternalRegistry(found);

        try {
            if (level != null) {
                ShopSavedData shop = ShopSavedData.get(level);
                for (String m : shop.getPurchasedOwners().keySet()) {
                    if (m != null && !m.isBlank() && !"default".equals(m)) {
                        found.putIfAbsent(m, "-");
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        found.keySet().removeIf(k -> isHollowExcludedModel(k, null) || REJECTED_MODEL_IDS.contains(k));

        if (found.size() > 1) {
            found.remove("default");
        }

        if (found.isEmpty()) {
            try {
                Path gameDir = FMLPaths.GAMEDIR.get();
                Path[] candidateDirs = new Path[]{
                        gameDir.resolve("yes_steve_model").resolve("custom"),
                        gameDir.resolve("yes_steve_model").resolve("auth"),
                        gameDir.resolve("config").resolve("yes_steve_model").resolve("custom"),
                        gameDir.resolve("config").resolve("yes_steve_model").resolve("auth")
                };
                for (Path dir : candidateDirs) {
                    if (Files.isDirectory(dir)) {
                        scanDirRecursive(dir, 0, 2, found);
                    }
                }
                found.keySet().removeIf(k -> isHollowExcludedModel(k, null) || REJECTED_MODEL_IDS.contains(k));
            } catch (Throwable ignored) {
            }
        }

        if (found.isEmpty()) {
            found.put("default", "-");
        }

        List<ModelEntry> result = new ArrayList<>(found.size());
        for (Map.Entry<String, String> e : found.entrySet()) {
            result.add(new ModelEntry(e.getKey(), e.getValue()));
        }
        cachedModels = result;
        return cachedModels;
    }

    private static void scanYsmInternalRegistry(Map<String, String> out) {
        // On DEDICATED_SERVER, scanning yes_steve_model classes via Class.forName triggers RuntimeDistCleaner
        // errors for client-only Screen/Renderer classes; server model pools use synced client models,
        // ShopSavedData, and local model directories instead.
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer()) {
            return;
        }
        try {
            IModFileInfo modInfo = ModList.get().getModFileById("yes_steve_model");
            if (modInfo != null) {
                ModFileScanData scanData = modInfo.getFile().getScanResult();
                for (ModFileScanData.ClassData cd : scanData.getClasses()) {
                    String clsName = cd.clazz().getClassName();
                    if (clsName.startsWith("com.elfmcys.yesstevemodel.")) {
                        try {
                            Class<?> cls = Class.forName(clsName, false, YsmModelCatalog.class.getClassLoader());
                            extractMapsFromClassOrSingletons(cls, out);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void extractMapsFromClassOrSingletons(Class<?> cls, Map<String, String> out) {
        try {
            boolean isDedicatedServer = net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer();
            for (Field f : cls.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers())) continue;
                String fType = f.getType().getName();
                if (isDedicatedServer && (fType.startsWith("net.minecraft.client.")
                        || fType.startsWith("com.mojang.blaze3d.")
                        || (!fType.startsWith("java.") && fType.startsWith("com.elfmcys.yesstevemodel.")))) {
                    // On dedicated server, only inspect Map fields or known registry containers safely
                    if (!Map.class.isAssignableFrom(f.getType())) {
                        continue;
                    }
                }
                try {
                    f.setAccessible(true);
                    Object val = f.get(null);
                    if (val instanceof Map<?, ?> map) {
                        collectModelKeysFromMap(map, out);
                    } else if (val != null && val.getClass().getName().startsWith("com.elfmcys.yesstevemodel.")) {
                        if (!isDedicatedServer) {
                            for (Field inner : val.getClass().getDeclaredFields()) {
                                try {
                                    inner.setAccessible(true);
                                    Object innerVal = inner.get(val);
                                    if (innerVal instanceof Map<?, ?> innerMap) {
                                        collectModelKeysFromMap(innerMap, out);
                                    }
                                } catch (Throwable ignoredInner) {
                                }
                            }
                        }
                    }
                } catch (Throwable ignoredField) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void collectModelKeysFromMap(Map<?, ?> map, Map<String, String> out) {
        if (map == null || map.isEmpty() || map.size() > 5000) return;
        int validValueCount = 0;
        int checked = 0;
        int animKeywordHits = 0;
        int resourcePathHits = 0;
        int keySamples = 0;

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object v = entry.getValue();
            if (v != null && checked < 8) {
                checked++;
                if (v.getClass().getName().startsWith("com.elfmcys.yesstevemodel.")) {
                    validValueCount++;
                }
            }
            Object k = entry.getKey();
            String ks = null;
            if (k instanceof String s) {
                ks = s;
            } else if (k != null && k.getClass().getName().contains("ResourceLocation")) {
                ks = k.toString();
            }
            if (ks != null && keySamples < 20) {
                keySamples++;
                String low = ks.trim().toLowerCase(Locale.ROOT);
                if (NON_MODEL_KEYWORDS.contains(low) || low.startsWith("extra") || low.startsWith("parallel")) {
                    animKeywordHits++;
                }
                if (low.endsWith(".png") || low.endsWith(".json") || low.endsWith(".ogg") || low.endsWith(".wav")
                        || low.endsWith(".molang") || low.endsWith(".js") || low.endsWith(".lua")
                        || low.contains("textures/") || low.contains("animations/") || low.contains("sounds/")
                        || low.startsWith("animation.") || low.startsWith("controller.")) {
                    resourcePathHits++;
                }
            }
            if (checked >= 8 && keySamples >= 20) break;
        }
        if (validValueCount == 0) return;
        if (animKeywordHits >= 2) return;
        if (keySamples > 0 && resourcePathHits * 2 >= keySamples) return;

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object k = entry.getKey();
            String keyStr = null;
            if (k instanceof String s) {
                keyStr = s;
            } else if (k != null && k.getClass().getName().contains("ResourceLocation")) {
                keyStr = k.toString();
            }
            if (keyStr != null && !REJECTED_MODEL_IDS.contains(keyStr) && isValidModelIdCandidate(keyStr)) {
                out.putIfAbsent(keyStr, "-");
            }
        }
    }

    private static void collectModelKeysFromCollection(Collection<?> col, Map<String, String> out) {
        if (col == null || col.isEmpty()) return;
        for (Object item : col) {
            String keyStr = null;
            if (item instanceof String s) {
                keyStr = s;
            } else if (item != null && item.getClass().getName().contains("ResourceLocation")) {
                keyStr = item.toString();
            }
            if (keyStr != null && isValidModelIdCandidate(keyStr)) {
                out.putIfAbsent(keyStr, "-");
            }
        }
    }

    private static boolean isValidModelIdCandidate(String s) {
        if (s == null || s.isBlank() || "default".equals(s)) return false;
        String trimmed = s.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (NON_MODEL_KEYWORDS.contains(lower)) return false;
        if (lower.matches("^(extra|parallel)\\d+$")) return false;
        if (lower.endsWith(".png") || lower.endsWith(".json") || lower.endsWith(".ogg") || lower.endsWith(".wav")
                || lower.endsWith(".class") || lower.endsWith(".mcmeta") || lower.endsWith(".molang")
                || lower.endsWith(".js") || lower.endsWith(".lua") || lower.endsWith(".txt") || lower.endsWith(".bbmodel")
                || lower.endsWith(".cfg") || lower.endsWith(".toml") || lower.endsWith(".yml") || lower.endsWith(".yaml")) {
            return false;
        }
        if (lower.contains(".geo") || lower.contains(".animation")
                || lower.startsWith("animation.") || lower.startsWith("controller.")
                || lower.contains("textures/") || lower.contains("animations/")
                || lower.contains("models/") || lower.contains("sounds/")) {
            return false;
        }
        if (trimmed.contains("\\") || lower.startsWith("minecraft:") || lower.startsWith("neoforge:") || lower.startsWith("ysmbody:")) return false;
        if (trimmed.contains(" ") && trimmed.length() > 40) return false;
        if (trimmed.length() == 36 && trimmed.charAt(8) == '-' && trimmed.charAt(13) == '-') return false;
        return true;
    }

    private static void scanDirRecursive(Path dir, int depth, int maxDepth, Map<String, String> out) {
        if (depth > maxDepth || !Files.isDirectory(dir)) return;
        String parentFolder = dir.getFileName() != null ? dir.getFileName().toString() : "";
        if (parentFolder.equalsIgnoreCase("cache") || parentFolder.equalsIgnoreCase("export")
                || parentFolder.equalsIgnoreCase("backup") || parentFolder.equalsIgnoreCase("default")) {
            return;
        }
        boolean isCategoryFolder = parentFolder.equalsIgnoreCase("custom") || parentFolder.equalsIgnoreCase("auth");
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path entry : stream) {
                String name = entry.getFileName().toString();
                if (name.startsWith(".")) continue;
                String lower = name.toLowerCase();
                if (Files.isDirectory(entry)) {
                    if (isModelFolder(entry)) {
                        String tex = findFirstTextureInFolder(entry);
                        out.putIfAbsent(name, tex);
                        if (isCategoryFolder) {
                            out.putIfAbsent(parentFolder + "/" + name, tex);
                        }
                    } else {
                        scanDirRecursive(entry, depth + 1, maxDepth, out);
                    }
                } else if (lower.endsWith(".ysm") || lower.endsWith(".zip")) {
                    String id = name.substring(0, name.length() - 4);
                    if (!id.isBlank() && !"default".equals(id)) {
                        out.putIfAbsent(id, "-");
                        if (isCategoryFolder) {
                            out.putIfAbsent(parentFolder + "/" + id, "-");
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean isModelFolder(Path folder) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path f : stream) {
                String n = f.getFileName().toString().toLowerCase();
                if (n.equals("ysm.json") || n.equals("info.json") || n.endsWith(".geo.json") || n.endsWith(".animation.json")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static String findFirstTextureInFolder(Path folder) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path f : stream) {
                String n = f.getFileName().toString();
                if (n.toLowerCase().endsWith(".png") && !n.equalsIgnoreCase("icon.png")) {
                    return n.substring(0, n.length() - 4);
                }
            }
        } catch (Throwable ignored) {
        }
        return "-";
    }
}
