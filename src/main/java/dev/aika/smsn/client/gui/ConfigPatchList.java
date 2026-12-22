package dev.aika.smsn.client.gui;

import dev.aika.smsn.annotation.PatchList;
import dev.aika.smsn.api.ModPlatform;
import dev.aika.smsn.mixin.ModMixinManager;
import dev.aika.smsn.utils.ComponentUtils;
import lombok.SneakyThrows;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.lang.reflect.Field;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

public final class ConfigPatchList {
    private ConfigPatchList() {
    }

    @SneakyThrows
    @SuppressWarnings("unchecked")
    public static void create(ModMixinManager mixinManager, ComponentBuilder componentBuilder, Field field,
                              String categoryKey, Supplier<ConfigCategory> categoryFactory) {
        field.setAccessible(true);
        final Set<String> disabledPatches = (Set<String>) field.get(componentBuilder.getConfigObject());
        final String modId = componentBuilder.getModId();
        final String key = "config." + modId + "." + categoryKey;
        final String mixinPrefix = field.getAnnotation(PatchList.class).prefix();
        final var builder = componentBuilder.getEntryBuilder();
        ConfigCategory category = null;
        for (var entry : mixinManager.getEntries().entrySet()) {
            final String targetMod = entry.getKey();
            if (!ModPlatform.isModLoaded(targetMod)) continue;
            if (category == null) category = categoryFactory.get();
            final var subTitle = Objects.requireNonNull(ComponentUtils.createWithFallback(
                    String.format("%s.mod.%s", modId, targetMod),
                    "modmenu.nameTranslation." + targetMod,
                    ComponentUtils.literal(ModPlatform.getModName(targetMod)),
                    ComponentUtils.literal(targetMod)
            )).withStyle(Style.EMPTY.applyFormat(ChatFormatting.BOLD));
            category.addEntry(
                    builder.startTextDescription(subTitle)
                            .setTooltip(Component.translatable(key + ".modIdTooltip", targetMod))
                            .build()
            );
            for (String patchId : entry.getValue()) {
                final String shortName = patchId.startsWith(mixinPrefix)
                        ? patchId.substring(mixinPrefix.length()) : patchId;
                category.addEntry(
                        builder.startBooleanToggle(Component.literal(shortName), !disabledPatches.contains(patchId))
                                .setSaveConsumer(enabled -> {
                                    if (enabled) disabledPatches.remove(patchId);
                                    else disabledPatches.add(patchId);
                                })
                                .setYesNoTextSupplier(v -> Component.translatable(
                                        "config." + modId + ".@switch." + (v ? "enabled" : "disabled")))
                                .setTooltip(Component.literal(patchId))
                                .requireRestart()
                                .build()
                );
            }
        }
    }
}
