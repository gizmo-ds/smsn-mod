package dev.aika.smsn.patch;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.constant.MethodTypeDesc;
import java.math.BigDecimal;

import static org.objectweb.asm.Opcodes.*;

final class ReturnValue {
    private static final String FUTURE = "java/util/concurrent/CompletableFuture";
    private static final Type OBJECT_TYPE = Type.getObjectType("java/lang/Object");
    private static final String ENUM_SET = "java/util/EnumSet";
    private static final String NONE_OF = "(Ljava/lang/Class;)Ljava/util/EnumSet;";

    private ReturnValue() {
    }

    private static String preset(JsonElement value) {
        return value instanceof JsonObject spec && spec.get("preset") instanceof JsonPrimitive name && name.isString()
                ? name.getAsString() : "";
    }

    static boolean requiresMethod(JsonElement value) {
        String preset = preset(value);
        return preset.equals("ARGUMENT") || preset.equals("EMPTY_ENUM_SET");
    }

    static void validateHead(JsonElement value, String desc, Variant.Action action, InvokePoint invoke, String storeField) {
        String preset = preset(value);
        if (!requiresMethod(value)) return;
        if (action != Variant.Action.RETURN_VALUE || invoke != null || desc == null || storeField != null) {
            throw new IllegalArgumentException(preset + " requires RETURN_VALUE at HEAD with match.desc and no storeField");
        }
        JsonObject spec = value.getAsJsonObject();
        checkFields(spec, 2);
        MethodTypeDesc method = MethodTypeDesc.ofDescriptor(desc);
        if (preset.equals("ARGUMENT")) {
            if (!(spec.get("index") instanceof JsonPrimitive arg) || !arg.isNumber()
                    || !arg.getAsString().matches("[0-9]{1,3}")) {
                throw new IllegalArgumentException("ARGUMENT requires an integer index in 0..254");
            }
            int index = arg.getAsInt();
            if (index > 254 || index >= method.parameterCount()
                    || !method.parameterType(index).equals(method.returnType())) {
                throw new IllegalArgumentException("ARGUMENT requires an index in 0..254 with the exact return type");
            }
        } else if (!"Ljava/util/EnumSet;".equals(method.returnType().descriptorString())
                || !(spec.get("enumType") instanceof JsonPrimitive name) || !name.isString()
                || !name.getAsString().matches("[\\w$]+(?:/[\\w$]+)*")) {
            throw new IllegalArgumentException("EMPTY_ENUM_SET requires an EnumSet return and an internal enumType name");
        }
    }

    static int emit(InsnList out, MethodNode method, JsonElement value) {
        Type returnType = Type.getReturnType(method.desc);
        if (returnType.getSort() == Type.VOID) {
            throw new IllegalArgumentException("RETURN_VALUE requires a non-void return type");
        }
        // A new cache or state update must not silently disappear behind a HEAD return.
        if (requiresMethod(value)) {
            for (var insn : method.instructions) {
                if (insn.getOpcode() == PUTFIELD || insn.getOpcode() == PUTSTATIC) {
                    throw new IllegalArgumentException("Cannot bypass field writes with " + preset(value));
                }
            }
        }
        // Method-dependent presets are unavailable to nested values, storeField and setFields.
        int slots = switch (preset(value)) {
            case "ARGUMENT" -> {
                int index = value.getAsJsonObject().get("index").getAsInt();
                Type[] args = Type.getArgumentTypes(method.desc);
                int slot = (method.access & ACC_STATIC) == 0 ? 1 : 0;
                for (int i = 0; i < index; i++) slot += args[i].getSize();
                if (slot + returnType.getSize() > method.maxLocals) {
                    throw new IllegalArgumentException("ARGUMENT exceeds maxLocals");
                }
                out.add(new VarInsnNode(returnType.getOpcode(ILOAD), slot));
                yield returnType.getSize();
            }
            case "EMPTY_ENUM_SET" -> emptyEnumSet(out, method, value.getAsJsonObject().get("enumType").getAsString());
            default -> push(out, returnType, value, 0);
        };
        out.add(new InsnNode(returnType.getOpcode(IRETURN)));
        return slots;
    }

