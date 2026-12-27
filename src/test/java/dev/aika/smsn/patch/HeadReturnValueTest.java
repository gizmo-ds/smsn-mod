package dev.aika.smsn.patch;

import dev.aika.smsn.SMSN;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.io.IOException;
import java.util.EnumSet;
import java.util.List;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;

class HeadReturnValueTest {
    private static final String ARGUMENT = "{\"preset\":\"ARGUMENT\",\"index\":%s}";
    private static final String STATES = "{\"preset\":\"EMPTY_ENUM_SET\",\"enumType\":\"java/lang/Thread$State\"}";
    private static final String STATES_DESC = "(Z)Ljava/util/EnumSet;";

    public static class Subject {
        public long wide(long first, double middle, long last) {
            return first;
        }

        public static String[] array(String[] original) {
            return null;
        }

        public static EnumSet<Thread.State> states(boolean fallback) {
            if (fallback) return EnumSet.noneOf(Thread.State.class);
            return EnumSet.of(Thread.State.NEW);
        }
    }

    private static Patch conditional(String method, String desc, String value) {
        return variants(method, """
                {"match":{"method":"%s","desc":"%s"},"at":"HEAD",
                 "when":{"config":"irisUpdateCheck","equals":true},
                 "action":{"type":"RETURN_VALUE","value":%s}}
                """.formatted(method, desc, value));
    }

    @Test
    @SuppressWarnings("unchecked")
    void liveSwitchPreservesOriginalBodiesAndReturnsTheSelectedArgumentOrFreshTypedSet() throws Exception {
        var patches = List.of(conditional("wide", "(JDJ)J", ARGUMENT.formatted(2)),
                conditional("array", "([Ljava/lang/String;)[Ljava/lang/String;", ARGUMENT.formatted(0)),
                conditional("states", STATES_DESC, STATES));
        boolean previous = SMSN.CONFIG.irisUpdateCheck;
        try {
            for (int flags : FRAME_FLAGS) {
                var node = readClass(Subject.class, flags);
                PatchEngine.applyChecked(node, patches, (patch, match) -> assertNotNull(match));
                Object target = instantiate(node);
                var type = target.getClass();
                var wide = type.getMethod("wide", long.class, double.class, long.class);
                var array = type.getMethod("array", String[].class);
                var states = type.getMethod("states", boolean.class);
                var original = new String[]{"value"};
                SMSN.CONFIG.irisUpdateCheck = true;
                assertEquals(42L, wide.invoke(target, 1L, 2d, 42L));
                assertSame(original, array.invoke(null, (Object) original));
                var first = (EnumSet<Thread.State>) states.invoke(null, false);
                assertTrue(first.isEmpty());
                assertTrue(first.add(Thread.State.BLOCKED));
                assertEquals(EnumSet.noneOf(Thread.State.class), states.invoke(null, false));
                SMSN.CONFIG.irisUpdateCheck = false;
                assertEquals(1L, wide.invoke(target, 1L, 2d, 42L));
                assertNull(array.invoke(null, (Object) original));
                assertEquals(EnumSet.of(Thread.State.NEW), states.invoke(null, false));
            }
        } finally {
            SMSN.CONFIG.irisUpdateCheck = previous;
        }
    }

