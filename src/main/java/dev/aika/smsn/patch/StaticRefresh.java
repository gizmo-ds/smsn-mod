package dev.aika.smsn.patch;

import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.List;

import static org.objectweb.asm.Opcodes.*;

/** Branch around one optional refresh, keeping the original fallback and final field assignment. */
public record StaticRefresh(LabelNode start, LabelNode join, FieldInsnNode field, List<MethodInsnNode> calls) {
    public static StaticRefresh inspect(ClassNode target, MethodNode method) {
        if (!method.name.equals("<clinit>") || !method.desc.equals("()V") || (method.access & ACC_STATIC) == 0
                || method.tryCatchBlocks.size() != 1) throw unsafe();
        var block = method.tryCatchBlocks.get(0);
        if (block.type == null || block.handler == null) throw unsafe();

        // The handler already reaches the join with the fallback in slot zero. Branch there
        // before entering the try, with the same locals and empty stack. No new frames needed.
        var prefix = instructions(method.instructions.getFirst(), block.start);
        var success = instructions(block.end, block.handler);
        if (prefix.size() != 2 || !(prefix.get(0) instanceof MethodInsnNode factory)
                || factory.getOpcode() != INVOKESTATIC || !local(prefix.get(1), ASTORE, 0)
                || success.size() != 1 || !(success.get(0) instanceof JumpInsnNode exit)
                || exit.getOpcode() != GOTO) throw unsafe();

        var handler = instructions(block.handler, exit.label);
        if (handler.size() != 3 || !local(handler.get(0), ASTORE, 1) || !local(handler.get(1), ALOAD, 1)
                || !(handler.get(2) instanceof MethodInsnNode log) || log.getOpcode() != INVOKEVIRTUAL
                || !log.owner.equals(block.type) || !log.name.equals("printStackTrace") || !log.desc.equals("()V")) {
            throw unsafe();
        }
        var tail = instructions(exit.label, null);
        if (tail.size() != 3 || !local(tail.get(0), ALOAD, 0) || !(tail.get(1) instanceof FieldInsnNode write)
                || write.getOpcode() != PUTSTATIC || !write.owner.equals(target.name)
                || !factory.desc.equals("()" + write.desc) || !write.desc.startsWith("L")
                || tail.get(2).getOpcode() != RETURN) throw unsafe();

        // Only a straight-line expression assigning the same local may be skipped. Require
        // every ordinary call in order, so an added registration or cleanup rejects the patch.
        var body = instructions(block.start, block.end);
        if (body.isEmpty() || !local(body.remove(body.size() - 1), ASTORE, 0)) throw unsafe();
        List<MethodInsnNode> calls = new ArrayList<>();
        calls.add(factory);
        for (var insn : body) {
            if (insn instanceof MethodInsnNode call) calls.add(call);
            else if (insn instanceof InvokeDynamicInsnNode lambda) {
                if (!lambda.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                        || !lambda.bsm.getName().equals("metafactory") || !lambda.desc.startsWith("()L")) throw unsafe();
            } else if (insn.getOpcode() != NEW && insn.getOpcode() != DUP
                    && !(insn instanceof LdcInsnNode literal && literal.cst instanceof String)) throw unsafe();
        }
        return new StaticRefresh(block.start, exit.label, write, calls);
    }

    private static List<AbstractInsnNode> instructions(AbstractInsnNode start, AbstractInsnNode end) {
        List<AbstractInsnNode> result = new ArrayList<>();
        for (var insn = start; insn != end; insn = insn.getNext()) {
            if (insn == null) throw unsafe();
            if (insn.getOpcode() >= 0) result.add(insn);
        }
        return result;
    }

    private static boolean local(AbstractInsnNode insn, int opcode, int index) {
        return insn instanceof VarInsnNode local && local.getOpcode() == opcode && local.var == index;
    }

    private static IllegalArgumentException unsafe() {
        return new IllegalArgumentException("Unexpected static refresh structure in <clinit>");
    }
}