    private static int emptyEnumSet(InsnList out, MethodNode method, String enumType) {
        Type type = Type.getObjectType(enumType);
        // Require the original fallback without loading the target mod's classes during transformation.
        for (var insn : method.instructions) {
            if (!(insn instanceof LdcInsnNode ldc) || !type.equals(ldc.cst)) continue;
            var next = insn.getNext();
            while (next != null && next.getOpcode() < 0) next = next.getNext();
            if (next instanceof MethodInsnNode call && call.getOpcode() == INVOKESTATIC && !call.itf
                    && ENUM_SET.equals(call.owner) && "noneOf".equals(call.name) && NONE_OF.equals(call.desc)) {
                out.add(new LdcInsnNode(type));
                out.add(new MethodInsnNode(INVOKESTATIC, ENUM_SET, "noneOf", NONE_OF, false));
                return 1;
            }
        }
        throw new IllegalArgumentException("Missing EnumSet.noneOf fallback for " + enumType);
    }

    static void requireStorable(Type type) {
        if (type.getSort() != Type.OBJECT && type.getSort() != Type.ARRAY) {
            throw new IllegalArgumentException("storeField requires a reference return type");
        }
    }

    static int emitStored(InsnList out, ClassNode target, Type type, JsonElement value, String name) {
        requireStorable(type);
        String desc = type.getDescriptor();
        for (var field : target.fields) {
            if (!name.equals(field.name) || !desc.equals(field.desc)) continue;
            if ((field.access & (ACC_STATIC | ACC_FINAL)) != 0) {
                throw new IllegalArgumentException("storeField requires a writable instance field: " + name);
            }
            out.add(new VarInsnNode(ALOAD, 0));
            int slots = push(out, type, value, 0);
            // [this, value] -> [value, this, value]; PUTFIELD consumes the last two operands.
            out.add(new InsnNode(DUP_X1));
            out.add(new FieldInsnNode(PUTFIELD, target.name, name, desc));
            out.add(new InsnNode(ARETURN));
            return Math.max(1 + slots, 3);
        }
        throw new IllegalArgumentException("Missing declared storeField "
                + target.name + "." + name + ":" + desc);
    }