    @Test
    void argumentRequiresAnExactTypeAndAnInRangeInteger() throws IOException {
        for (String desc : List.of("()I", "(I)V", "(I)Z", "(Ljava/lang/String;)Ljava/lang/Object;",
                "([I)[J", "(I)", "(I)II")) {
            assertThrows(IllegalArgumentException.class, () -> patch("read", desc, ARGUMENT.formatted(0)), desc);
        }
        String desc = "(" + "I".repeat(255) + ")I";
        assertDoesNotThrow(() -> patch("read", desc, ARGUMENT.formatted(254)));
        for (String index : List.of("-1", "255", "4294967296", "0.5", "1.0", "\"0\"", "true", "null")) {
            assertThrows(IllegalArgumentException.class, () -> patch("read", desc, ARGUMENT.formatted(index)), index);
        }
        var node = readClass(Subject.class, 0);
        var patch = patch("wide", "(JDJ)J", ARGUMENT.formatted(2));
        patch.select(node).method().maxLocals--;
        assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(node, List.of(patch)).get(patch.id()));
    }

    @Test
    void enumSetRequiresAnExactReturnAndInternalClassName() {
        for (String desc : List.of("()Ljava/util/Set;", "()Ljava/lang/Object;", "()[Ljava/util/EnumSet;")) {
            assertThrows(IllegalArgumentException.class, () -> patch("read", desc, STATES), desc);
        }
        for (String name : List.of("", "java.lang.Thread$State", "/State", "a//State", "a/", "La/State;", "[La/State;")) {
            assertThrows(IllegalArgumentException.class,
                    () -> patch("states", STATES_DESC, STATES.replace("java/lang/Thread$State", name)), name);
        }
    }

    @Test
    void presetsAreOnlyAvailableAsTopLevelHeadReturns() throws IOException {
        String desc = "(Ljava/util/EnumSet;)Ljava/util/EnumSet;";
        for (String value : List.of(ARGUMENT.formatted(0), STATES)) {
            assertThrows(IllegalArgumentException.class, () -> variants("read", """
                    {"match":{"method":"read","returns":"Ljava/util/EnumSet;"},
                     "action":{"type":"RETURN_VALUE","value":%s}}
                    """.formatted(value)));
            assertThrows(IllegalArgumentException.class, () -> variants("read", """
                    {"match":{"method":"read","desc":"%s"},"at":%s,"action":{"type":"RETURN_VALUE","value":%s}}
                    """.formatted(desc, START, value)));
            assertThrows(IllegalArgumentException.class, () -> variants("read", """
                    {"match":{"method":"read","desc":"%s"},"action":{"type":"RETURN_VALUE","storeField":"cached","value":%s}}
                    """.formatted(desc, value)));
            assertThrows(IllegalArgumentException.class,
                    () -> patch("read", desc, value.replace("}", ",\"extra\":true}")));
            var node = readTarget(0);
            assertThrows(IllegalArgumentException.class, () -> {
                var nested = patch("future", "()Ljava/util/concurrent/CompletableFuture;",
                        "{\"preset\":\"COMPLETED_FUTURE\",\"value\":" + value + "}");
                PatchEngine.applyChecked(node, List.of(nested), (p, match) -> assertNotNull(match));
            });
            assertThrows(IllegalArgumentException.class, () -> {
                var fields = variants("refresh", """
                        {"match":{"method":"refresh","desc":"()V"},"action":{"type":"RETURN_VOID",
                         "setFields":[{"name":"cached","value":%s}]}}
                        """.formatted(value));
                PatchEngine.applyChecked(node, List.of(fields), (p, match) -> assertNotNull(match));
            });
        }
    }

    @Test
    void newFieldWritesCannotBeBypassedByEitherPreset() throws IOException {
        for (var patch : List.of(patch("wide", "(JDJ)J", ARGUMENT.formatted(2)), patch("states", STATES_DESC, STATES))) {
            var node = readClass(Subject.class, 0);
            var method = patch.select(node).method();
            boolean isStatic = (method.access & ACC_STATIC) != 0;
            node.fields.add(new FieldNode(isStatic ? ACC_STATIC : 0, "cached", "Z", null, null));
            var update = new InsnList();
            if (!isStatic) update.add(new VarInsnNode(ALOAD, 0));
            update.add(new InsnNode(ICONST_1));
            update.add(new FieldInsnNode(isStatic ? PUTSTATIC : PUTFIELD, node.name, "cached", "Z"));
            method.instructions.insert(update);
            var before = method.instructions.toArray();
            assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(node, List.of(patch)).get(patch.id()));
            assertArrayEquals(before, method.instructions.toArray());
        }
    }

    @Test
    void onlyMetadataMaySeparateTheExactClassLiteralAndStaticNoneOf() throws IOException {
        var patch = patch("states", STATES_DESC, STATES);
        for (String change : List.of("metadata", "type", "string", "gap", "owner", "name", "descriptor", "opcode", "interface")) {
            var node = readClass(Subject.class, 0);
            var code = patch.select(node).method().instructions;
            var ldc = (LdcInsnNode) java.util.Arrays.stream(code.toArray())
                    .filter(insn -> insn instanceof LdcInsnNode).findFirst().orElseThrow();
            var call = (MethodInsnNode) ldc.getNext();
            switch (change) {
                case "metadata" -> {
                    var label = new LabelNode();
                    code.insertBefore(call, label);
                    code.insertBefore(call, new LineNumberNode(10, label));
                    code.insertBefore(call, new FrameNode(F_SAME1, 0, null, 1, new Object[]{"java/lang/Class"}));
                }
                case "type" -> ldc.cst = Type.getType(java.time.DayOfWeek.class);
                case "string" -> ldc.cst = "java/lang/Thread$State";
                case "gap" -> code.insert(ldc, new InsnNode(NOP));
                case "owner" -> call.owner = "other/EnumSet";
                case "name" -> call.name = "allOf";
                case "descriptor" -> call.desc = "(Ljava/lang/Class;)Ljava/util/Set;";
                case "opcode" -> call.setOpcode(INVOKEVIRTUAL);
                case "interface" -> call.itf = true;
            }
            var before = code.toArray();
            var status = PatchEngine.apply(node, List.of(patch)).get(patch.id());
            if (change.equals("metadata")) {
                assertEquals(PatchStatus.APPLIED, status);
            } else {
                assertEquals(PatchStatus.SKIPPED, status, change);
                assertArrayEquals(before, code.toArray(), change);
                assertThrows(IllegalArgumentException.class,
                        () -> PatchEngine.applyChecked(node, List.of(patch), (p, match) -> {}), change);
            }
        }
    }
}
