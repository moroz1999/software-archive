package com.archive.backend.journal.infra;

import com.archive.backend.software.domain.ManualUpload;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ScreenshotImage;
import com.archive.backend.user.domain.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.time.temporal.TemporalAccessor;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The command of an action as the journal keeps it: its components by name, without who acted, which the journal
 * keeps apart; a value object as its value; a set of values by its code; an uploaded file by its name and size, never
 * its content (docs/domain/journal.md).
 */
final class CommandParameters {

    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

    private CommandParameters() {}

    static ObjectNode of(Object command) {
        return command instanceof Record record ? components(record) : JSON.objectNode();
    }

    private static ObjectNode components(Record record) {
        ObjectNode object = JSON.objectNode();
        for (RecordComponent component : record.getClass().getRecordComponents()) {
            if (component.getType() == Actor.class) {
                continue;
            }
            object.set(component.getName(), value(read(component.getAccessor(), record)));
        }
        return object;
    }

    private static JsonNode value(@Nullable Object value) {
        if (value == null) {
            return JSON.nullNode();
        }
        if (value instanceof String text) {
            return JSON.textNode(text);
        }
        if (value instanceof Boolean flag) {
            return JSON.booleanNode(flag);
        }
        if (value instanceof Integer number) {
            return JSON.numberNode(number);
        }
        if (value instanceof Long number) {
            return JSON.numberNode(number);
        }
        if (value instanceof Number number) {
            return JSON.textNode(number.toString());
        }
        if (value instanceof UUID || value instanceof TemporalAccessor) {
            return JSON.textNode(value.toString());
        }
        if (value instanceof Enum<?> constant) {
            return JSON.textNode(code(constant));
        }
        if (value instanceof ReleaseArchiveUpload upload) {
            return file(upload.fileName(), upload.size());
        }
        if (value instanceof ScreenshotImage image) {
            return file(image.name().value(), image.size());
        }
        if (value instanceof ManualUpload manual) {
            return file(manual.name().value(), manual.size());
        }
        if (value instanceof Collection<?> values) {
            ArrayNode array = JSON.arrayNode();
            values.forEach(item -> array.add(value(item)));
            return array;
        }
        if (value instanceof Map<?, ?> map) {
            ObjectNode object = JSON.objectNode();
            map.forEach((key, item) -> object.set(value(key).asText(), value(item)));
            return object;
        }
        if (value instanceof Record record) {
            RecordComponent[] components = record.getClass().getRecordComponents();
            return components.length == 1 ? value(read(components[0].getAccessor(), record)) : components(record);
        }
        Method accessor = valueAccessor(value);
        return accessor == null ? JSON.textNode(value.toString()) : value(read(accessor, value));
    }

    private static ObjectNode file(String name, long size) {
        ObjectNode file = JSON.objectNode();
        file.put("name", name);
        file.put("size", size);
        return file;
    }

    /** The code a set of values is known by in the contract, else the name of the constant. */
    private static String code(Enum<?> constant) {
        try {
            Object code = constant.getDeclaringClass().getMethod("code").invoke(constant);
            return String.valueOf(code);
        } catch (NoSuchMethodException e) {
            return constant.name();
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("The code of " + constant + " cannot be read.", e);
        }
    }

    /** The {@code value()} of a value object that is no record, such as a title. */
    private static @Nullable Method valueAccessor(Object value) {
        try {
            return value.getClass().getMethod("value");
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static @Nullable Object read(Method accessor, Object owner) {
        try {
            accessor.setAccessible(true);
            return accessor.invoke(owner);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("The parameter " + accessor.getName() + " cannot be read.", e);
        }
    }
}