    static int push(InsnList out, Type type, JsonElement value, int depth) {
        if (value == null) throw new IllegalArgumentException("Missing return value; use explicit JSON null");
        if (value.isJsonNull()) {
            if (type.getSort() != Type.OBJECT && type.getSort() != Type.ARRAY) throw mismatch(type);
            out.add(new InsnNode(ACONST_NULL));
            return 1;
        }
        if (value.isJsonPrimitive()) return scalar(out, type, value.getAsJsonPrimitive());
        if (!value.isJsonObject()) throw mismatch(type);

        JsonObject spec = value.getAsJsonObject();
        if (!(spec.get("preset") instanceof JsonPrimitive name) || !name.isString()) {
            throw new IllegalArgumentException("Expected a string return value preset");
        }
        String preset = name.getAsString();
        return switch (preset) {
            case "EMPTY_LIST" -> collection(out, type, spec, "List", "ArrayList");
            case "EMPTY_SET" -> collection(out, type, spec, "Set", "HashSet");
            case "EMPTY_MAP" -> collection(out, type, spec, "Map", "HashMap");
            case "EMPTY_READER" -> {
                checkFields(spec, 1);
                requireReference(type, "java/io/BufferedReader", "java/io/Reader");
                out.add(new TypeInsnNode(NEW, "java/io/BufferedReader"));
                out.add(new InsnNode(DUP));
                out.add(new MethodInsnNode(INVOKESTATIC, "java/io/Reader", "nullReader", "()Ljava/io/Reader;", false));
                out.add(new MethodInsnNode(INVOKESPECIAL, "java/io/BufferedReader", "<init>", "(Ljava/io/Reader;)V", false));
                yield 3;
            }
            case "EMPTY_ARRAY" -> {
                checkFields(spec, 1);
                if (type.getSort() != Type.ARRAY) throw mismatch(type);
                yield emptyArray(out, Type.getType(type.getDescriptor().substring(1)));
            }
            case "EMPTY_OPTIONAL" -> {
                checkFields(spec, 1);
                requireReference(type, "java/util/Optional");
                out.add(new MethodInsnNode(INVOKESTATIC, "java/util/Optional", "empty",
                        "()Ljava/util/Optional;", false));
                yield 1;
            }
            case "PENDING_FUTURE", "COMPLETED_FUTURE" -> {
                requireReference(type, FUTURE,
                        "java/util/concurrent/Future", "java/util/concurrent/CompletionStage");
                if (preset.equals("PENDING_FUTURE")) {
                    checkFields(spec, 1);
                    yield construct(out, FUTURE);
                }
                checkFields(spec, 2);
                if (depth >= 64) throw new IllegalArgumentException("Too many nested completed futures");
                // Erasure leaves no numeric or array component type for the payload. Never guess one.
                int slots = push(out, OBJECT_TYPE, spec.get("value"), depth + 1);
                out.add(new MethodInsnNode(INVOKESTATIC, FUTURE, "completedFuture",
                        "(Ljava/lang/Object;)L" + FUTURE + ";", false));
                yield slots;
            }
            case "ARGUMENT", "EMPTY_ENUM_SET" -> throw new IllegalArgumentException(
                    preset + " requires a top-level RETURN_VALUE at HEAD");
            default -> throw new IllegalArgumentException("Unknown return value preset: " + preset);
        };
    }

    private static int scalar(InsnList out, Type type, JsonPrimitive value) {
        if (value.isString()) {
            requireReference(type, "java/lang/String", "java/lang/CharSequence");
            String text = value.getAsString();
            if (text.length() > 65535 / 3) checkUtfLength(text);
            out.add(new LdcInsnNode(text));
            return 1;
        }
        boolean boxed = type.getSort() == Type.OBJECT;
        Type primitive = type;
        if (boxed) {
            primitive = switch (type.getInternalName()) {
                case "java/lang/Object" -> {
                    if (!value.isBoolean()) throw mismatch(type);
                    yield Type.BOOLEAN_TYPE;
                }
                case "java/lang/Boolean" -> Type.BOOLEAN_TYPE;
                case "java/lang/Byte" -> Type.BYTE_TYPE;
                case "java/lang/Short" -> Type.SHORT_TYPE;
                case "java/lang/Character" -> Type.CHAR_TYPE;
                case "java/lang/Integer" -> Type.INT_TYPE;
                case "java/lang/Long" -> Type.LONG_TYPE;
                case "java/lang/Float" -> Type.FLOAT_TYPE;
                case "java/lang/Double" -> Type.DOUBLE_TYPE;
                default -> throw mismatch(type);
            };
        }
        if (value.isBoolean()) {
            if (primitive != Type.BOOLEAN_TYPE) throw mismatch(type);
            out.add(new InsnNode(value.getAsBoolean() ? ICONST_1 : ICONST_0));
        } else {
            if (!value.isNumber() || primitive == Type.BOOLEAN_TYPE) throw mismatch(type);
            out.add(new LdcInsnNode(number(primitive, value)));
        }
        if (boxed) {
            String owner = primitive == Type.BOOLEAN_TYPE ? "java/lang/Boolean" : type.getInternalName();
            out.add(new MethodInsnNode(INVOKESTATIC, owner, "valueOf",
                    "(" + primitive.getDescriptor() + ")L" + owner + ";", false));
        }
        return primitive.getSize();
    }

