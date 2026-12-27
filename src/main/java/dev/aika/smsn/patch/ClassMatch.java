package dev.aika.smsn.patch;

import com.google.gson.JsonObject;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.List;

/** Every listed member must be declared by the target class itself. */
record ClassMatch(List<Member> fields, List<Member> methods) {
    private record Member(String name, String desc, Boolean isStatic) {
        boolean matches(String candidateName, String candidateDesc, int access) {
            return name.equals(candidateName) && (desc == null || desc.equals(candidateDesc))
                    && (isStatic == null || isStatic == ((access & Opcodes.ACC_STATIC) != 0));
        }
    }

    static ClassMatch parse(JsonObject json) {
        return json == null ? null : new ClassMatch(members(json, "fields"), members(json, "methods"));
    }

    private static List<Member> members(JsonObject json, String key) {
        if (!json.has(key)) return List.of();
        var entries = json.getAsJsonArray(key);
        List<Member> members = new ArrayList<>(entries.size());
        for (var entry : entries) {
            var member = entry.getAsJsonObject();
            members.add(new Member(member.get("name").getAsString(),
                    member.has("desc") ? member.get("desc").getAsString() : null,
                    member.has("static") ? member.get("static").getAsBoolean() : null));
        }
        return members;
    }

    boolean hasStaticDestination() {
        return fields.size() == 1 && Boolean.TRUE.equals(fields.get(0).isStatic()) && fields.get(0).desc() != null;
    }

    boolean matchesDestination(String name, String desc) {
        return hasStaticDestination() && fields.get(0).matches(name, desc, Opcodes.ACC_STATIC);
    }

    boolean matches(ClassNode target) {
        fields: for (Member required : fields) {
            for (var field : target.fields) {
                if (required.matches(field.name, field.desc, field.access)) continue fields;
            }
            return false;
        }
        methods: for (Member required : methods) {
            for (var method : target.methods) {
                if (required.matches(method.name, method.desc, method.access)) continue methods;
            }
            return false;
        }
        return true;
    }
}
