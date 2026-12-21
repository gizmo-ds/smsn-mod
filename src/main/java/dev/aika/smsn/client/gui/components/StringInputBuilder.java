package dev.aika.smsn.client.gui.components;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.StringFieldBuilder;

import java.lang.reflect.Field;

public final class StringInputBuilder extends AbstractComponentBuilder<String> {
    public StringInputBuilder(ConfigEntryBuilder entryBuilder, Object object, Field field) {
        super(entryBuilder, object, field);
    }

    @Override
    public AbstractConfigListEntry<String> build() {
        StringFieldBuilder builder = entryBuilder.startStrField(fieldNameKey(), getValue())
                .setSaveConsumer(this::setValue);
        fieldBuilderInit(builder);
        return builder.build();
    }
}
