package dev.aika.smsn.patch;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

/** A fully resolved implementation from the shared rule index. */
record Variant(String method, String desc, String returns, Boolean isStatic,
               List<InvokePoint> contains, List<InvokePoint> absent, InvokePoint invoke,
               PatchCondition condition, Action action, JsonElement value, String storeField, ClassMatch classMatch,
               FieldWrites writes) {
    enum Action { RETURN_VOID, RETURN_VALUE, SKIP_INVOKE, SKIP_STATIC_REFRESH }

    Variant {
        if (method.equals("<clinit>") || action == Action.SKIP_STATIC_REFRESH) {
            if (!method.equals("<clinit>") || action != Action.SKIP_STATIC_REFRESH || !"()V".equals(desc)
                    || !Boolean.TRUE.equals(isStatic) || invoke != null || condition.argument() != null
                    || contains.size() < 2 || classMatch == null || !classMatch.hasStaticDestination()) {
                throw new IllegalArgumentException("Expected a guarded static refresh in <clinit>()V");
            }
        }
        // A bridge can replace a normal void call without returning from the constructor.
        if (method.equals("<init>") && (action != Action.SKIP_INVOKE || invoke == null || desc == null
                || !desc.endsWith(")V") || Boolean.TRUE.equals(isStatic))) {
            throw new IllegalArgumentException("Constructors require an exact void descriptor and SKIP_INVOKE");
        }
        if (writes != null && (action != Action.RETURN_VOID || invoke != null
                || (desc != null && !desc.endsWith(")V")) || (returns != null && !returns.equals("V")))) {
            throw new IllegalArgumentException("setFields requires RETURN_VOID at HEAD of a void method");
        }
        FieldWrites.rejectNestedMap(value);
        if (ResourceReader.matches(value)) {
            ResourceReader.validate(value.getAsJsonObject(), desc, invoke);
        }
        ReturnValue.validateHead(value, desc, action, invoke, storeField);
        if (storeField != null) {
            if (action != Action.RETURN_VALUE || invoke != null || Boolean.TRUE.equals(isStatic)) {
                throw new IllegalArgumentException("storeField requires RETURN_VALUE at HEAD of an instance method");
            }
            if (desc != null) ReturnValue.requireStorable(Type.getReturnType(desc));
            else if (returns != null) ReturnValue.requireStorable(Type.getType(returns));
        }
    }

    static Variant parse(JsonObject json) {
        JsonObject match = json.getAsJsonObject("match");
        InvokePoint invoke = InvokePoint.parse(json.get("at"));
        PatchCondition condition = PatchCondition.parse(json.getAsJsonObject("when"));
        JsonElement action = json.get("action");
        JsonObject options = action.isJsonObject() ? action.getAsJsonObject() : null;
        Action type = Action.valueOf(
                options == null ? action.getAsString() : options.get("type").getAsString());
        JsonElement value = options == null ? null : options.get("value");
        String storeField = options != null && options.has("storeField")
                ? options.get("storeField").getAsString() : null;
        if ((type == Action.RETURN_VALUE) != (value != null)) {
            throw new IllegalArgumentException("Invalid value for " + type);
        }
        if (type == Action.SKIP_INVOKE && (invoke == null || !invoke.desc().endsWith(")V"))) {
            throw new IllegalArgumentException("SKIP_INVOKE requires a void invocation");
        }
        if (invoke != null && condition.argument() != null) {
            throw new IllegalArgumentException("testArgument requires HEAD");
        }
        FieldWrites writes = options != null && (options.has("setFields") || options.has("ifNull") || options.has("ifEmpty"))
                ? FieldWrites.parse(options) : null;
        return new Variant(match.get("method").getAsString(),
                match.has("desc") ? match.get("desc").getAsString() : null,
                match.has("returns") ? match.get("returns").getAsString() : null,
                match.has("static") ? match.get("static").getAsBoolean() : null,
                features(match, "contains"), features(match, "absent"), invoke, condition, type, value, storeField,
                ClassMatch.parse(json.getAsJsonObject("classMatch")), writes);
    }

    private static List<InvokePoint> features(JsonObject match, String key) {
        if (!match.has(key)) return List.of();
        var entries = match.getAsJsonArray(key);
        List<InvokePoint> points = new ArrayList<>(entries.size());
        for (var entry : entries) points.add(InvokePoint.parse(entry));
        return points;
    }

    boolean matches(MethodNode candidate) {
        if (!method.equals(candidate.name) || (method.startsWith("<") && !method.equals("<init>")
                && action != Action.SKIP_STATIC_REFRESH)
                || (candidate.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0
                || (isStatic != null && isStatic != ((candidate.access & Opcodes.ACC_STATIC) != 0))
                || (desc != null && !desc.equals(candidate.desc))
                || (returns != null
                        && !returns.equals(Type.getReturnType(candidate.desc).getDescriptor()))) return false;
        for (var point : contains) if (!point.presentIn(candidate)) return false;
        for (var point : absent) if (point.presentIn(candidate)) return false;
        return true;
    }
}
