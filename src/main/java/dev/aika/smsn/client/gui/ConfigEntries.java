package dev.aika.smsn.client.gui;

import dev.aika.smsn.SMSN;
import dev.aika.smsn.annotation.Components;
import dev.aika.smsn.annotation.RequiresRestart;
import dev.aika.smsn.config.SMSNConfig;
import lombok.SneakyThrows;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.AbstractFieldBuilder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;

record ConfigEntries(ConfigEntryBuilder builder, SMSNConfig defaults) {
    @SneakyThrows
    @SuppressWarnings("unchecked")
    AbstractConfigListEntry<?> create(Field field, String category) {
        String key = "config.smsn." + category + "." + field.getName();
        Component name = Component.translatable(key);
        AbstractFieldBuilder<?, ?, ?> entry;
        if (field.getType() == boolean.class) {
            var labels = field.getAnnotation(Components.Switch.class);
            String yes = labels == null ? "true" : labels.checked();
            String no = labels == null ? "false" : labels.unchecked();
            entry = builder.startBooleanToggle(name, field.getBoolean(SMSN.CONFIG))
                    .setDefaultValue(field.getBoolean(defaults))
                    .setYesNoTextSupplier(value -> Component.translatable("config.smsn.@switch." + (value ? yes : no)))
                    .setSaveConsumer(value -> save(field, value));
        } else {
            var type = (Class<? extends Enum<?>>) field.getType().asSubclass(Enum.class);
            entry = enumSelector(field, key, name, type);
        }
        String tooltipKey = key + ".@tooltip";
        if (Language.getInstance().has(tooltipKey)) entry.setTooltip(Component.translatable(tooltipKey));
        entry.requireRestart(field.isAnnotationPresent(RequiresRestart.class));
        var result = entry.build();
        result.appendSearchTags(SMSN.configMods(field.getName()));
        return result;
    }

    private <E extends Enum<?>> AbstractFieldBuilder<?, ?, ?> enumSelector(
            Field field, String key, Component name, Class<E> type) throws IllegalAccessException {
        return builder.startEnumSelector(name, type, type.cast(field.get(SMSN.CONFIG)))
                .setDefaultValue(type.cast(field.get(defaults)))
                .setEnumNameProvider(value -> Component.translatable(key + "." + value.name()))
                .setSaveConsumer(value -> save(field, value));
    }

    @SneakyThrows
    private static void save(Field field, Object value) {
        field.set(SMSN.CONFIG, value);
    }
}
