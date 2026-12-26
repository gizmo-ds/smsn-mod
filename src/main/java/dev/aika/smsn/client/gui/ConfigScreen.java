package dev.aika.smsn.client.gui;

import dev.aika.smsn.SMSN;
import dev.aika.smsn.annotation.Category;
import dev.aika.smsn.api.ModPlatform;
import dev.aika.smsn.config.SMSNConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

public final class ConfigScreen {
    private ConfigScreen() {
    }

    record Mod(String id, String name, boolean loaded) {
        static Mod resolve(String id) {
            boolean loaded = ModPlatform.isModLoaded(id);
            for (String key : List.of("smsn.mod." + id, "modmenu.nameTranslation." + id)) {
                if (Language.getInstance().has(key)) return new Mod(id, Component.translatable(key).getString(), loaded);
            }
            String name = loaded ? ModPlatform.getModName(id) : null;
            return new Mod(id, name == null || name.isBlank() ? id : name, loaded);
        }
    }

    public static Screen create(Screen parent) {
        var builder = ConfigBuilder.create().setParentScreen(parent).setSavingRunnable(SMSN.CONFIG::save)
                .setTitle(Component.translatable("config.smsn.@title"));
        builder.transparentBackground();
        var entries = new ConfigEntries(builder.entryBuilder(), new SMSNConfig());
        var mods = SMSN.patchEntries().keySet().stream().map(Mod::resolve)
                .sorted(Comparator.comparing(Mod::loaded).reversed()
                        .thenComparing(Mod::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Mod::id))
                .toList();

        var fields = SMSNConfig.class.getDeclaredFields();
        for (String key : List.of("general", "qol")) {
            var page = category(builder, key);
            Map<String, List<Field>> grouped = new HashMap<>();
            for (Field field : fields) {
                int flags = field.getModifiers();
                if (!Modifier.isPublic(flags) || Modifier.isStatic(flags) || Modifier.isFinal(flags)
                        || Modifier.isTransient(flags) || !belongsTo(field, key)) continue;
                if (field.getType() != boolean.class && !field.getType().isEnum()) continue;
                var owners = SMSN.configMods(field.getName());
                if (owners.isEmpty()) {
                    page.addEntry(entries.create(field, key));
                    continue;
                }
                // A shared switch appears once, under the first loaded owner in display order.
                for (var mod : mods) {
                    if (!owners.contains(mod.id())) continue;
                    grouped.computeIfAbsent(mod.id(), ignored -> new ArrayList<>()).add(field);
                    break;
                }
            }
            int unloaded = (int) mods.stream().filter(m -> !m.loaded() && grouped.containsKey(m.id())).count();
            var more = builder.entryBuilder().startSubCategory(unloadedTitle(unloaded)).setExpanded(false);
            for (var mod : mods) {
                for (Field field : grouped.getOrDefault(mod.id(), List.of())) {
                    var entry = entries.create(field, key);
                    if (mod.loaded()) page.addEntry(entry);
                    else more.add(entry);
                }
            }
            if (!more.isEmpty()) page.addEntry(more.build());
        }
        ConfigPatchList.create(category(builder, "patches"), builder.entryBuilder(), mods);
        return builder.build();
    }

    private static boolean belongsTo(Field field, String key) {
        var category = field.getAnnotation(Category.class);
        return key.equals(category == null ? "general" : category.value());
    }

    static Component unloadedTitle(int count) {
        return Component.translatable("config.smsn.unloaded", count);
    }

    private static ConfigCategory category(ConfigBuilder builder, String key) {
        String title = "config.smsn." + key;
        var page = builder.getOrCreateCategory(Component.translatable(title));
        String descriptionKey = title + ".@description";
        if (Language.getInstance().has(descriptionKey)) {
            // Cloth renders each array element as a separate tooltip line.
            var description = Component.translatable(descriptionKey);
            page.setDescription(description.getString().lines().map(FormattedText::of).toArray(FormattedText[]::new));
        }
        return page;
    }
}
