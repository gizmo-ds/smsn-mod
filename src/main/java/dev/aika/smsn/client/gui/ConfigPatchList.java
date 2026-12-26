package dev.aika.smsn.client.gui;

import dev.aika.smsn.SMSN;
import dev.aika.smsn.patch.PatchStatus;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.SubCategoryListEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@SuppressWarnings("rawtypes") // Cloth's subcategory API takes List<AbstractConfigListEntry>.
final class ConfigPatchList {
    private ConfigPatchList() {
    }

    static void create(ConfigCategory page, ConfigEntryBuilder builder, List<ConfigScreen.Mod> mods) {
        var patches = SMSN.patchEntries();
        var disabled = SMSN.CONFIG.disabledPatches;
        var unloaded = new ArrayList<AbstractConfigListEntry>();
        for (var mod : mods) {
            var title = Component.literal(mod.name()).withStyle(ChatFormatting.BOLD);
            if (mod.loaded()) title.append(Component.translatable("config.smsn.patches.modLoaded"));
            var toggles = new ArrayList<AbstractConfigListEntry>();
            int appliedCount = 0;
            int applicableCount = 0;
            boolean skipped = false;
            for (String id : patches.get(mod.id())) {
                int separator = id.indexOf(':');
                var state = SMSN.patchStatus(id);
                var color = switch (state) {
                    case APPLIED -> ChatFormatting.GREEN;
                    case PENDING -> ChatFormatting.YELLOW;
                    case NOT_LOADED, DISABLED, NOT_APPLICABLE -> ChatFormatting.GRAY;
                    case MISSING_TARGET, UNMATCHED, SKIPPED -> ChatFormatting.RED;
                };
                if (state != PatchStatus.NOT_APPLICABLE) applicableCount++;
                if (state == PatchStatus.APPLIED) appliedCount++;
                if (color == ChatFormatting.RED) skipped = true;
                String key = "config.smsn.patches.status." + state.name().toLowerCase(Locale.ROOT);
                var status = Component.translatable(key).withStyle(color);
                var label = Component.literal("").append(status).append("  ");
                if (separator < 0) label.append(Component.literal("[Mixin] ").withStyle(ChatFormatting.GOLD));
                label.append(id.substring(separator >= 0 ? separator + 1 : id.lastIndexOf('.') + 1));
                var toggle = builder.startBooleanToggle(label, !disabled.contains(id))
                        .setDefaultValue(true)
                        .setSaveConsumer(enabled -> {
                            if (enabled) disabled.remove(id);
                            else disabled.add(id);
                        })
                        .setYesNoTextSupplier(enabled -> Component.translatable(
                                "config.smsn.@switch." + (enabled ? "enabled" : "disabled")))
                        .setTooltip(Component.literal(id), Component.translatable(key + ".detail").withStyle(color))
                        .requireRestart().build();
                toggle.appendSearchTags(List.of(id, mod.id(), mod.name()));
                toggles.add(toggle);
            }
            if (mod.loaded() && applicableCount > 0) {
                title.append("  ").append(Component.translatable("config.smsn.patches.appliedCount", appliedCount, applicableCount)
                        .withStyle(skipped ? ChatFormatting.RED : appliedCount == applicableCount
                                ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            }
            var group = new PatchGroup(title, toggles);
            group.setTooltipSupplier(() -> Optional.of(new Component[]{
                    Component.translatable("config.smsn.patches.modIdTooltip", mod.id())}));
            if (mod.loaded()) page.addEntry(group);
            else unloaded.add(group);
        }
        if (!unloaded.isEmpty()) {
            page.addEntry(builder.startSubCategory(ConfigScreen.unloadedTitle(unloaded.size()), unloaded)
                    .setExpanded(false).build());
        }
    }

    private static final class PatchGroup extends SubCategoryListEntry {
        private int enabled = -1;
        private Component title;

        @SuppressWarnings("deprecation") // The builder cannot provide a dynamic group title.
        PatchGroup(Component name, List<AbstractConfigListEntry> toggles) {
            super(name, toggles, false);
        }

        // Read pending widget values, not the saved set: toggling or resetting must update the count immediately.
        @Override
        public Component getFieldName() {
            int count = 0;
            for (var toggle : getValue()) if (Boolean.TRUE.equals(toggle.getValue())) count++;
            if (enabled != count) {
                enabled = count;
                int total = getValue().size();
                title = super.getFieldName().copy().append("  ").append(
                        Component.translatable("config.smsn.patches.count", count, total)
                                .withStyle(count == total ? ChatFormatting.GRAY : ChatFormatting.GOLD));
            }
            return title;
        }
    }
}
