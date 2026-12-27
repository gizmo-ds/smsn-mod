package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.constant.ClassDesc;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.objectweb.asm.Opcodes.*;

final class FieldWrites {
    private static final String MAP_DESC = "Ljava/util/Map;";
    private final String ifNull;
    private final String ifEmpty;
    private final Map<String, JsonElement> writes = new LinkedHashMap<>();

    private FieldWrites(JsonObject action) {
        if (action.has("ifNull") && action.has("ifEmpty")) {
            throw new IllegalArgumentException("ifNull and ifEmpty are mutually exclusive");
        }
        ifNull = action.has("ifNull") ? name(action, "ifNull") : null;
        ifEmpty = action.has("ifEmpty") ? name(action, "ifEmpty") : null;
    }

    static FieldWrites parse(JsonObject action) {
        if (!(action.get("setFields") instanceof JsonArray entries) || entries.size() == 0) {
            throw new IllegalArgumentException("setFields requires a non-empty array");
        }
        var result = new FieldWrites(action);
        for (var entry : entries) {
            if (!(entry instanceof JsonObject spec) || spec.size() != 2 || !spec.has("value")) {
                throw new IllegalArgumentException("Expected name and value in setFields");
            }
            String field = name(spec, "name");
            JsonElement value = spec.get("value");
            if (value instanceof JsonObject source && source.has("field")) {
                fieldName(source);
            } else if (singletonMap(value)) {
                JsonObject map = value.getAsJsonObject();
                if (map.size() != 3) throw new IllegalArgumentException("Expected preset, key and value in SINGLETON_MAP");
                validateOperand(map.get("key"));
                validateOperand(map.get("value"));
            } else {
                rejectNestedMap(value);
            }
            if (result.writes.putIfAbsent(field, value) != null) {
                throw new IllegalArgumentException("Duplicate setFields target: " + field);
            }
        }
        return result;
    }

    private static boolean singletonMap(JsonElement value) {
        return value instanceof JsonObject spec && spec.get("preset") instanceof JsonPrimitive preset
                && preset.isString() && "SINGLETON_MAP".equals(preset.getAsString());
    }

    static void rejectNestedMap(JsonElement value) {
        // Only a completed future can wrap another ordinary value.
        while (value instanceof JsonObject spec) {
            if (singletonMap(spec)) {
                throw new IllegalArgumentException("SINGLETON_MAP requires a top-level setFields value");
            }
            value = spec.get("value");
        }
    }

    private static void validateOperand(JsonElement operand) {
        if (operand instanceof JsonPrimitive text && text.isString()) return;
        if (operand instanceof JsonObject source) {
            fieldName(source);
            return;
        }
        throw new IllegalArgumentException("SINGLETON_MAP requires a string or field reference");
    }

    private static String fieldName(JsonObject source) {
        if (source.size() != 1) throw new IllegalArgumentException("Expected only field in field reference");
        return name(source, "field");
    }

    private static String name(JsonObject spec, String key) {
        if (!(spec.get(key) instanceof JsonPrimitive value) || !value.isString()
                || !value.getAsString().matches("[a-zA-Z_$][\\w$]*")) {
            throw new IllegalArgumentException("Expected field name for " + key);
        }
        return value.getAsString();
    }

    int emit(InsnList code, ClassNode target, MethodNode method) {
        boolean isStatic = (method.access & ACC_STATIC) != 0;
        LabelNode done = null;
        int stack = 1;
        if (ifNull != null) {
            FieldNode guard = reference(target, ifNull, isStatic);
            load(code, target.name, guard, isStatic);
            done = new LabelNode();
            code.add(new JumpInsnNode(IFNONNULL, done));
        } else if (ifEmpty != null) {
            FieldNode guard = resolve(target, ifEmpty, isStatic);
            String api = switch (guard.desc) {
                case MAP_DESC, "Ljava/util/HashMap;" -> "java/util/Map";
                case "Ljava/util/Collection;", "Ljava/util/List;", "Ljava/util/Set;",
                        "Ljava/util/ArrayList;", "Ljava/util/HashSet;" -> "java/util/Collection";
                default -> throw new IllegalArgumentException("Unsupported ifEmpty field: " + ifEmpty + guard.desc);
            };
            // Test the same reference we null-checked, even for a volatile field.
            done = new LabelNode();
            LabelNode present = new LabelNode();
            load(code, target.name, guard, isStatic);
            code.add(new InsnNode(DUP));
            stack = 2;
            code.add(new JumpInsnNode(IFNONNULL, present));
            code.add(new InsnNode(POP));
            code.add(new JumpInsnNode(GOTO, done));
            code.add(present);
            String receiver = isStatic ? null : target.name;
            FrameNode frame = PatchEngine.expandedEntryFrame(receiver, Type.getArgumentTypes(method.desc));
            frame.type = PatchEngine.fullFrameFormat(method);
            frame.stack.add(Type.getType(guard.desc).getInternalName());
            code.add(frame);
            code.add(new MethodInsnNode(INVOKEINTERFACE, api, "isEmpty", "()Z", true));
            code.add(new JumpInsnNode(IFEQ, done));
        }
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
            } else if (singletonMap(entry.getValue())) {
                if (!MAP_DESC.equals(field.desc)) {
                    throw new IllegalArgumentException("SINGLETON_MAP requires a java.util.Map field: " + field.name);
                }
                JsonObject map = entry.getValue().getAsJsonObject();
                pushOperand(code, target, isStatic, map.get("key"));
                pushOperand(code, target, isStatic, map.get("value"));
                code.add(new MethodInsnNode(INVOKESTATIC, "java/util/Collections", "singletonMap",
                        "(Ljava/lang/Object;Ljava/lang/Object;)" + MAP_DESC, false));
                slots = 2;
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

    private static void pushOperand(InsnList code, ClassNode target, boolean isStatic, JsonElement operand) {
        if (operand instanceof JsonObject source) {
            load(code, target.name, reference(target, fieldName(source), isStatic), isStatic);
        } else {
            ReturnValue.push(code, Type.getType(String.class), operand, 0);
        }
    }

    private static FieldNode reference(ClassNode target, String name, boolean isStatic) {
        FieldNode field = resolve(target, name, isStatic);
        int sort = Type.getType(field.desc).getSort();
        if (sort != Type.OBJECT && sort != Type.ARRAY) {
            throw new IllegalArgumentException("Expected a reference field: " + name);
        }
        return field;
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
        if (found.desc == null || "V".equals(found.desc)) {
            throw new IllegalArgumentException("Invalid field descriptor: " + target.name + "." + name);
        }
        ClassDesc.ofDescriptor(found.desc); // Validate the entire descriptor without resolving the class.
        return found;
    }

    private static void load(InsnList out, String owner, FieldNode field, boolean isStatic) {
        if (!isStatic) out.add(new VarInsnNode(ALOAD, 0));
        out.add(new FieldInsnNode(isStatic ? GETSTATIC : GETFIELD, owner, field.name, field.desc));
    }
}
