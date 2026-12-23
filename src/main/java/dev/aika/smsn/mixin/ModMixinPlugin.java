package dev.aika.smsn.mixin;

import dev.aika.smsn.SMSN;
import dev.aika.smsn.patch.PatchRegistry;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ModMixinPlugin implements IMixinConfigPlugin {
    private static final String SCREEN_MIXIN = "dev.aika.smsn.mixin.client.ScreenMixin";

    private String mixinPrefix;
    private PatchRegistry patches;

    @Override
    public void onLoad(String mixinPackage) {
        mixinPrefix = mixinPackage + ".";
        patches = SMSN.preInit();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return SCREEN_MIXIN.equals(mixinClassName) || patches.mixinClasses().contains(mixinClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        // Mixin skips shouldApplyMixin for dynamic entries, so the registry already filters them.
        var classes = patches.mixinClasses();
        List<String> mixins = new ArrayList<>(classes.size());
        for (String name : classes) {
            if (name.startsWith(mixinPrefix)) mixins.add(name.substring(mixinPrefix.length()));
        }
        return mixins;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        patches.apply(mixinClassName, targetClass);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        patches.mixinApplied(mixinClassName);
    }
}
