package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.objectweb.asm.Opcodes.*;

final class FieldWrites {
    private final String ifNull;
    private final Map<String, JsonElement> writes = new LinkedHashMap<>();

    private FieldWrites(String ifNull) {
        this.ifNull = ifNull;
    }

    static FieldWrites parse(JsonObject action) {
        if (!(action.get("setFields") instanceof JsonArray entries) || entries.size() == 0) {
            throw new IllegalArgumentException("setFields requires a non-empty array");
        }
        var result = new FieldWrites(action.has("ifNull") ? name(action, "ifNull") : null);
        for (var entry : entries) {
            if (!(entry instanceof JsonObject spec) || spec.size() != 2 || !spec.has("value")) {
                throw new IllegalArgumentException("Expected name and value in setFields");
            }
            String field = name(spec, "name");
            JsonElement value = spec.get("value");
            if (value instanceof JsonObject source && source.has("field")) {
                if (source.size() != 1) throw new IllegalArgumentException("Expected only field in field copy");
                name(source, "field");
            }
            if (result.writes.putIfAbsent(field, value) != null) {
                throw new IllegalArgumentException("Duplicate setFields target: " + field);
            }
        }
        return result;
    }

    private static String name(JsonObject spec, String key) {
        if (!(spec.get(key) instanceof JsonPrimitive value) || !value.isString() || value.getAsString().isBlank()) {
            throw new IllegalArgumentException("Expected field name for " + key);
        }
        return value.getAsString();
    }

    int emit(InsnList code, ClassNode target, MethodNode method) {
        boolean isStatic = (method.access & ACC_STATIC) != 0;
        LabelNode done = null;
        if (ifNull != null) {
            FieldNode guard = resolve(target, ifNull, isStatic);
            int sort = Type.getType(guard.desc).getSort();
            if (sort != Type.OBJECT && sort != Type.ARRAY) {
                throw new IllegalArgumentException("ifNull requires a reference field: " + ifNull);
            }
            load(code, target.name, guard, isStatic);
            done = new LabelNode();
            code.add(new JumpInsnNode(IFNONNULL, done));
        }
        int stack = 1;
        for (var entry : writes.entrySet()) {
            FieldNode field = resolve(target, entry.getKey(), isStatic);
            if ((field.access & ACC_FINAL) != 0) {
                throw new IllegalArgumentException("Cannot write final field: " + field.name);
            }
            if (!isStatic) code.add(new VarInsnNode(ALOAD, 0));
            Type type = Type.getType(field.desc);
            int slots;
            if (entry.getValue() instanceof JsonObject spec && spec.has("field")) {
                FieldNode source = resolve(target, spec.get("field").getAsString(), isStatic);
                if (!field.desc.equals(source.desc)) {
                    throw new IllegalArgumentException("Incompatible field copy: " + source.name + " to " + field.name);
                }
                load(code, target.name, source, isStatic);
                slots = type.getSize();
            } else {
                slots = ReturnValue.push(code, type, entry.getValue(), 0);
            }
            stack = Math.max(stack, slots + (isStatic ? 0 : 1));
            code.add(new FieldInsnNode(isStatic ? PUTSTATIC : PUTFIELD, target.name, field.name, field.desc));
        }
        if (done != null) {
            code.add(done);
            PatchEngine.addEntryFrame(code, target.name, method, false);
        }
        return stack;
    }

    private static FieldNode resolve(ClassNode target, String name, boolean isStatic) {
        FieldNode found = null;
        for (var field : target.fields) {
            if (!name.equals(field.name)) continue;
            if (found != null) throw new IllegalArgumentException("Ambiguous field: " + target.name + "." + name);
            found = field;
        }
        if (found == null) throw new IllegalArgumentException("Missing declared field: " + target.name + "." + name);
        if (isStatic != ((found.access & ACC_STATIC) != 0)) {
            throw new IllegalArgumentException("Field static modifier must match method: " + target.name + "." + name);
        }
        return found;
    }

    private static void load(InsnList out, String owner, FieldNode field, boolean isStatic) {
        if (!isStatic) out.add(new VarInsnNode(ALOAD, 0));
        out.add(new FieldInsnNode(isStatic ? GETSTATIC : GETFIELD, owner, field.name, field.desc));
    }
}
