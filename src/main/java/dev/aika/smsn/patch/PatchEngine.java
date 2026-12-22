package dev.aika.smsn.patch;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import static org.objectweb.asm.Opcodes.*;

final class PatchEngine {

    private PatchEngine() {
    }

    private record Plan(String id, Runnable commit) {}

    static void apply(ClassNode target, List<Patch> patches) {
        var log = LoggerFactory.getLogger(PatchEngine.class);
        try {
            applyChecked(target, patches, (patch, match) -> {
                if (match == null) log.warn("Skipping {}: no matching variant in {}", patch.id(), target.name);
            });
        } catch (IllegalArgumentException e) {
            log.warn("Skipping patches for {}: {}", target.name, e.getMessage());
        }
    }

    // Runtime logs incompatible mods; offline verification must fail instead. Neither rewrites a partial plan.
    static void applyChecked(ClassNode target, List<Patch> patches, BiConsumer<Patch, Patch.Match> selected) {
        Map<MethodNode, Plan> plans = new LinkedHashMap<>();
        for (Patch patch : patches) {
            try {
                Patch.Match match = patch.select(target);
                if (match == null && patch.optional() && !patch.hasTargetMethod(target)) continue;
                selected.accept(patch, match);
                if (match == null) continue;
                MethodNode method = match.method();
                Plan previous = plans.get(method);
                if (previous != null) {
                    throw new IllegalArgumentException("Conflicts with " + previous.id()
                            + " at " + method.name + method.desc);
                }
                Plan plan = match.variant().action() == Variant.Action.SKIP_INVOKE
                        ? skipInvoke(target, patch.id(), match) : earlyReturn(target, patch.id(), match);
                plans.put(method, plan);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(patch.id() + ": " + e.getMessage(), e);
            }
        }
        for (Plan plan : plans.values()) plan.commit().run();
    }

    private static Plan earlyReturn(ClassNode target, String id, Patch.Match match) {
        MethodNode method = match.method();
        Variant variant = match.variant();
        MethodInsnNode call = match.call();
        Type type = Type.getReturnType(method.desc);
        InsnList guard = new InsnList();
        LabelNode branch = new LabelNode();
        boolean head = call == null;
        int stack = variant.condition().emit(guard, method);
        // HEAD branches past the return on a miss. INVOKE branches to a separate exit on a hit.
        boolean expected = variant.condition().expected();
        boolean jumpIfTrue = head ? !expected : expected;
        guard.add(new JumpInsnNode(jumpIfTrue ? IFNE : IFEQ, branch));
        InsnList out = head ? guard : new InsnList();
        if (!head) {
            out.add(branch);
            stack += InvokePoint.emitExitFrame(target.name, method, call, out);
        }
        if (variant.action() == Variant.Action.RETURN_VOID) {
            if (type.getSort() != Type.VOID) throw new IllegalArgumentException("RETURN_VOID requires void");
            out.add(new InsnNode(RETURN));
        } else if (variant.storeField() != null) {
            if ((method.access & ACC_STATIC) != 0) {
                throw new IllegalArgumentException("storeField requires an instance method");
            }
            stack = Math.max(stack,
                    ReturnValue.emitStored(out, target, type, variant.value(), variant.storeField()));
        } else {
            stack = Math.max(stack, ReturnValue.emit(out, type, variant.value()));
        }
        if (head) {
            out.add(branch);
            addEntryFrame(out, target.name, method);
        }
        int maxStack = Math.max(method.maxStack, stack);
        return new Plan(id, () -> {
            if (head) method.instructions.insert(guard);
            else {
                method.instructions.insertBefore(call, guard);
                method.instructions.add(out);
            }
            method.maxStack = maxStack;
        });
    }

    private static Plan skipInvoke(ClassNode target, String id, Patch.Match match) {
        MethodNode method = match.method();
        MethodInsnNode call = match.call();
        PatchCondition condition = match.variant().condition();
        if (call.getOpcode() == INVOKESPECIAL || (target.access & ACC_INTERFACE) != 0) {
            throw new IllegalArgumentException("Unsupported call or target for SKIP_INVOKE");
        }
        // A static bridge consumes exactly the same operands as the call. This keeps argument
        // evaluation, the caller's stack maps and the control flow after the call intact.
        String name = "smsn$skip$" + id.replace(':', '$');
        String desc = call.getOpcode() == INVOKESTATIC ? call.desc
                : "(L" + call.owner + ";" + call.desc.substring(1);
        for (var existing : target.methods) {
            if (name.equals(existing.name) && desc.equals(existing.desc)) {
                throw new IllegalArgumentException("Duplicate call bridge: " + name);
            }
        }
        MethodNode bridge = new MethodNode(ACC_PRIVATE | ACC_STATIC | ACC_SYNTHETIC, name, desc, null, null);
        InsnList out = bridge.instructions;
        LabelNode skip = new LabelNode();
        int stack = condition.emit(out, bridge);
        out.add(new JumpInsnNode(condition.expected() ? IFNE : IFEQ, skip));
        int slot = 0;
        for (Type arg : Type.getArgumentTypes(desc)) {
            out.add(new VarInsnNode(arg.getOpcode(ILOAD), slot));
            slot += arg.getSize();
        }
        out.add(new MethodInsnNode(call.getOpcode(), call.owner, call.name, call.desc, call.itf));
        out.add(skip);
        out.add(new FrameNode(F_SAME, 0, null, 0, null));
        out.add(new InsnNode(RETURN));
        bridge.maxLocals = slot;
        bridge.maxStack = Math.max(stack, slot);
        var replacement = new MethodInsnNode(INVOKESTATIC, target.name, name, desc, false);
        return new Plan(id, () -> {
            target.methods.add(bridge);
            method.instructions.set(call, replacement);
        });
    }

    private static void addEntryFrame(InsnList out, String owner, MethodNode method) {
        boolean atEntry = true;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn.getOpcode() >= 0) atEntry = false;
            if (insn instanceof FrameNode frame) {
                if (atEntry) return; // e.g. a loop already branches to offset zero
                if (frame.type == F_NEW) break;
                out.add(new FrameNode(F_SAME, 0, null, 0, null));
                return;
            }
        }
        Type[] args = Type.getArgumentTypes(method.desc);
        boolean instance = (method.access & ACC_STATIC) == 0;
        Object[] locals = new Object[args.length + (instance ? 1 : 0)];
        int i = 0;
        if (instance) locals[i++] = owner;
        for (Type arg : args) {
            locals[i++] = switch (arg.getSort()) {
                case Type.OBJECT, Type.ARRAY -> arg.getInternalName();
                case Type.FLOAT -> FLOAT;
                case Type.LONG -> LONG;
                case Type.DOUBLE -> DOUBLE;
                default -> INTEGER;
            };
        }
        out.add(new FrameNode(F_NEW, locals.length, locals, 0, null));
    }
}
