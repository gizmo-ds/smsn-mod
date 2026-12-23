package dev.aika.smsn.patch;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.AnalyzerAdapter;
import org.objectweb.asm.tree.*;

import java.util.List;

import static org.objectweb.asm.Opcodes.*;

final class ResourceReader {
    private ResourceReader() {
    }

    static boolean matches(JsonElement value) {
        return value instanceof JsonObject spec && spec.has("preset")
                && "RESOURCE_READER".equals(spec.get("preset").getAsString());
    }

    static void validate(JsonObject spec, String desc, InvokePoint invoke) {
        if (invoke == null || !"java/lang/Exception".equals(invoke.catchType()) || desc == null
                || !desc.endsWith(")Ljava/io/BufferedReader;") || spec.size() != 2 || !spec.has("pathArgument")) {
            throw new IllegalArgumentException("RESOURCE_READER requires a BufferedReader descriptor and caught INVOKE");
        }
        int index = spec.get("pathArgument").getAsInt();
        Type[] args = Type.getArgumentTypes(desc);
        if (index < 0 || index >= args.length || !args[index].equals(Type.getType(String.class))) {
            throw new IllegalArgumentException("Expected String pathArgument at index " + index);
        }
    }

    // Keep the read inside the original try block: a missing resource must reach the mod's fallback.
    static int emit(String owner, MethodNode method, MethodInsnNode call, InsnList out, Variant variant) {
        int position = method.instructions.indexOf(call);
        if (method.tryCatchBlocks.stream().noneMatch(block -> method.instructions.indexOf(block.start) <= position
                && position < method.instructions.indexOf(block.end))) {
            throw new IllegalArgumentException("RESOURCE_READER requires an enclosing exception handler");
        }
        int index = variant.value().getAsJsonObject().get("pathArgument").getAsInt();
        Type[] args = Type.getArgumentTypes(method.desc);
        int slot = (method.access & ACC_STATIC) == 0 ? 1 : 0;
        for (int i = 0; i < index; i++) slot += args[i].getSize();
        if (slot >= method.maxLocals) {
            throw new IllegalArgumentException("RESOURCE_READER path argument exceeds maxLocals");
        }

        // Replay only a straight-line prefix. The continuation needs exact locals and operand types,
        // not the erased references used by the ordinary discard-and-return exit block.
        var state = new AnalyzerAdapter(owner, method.access, method.name, method.desc, null);
        for (var insn = method.instructions.getFirst(); insn != call; insn = insn.getNext()) {
            if (insn instanceof FrameNode || insn instanceof JumpInsnNode || insn instanceof TableSwitchInsnNode
                    || insn instanceof LookupSwitchInsnNode || state.stack == null) {
                throw new IllegalArgumentException("RESOURCE_READER requires a straight-line invocation prefix");
            }
            try {
                insn.accept(state);
            } catch (IndexOutOfBoundsException e) {
                throw new IllegalArgumentException("Invalid RESOURCE_READER prefix at opcode " + insn.getOpcode(), e);
            }
        }
        if (state.stack == null || slot >= state.locals.size() || !"java/lang/String".equals(state.locals.get(slot))) {
            throw new IllegalArgumentException("RESOURCE_READER path argument no longer available");
        }
        Object[] locals = frameTypes(state.locals);
        Object[] stack = frameTypes(state.stack);
        LabelNode resume = new LabelNode();
        out.add(new JumpInsnNode(variant.condition().expected() ? IFEQ : IFNE, resume));
        for (int i = stack.length - 1; i >= 0; i--) {
            out.add(new InsnNode(stack[i] == LONG || stack[i] == DOUBLE ? POP2 : POP));
        }
        out.add(new TypeInsnNode(NEW, "java/io/BufferedReader"));
        out.add(new InsnNode(DUP));
        out.add(new TypeInsnNode(NEW, "java/io/InputStreamReader"));
        out.add(new InsnNode(DUP));
        out.add(new LdcInsnNode(Type.getObjectType(owner)));
        out.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Class", "getClassLoader", "()Ljava/lang/ClassLoader;", false));
        out.add(new VarInsnNode(ALOAD, slot));
        out.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/ClassLoader", "getResourceAsStream",
                "(Ljava/lang/String;)Ljava/io/InputStream;", false));
        out.add(new FieldInsnNode(GETSTATIC, "java/nio/charset/StandardCharsets", "UTF_8", "Ljava/nio/charset/Charset;"));
        out.add(new MethodInsnNode(INVOKESPECIAL, "java/io/InputStreamReader", "<init>",
                "(Ljava/io/InputStream;Ljava/nio/charset/Charset;)V", false));
        out.add(new MethodInsnNode(INVOKESPECIAL, "java/io/BufferedReader", "<init>", "(Ljava/io/Reader;)V", false));
        out.add(new InsnNode(ARETURN));
        out.add(resume);
        out.add(new FrameNode(PatchEngine.fullFrameFormat(method), locals.length, locals, stack.length, stack));
        return Math.max(6, state.stack.size() + 1);
    }

    // A new full frame changes the base of the first relative frame (often the catch handler).
    static void rebaseFirstFrame(String owner, MethodNode method) {
        for (var insn : method.instructions) {
            if (!(insn instanceof FrameNode frame)) continue;
            if (frame.type == F_NEW || frame.type == F_FULL) return;
            String receiver = (method.access & ACC_STATIC) == 0 ? owner : null;
            var locals = PatchEngine.expandedEntryFrame(receiver, Type.getArgumentTypes(method.desc)).local;
            if (frame.type == F_APPEND) locals.addAll(frame.local);
            if (frame.type == F_CHOP) locals.subList(locals.size() - frame.local.size(), locals.size()).clear();
            frame.local = locals;
            frame.type = F_FULL;
            if (frame.stack == null) frame.stack = List.of();
            return;
        }
    }

    private static Object[] frameTypes(List<Object> slots) {
        // AnalyzerAdapter pads category-2 values with TOP; FrameNode counts them once.
        int count = 0;
        for (int i = 0; i < slots.size(); i++) {
            Object type = slots.get(i);
            if (type instanceof Label) throw new IllegalArgumentException("Uninitialized object at resource read");
            if (type == LONG || type == DOUBLE) i++;
            slots.set(count++, type);
        }
        return slots.subList(0, count).toArray();
    }
}
