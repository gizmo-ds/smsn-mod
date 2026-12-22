package dev.aika.smsn.mixin;

import dev.aika.smsn.api.ModPlatform;
import lombok.Getter;

import java.util.*;

public class ModMixinManager {
    @Getter
    private final Set<ModMixinInfo> mixinInfos = new LinkedHashSet<>();
    @Getter
    private final Map<String, Set<String>> entries = new TreeMap<>();
    private final Map<String, Set<String>> configMods = new HashMap<>();

    public void addInfo(ModMixinInfo... infos) {
        Collections.addAll(mixinInfos, infos);
        for (ModMixinInfo info : infos) {
            entries.computeIfAbsent(info.modId(), key -> new LinkedHashSet<>()).addAll(info.mixinClasses());
        }
    }

    public void addPatch(String modId, String id) {
        entries.computeIfAbsent(modId, key -> new LinkedHashSet<>()).add(id);
    }

    public void addRuleConfig(String configName, String modId) {
        configMods.computeIfAbsent(configName, key -> new HashSet<>()).add(modId);
    }

    public boolean isConfigVisible(String configName) {
        Set<String> mods = configMods.get(configName);
        return mods == null || mods.stream().anyMatch(ModPlatform::isModLoaded);
    }

    public List<ModMixinInfo> getByMixinClass(String mixinClassName) {
        return mixinInfos.stream()
                .filter(info -> info.mixinClasses().contains(mixinClassName))
                .toList();
    }
}
