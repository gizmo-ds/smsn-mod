package dev.aika.smsn.mixin;

import dev.aika.smsn.SMSN;
import dev.aika.smsn.api.ModPlatform;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ModMixinPlugin implements IMixinConfigPlugin {
    private static final Logger log = SMSN.LOGGER;
    private static final Marker marker = MarkerFactory.getMarker("ModMixinPlugin");
    private static final String SCREEN_MIXIN = "dev.aika.smsn.mixin.client.ScreenMixin";

    private String mixinPrefix;

    @Override
    public void onLoad(String mixinPackage) {
        this.mixinPrefix = mixinPackage + ".";
        SMSN.preInit();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (SCREEN_MIXIN.equals(mixinClassName)) return true;

        final List<ModMixinInfo> infos = SMSN.MixinManager.getByMixinClass(mixinClassName);
        if (infos != null && !infos.isEmpty())
            return infos.stream().anyMatch(info -> info.shouldApply(mixinClassName));

        log.warn(marker, "Unknown mixin class: {}", mixinClassName);
        return false;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        final boolean isClient = ModPlatform.isClient();
        final List<String> mixins = new ArrayList<>();
        for (ModMixinInfo info : SMSN.MixinManager.getMixinInfos()) {
            if (!info.isModLoaded()) continue;
            for (String mixinClass : info.mixinClasses()) {
                if (info.isClientOnly(mixinClass) && !isClient) continue;
                if (mixinClass.startsWith(mixinPrefix)) {
                    mixins.add(mixinClass.substring(mixinPrefix.length()));
                }
            }
        }
        return mixins;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
