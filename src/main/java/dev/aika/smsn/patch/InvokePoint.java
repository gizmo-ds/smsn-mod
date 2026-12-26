package dev.aika.smsn.patch;

import com.google.gson.JsonElement;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import static org.objectweb.asm.Opcodes.*;

/** Exact method invocation, immediately before the call (after receiver and argument evaluation). */
record InvokePoint(String owner, String name, String desc, String catchType) {
    static InvokePoint parse(JsonElement at) {
        if (at == null || (at.isJsonPrimitive() && "HEAD".equals(at.getAsString()))) return null;
        var point = at.getAsJsonObject();
        if (!"INVOKE".equals(point.get("type").getAsString())) {
            throw new IllegalArgumentException("Unknown injection point");
        }
        var handler = point.get("catch");
        if (handler != null && (!handler.isJsonPrimitive() || !handler.getAsJsonPrimitive().isString()
                || !handler.getAsString().matches("[^.;\\[/]+(?:/[^.;\\[/]+)*"))) {
            throw new IllegalArgumentException("Expected an internal class name for INVOKE catch");
        }
        return new InvokePoint(point.get("owner").getAsString(), point.get("name").getAsString(),
                point.get("desc").getAsString(), handler == null ? null : handler.getAsString());
    }

    private boolean matches(MethodInsnNode call) {
        return owner.equals(call.owner) && name.equals(call.name) && desc.equals(call.desc);
    }

    boolean presentIn(MethodNode method) {
        for (var insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && matches(call)) return true;
        }
        return false;
    }

    // Absence excludes a variant. Ambiguous or unsafe calls must abort selection, not fall through.
    MethodInsnNode locate(MethodNode method) {
        MethodInsnNode found = null;
        boolean monitor = false;
        for (var insn : method.instructions) {
            if (insn.getOpcode() == MONITORENTER) monitor = true;
            if (insn instanceof MethodInsnNode call && matches(call)) {
                if (found != null) throw new IllegalArgumentException("Ambiguous invocation: " + this);
                found = call;
            }
        }
        if (found == null) return null;
        if (monitor) throw new IllegalArgumentException("Explicit monitor in method");
        // Every enclosing handler must match. Finally and resource cleanup can use catch-all or Throwable.
        int index = method.instructions.indexOf(found);
        boolean caught = false;
        for (var block : method.tryCatchBlocks) {
            if (method.instructions.indexOf(block.start) > index
                    || index >= method.instructions.indexOf(block.end)) continue;
            if (block.type == null || block.type.equals("java/lang/Throwable") || !block.type.equals(catchType)) {
                throw new IllegalArgumentException("Invocation inside a protected region");
            }
            caught = true;
        }
        if (catchType != null && !caught) {
            throw new IllegalArgumentException("Expected invocation protected by catch " + catchType);
        }
        return found;
    }

    static int emitExitFrame(String owner, MethodNode method, MethodInsnNode call, InsnList out) {
        Frame<BasicValue> frame;
        try {
            frame = new Analyzer<>(new BasicInterpreter()).analyze(owner, method)[method.instructions.indexOf(call)];
        } catch (AnalyzerException e) {
            throw new IllegalArgumentException("Cannot analyze invocation: " + e.getMessage(), e);
        }
        int count = Type.getArgumentTypes(call.desc).length + (call.getOpcode() == INVOKESTATIC ? 0 : 1);
        if (frame == null || frame.getStackSize() != count) {
            throw new IllegalArgumentException("Expected only the invocation operands on the stack");
        }

        // Only the cancellation branch reaches this appended block. No local is live here,
        // and references can merge to Object because the operands are immediately discarded.
        Object[] stack = new Object[count];
        int slots = 0;
        for (int i = 0; i < count; i++) {
            BasicValue value = frame.getStack(i);
            slots += value.getSize();
            if (value.isReference()) stack[i] = "java/lang/Object";
            else if (value == BasicValue.INT_VALUE) stack[i] = INTEGER;
            else if (value == BasicValue.FLOAT_VALUE) stack[i] = FLOAT;
            else if (value == BasicValue.LONG_VALUE) stack[i] = LONG;
            else if (value == BasicValue.DOUBLE_VALUE) stack[i] = DOUBLE;
            else throw new IllegalArgumentException("Unsupported invocation operand");
        }
        out.add(new FrameNode(PatchEngine.fullFrameFormat(method), 0, null, count, stack));
        for (int i = count - 1; i >= 0; i--) {
            out.add(new InsnNode(frame.getStack(i).getSize() == 2 ? POP2 : POP));
        }
        return slots;
    }
}