    // A CONSTANT_Utf8 entry has a two-byte length and uses modified UTF-8.
    private static void checkUtfLength(String text) {
        int bytes = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            bytes += c >= 1 && c <= 127 ? 1 : c <= 2047 ? 2 : 3;
            if (bytes > 65535) throw new IllegalArgumentException("String exceeds class file UTF-8 limit");
        }
    }

    private static Number number(Type type, JsonPrimitive value) {
        try {
            BigDecimal n = value.getAsBigDecimal();
            return switch (type.getSort()) {
                case Type.BYTE -> (int) n.byteValueExact();
                case Type.SHORT -> (int) n.shortValueExact();
                case Type.CHAR -> {
                    int code = n.intValueExact();
                    if (code < 0 || code > Character.MAX_VALUE) throw mismatch(type);
                    yield code;
                }
                case Type.INT -> n.intValueExact();
                case Type.LONG -> n.longValueExact();
                case Type.FLOAT -> {
                    float f = value.getAsFloat();
                    if (!Float.isFinite(f) || (f == 0 && n.signum() != 0)) throw mismatch(type);
                    yield f;
                }
                case Type.DOUBLE -> {
                    double d = value.getAsDouble();
                    if (!Double.isFinite(d) || (d == 0 && n.signum() != 0)) throw mismatch(type);
                    yield d;
                }
                default -> throw mismatch(type);
            };
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number for " + type, e);
        }
    }

    private static int collection(InsnList out, Type type, JsonObject spec, String kind, String implementation) {
        boolean mutable = false;
        if (spec.has("mutable")) {
            if (!(spec.get("mutable") instanceof JsonPrimitive flag) || !flag.isBoolean()) {
                throw new IllegalArgumentException("mutable must be a boolean");
            }
            mutable = flag.getAsBoolean();
        }
        checkFields(spec, spec.has("mutable") ? 2 : 1);
        String api = "java/util/" + kind;
        String concrete = "java/util/" + implementation;
        if (!mutable || type.getSort() != Type.OBJECT || !concrete.equals(type.getInternalName())) {
            if (kind.equals("Map")) requireReference(type, api);
            else requireReference(type, api, "java/util/Collection", "java/lang/Iterable");
        }
        if (mutable) return construct(out, concrete);
        out.add(new MethodInsnNode(INVOKESTATIC, "java/util/Collections", "empty" + kind,
                "()L" + api + ";", false));
        return 1;
    }

    private static int construct(InsnList out, String owner) {
        out.add(new TypeInsnNode(NEW, owner));
        out.add(new InsnNode(DUP));
        out.add(new MethodInsnNode(INVOKESPECIAL, owner, "<init>", "()V", false));
        return 2;
    }

    private static int emptyArray(InsnList out, Type component) {
        int operand = switch (component.getSort()) {
            case Type.BOOLEAN -> T_BOOLEAN;
            case Type.CHAR -> T_CHAR;
            case Type.BYTE -> T_BYTE;
            case Type.SHORT -> T_SHORT;
            case Type.INT -> T_INT;
            case Type.LONG -> T_LONG;
            case Type.FLOAT -> T_FLOAT;
            case Type.DOUBLE -> T_DOUBLE;
            case Type.OBJECT, Type.ARRAY -> 0;
            default -> throw mismatch(component);
        };
        out.add(new InsnNode(ICONST_0));
        if (operand == 0) out.add(new TypeInsnNode(ANEWARRAY, component.getInternalName()));
        else out.add(new IntInsnNode(NEWARRAY, operand));
        return 1;
    }

    private static void requireReference(Type type, String... allowed) {
        if (type.equals(OBJECT_TYPE)) return;
        if (type.getSort() == Type.OBJECT) {
            String name = type.getInternalName();
            for (String candidate : allowed) if (candidate.equals(name)) return;
        }
        throw mismatch(type);
    }

    private static void checkFields(JsonObject spec, int count) {
        if (spec.size() != count) throw new IllegalArgumentException("Invalid fields for " + spec.get("preset"));
    }

    private static IllegalArgumentException mismatch(Type type) {
        return new IllegalArgumentException("Return value incompatible with " + type);
    }
}
