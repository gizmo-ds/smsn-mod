package dev.aika.smsn.patch;

import com.google.gson.JsonObject;
import dev.aika.smsn.config.SMSNConfig;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.lang.reflect.Modifier;
import java.util.function.Predicate;

import static org.objectweb.asm.Opcodes.*;

record PatchCondition(String config, String descriptor, boolean expected, Integer argument) {
    static final PatchCondition ALWAYS = new PatchCondition(null, null, true, null);
    private static final String CONFIG = Type.getInternalName(SMSNConfig.class);

    static PatchCondition parse(JsonObject when) {
        if (when == null) return ALWAYS;
        if (when.has("predicate")) {
            String name = when.get("predicate").getAsString();
            try {
                var method = RulePredicates.class.getDeclaredMethod(name);
                int flags = method.getModifiers();
                if (!Modifier.isPublic(flags) || !Modifier.isStatic(flags)
                        || method.getReturnType() != boolean.class) {
                    throw new IllegalArgumentException("Invalid rule predicate: " + name);
                }
                return new PatchCondition(name, "()Z", when.get("equals").getAsBoolean(), null);
            } catch (NoSuchMethodException e) {
                throw new IllegalArgumentException("Unknown rule predicate: " + name, e);
            }
        }
        String name = when.get("config").getAsString();
        Integer argument = when.has("testArgument") ? when.get("testArgument").getAsInt() : null;
        try {
            var field = SMSNConfig.class.getDeclaredField(name);
            Class<?> type = field.getType();
            boolean valid = argument == null ? type == boolean.class : Predicate.class.isAssignableFrom(type);
            if (!valid || !Modifier.isPublic(field.getModifiers())
                    || Modifier.isStatic(field.getModifiers())) {
                throw new IllegalArgumentException("Invalid config field for condition: " + name);
            }
            return new PatchCondition(name, Type.getDescriptor(type),
                    argument != null || when.get("equals").getAsBoolean(), argument);
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException("Unknown config: " + name, e);
        }
    }

    int emit(InsnList out, MethodNode method) {
        if (config == null) {
            // Keep the original body reachable to the verifier and other injectors.
            out.add(new InsnNode(ICONST_1));
            return 1;
        }
        if ("()Z".equals(descriptor)) {
            out.add(new MethodInsnNode(INVOKESTATIC, Type.getInternalName(RulePredicates.class),
                    config, descriptor, false));
            return 1;
        }
        out.add(new FieldInsnNode(GETSTATIC, "dev/aika/smsn/SMSN", "CONFIG", "L" + CONFIG + ";"));
        out.add(new FieldInsnNode(GETFIELD, CONFIG, config, descriptor));
        if (argument == null) return 1;

        Type[] args = Type.getArgumentTypes(method.desc);
        if (argument < 0 || argument >= args.length || !args[argument].equals(Type.getType(String.class))) {
            throw new IllegalArgumentException("Expected String argument at index " + argument);
        }
        int slot = (method.access & ACC_STATIC) == 0 ? 1 : 0;
        for (int i = 0; i < argument; i++) slot += args[i].getSize();
        out.add(new VarInsnNode(ALOAD, slot));
        out.add(new MethodInsnNode(INVOKEINTERFACE, "java/util/function/Predicate", "test",
                "(Ljava/lang/Object;)Z", true));
        return 2;
    }
}
