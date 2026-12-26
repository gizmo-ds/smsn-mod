package dev.aika.smsn.patch;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.commons.AnalyzerAdapter;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class InvokePatchTest {
    public static class RangeList extends ArrayList<String> {
        public void dropFirst() {
            removeRange(0, 1);
        }
    }

    private static List<String> invokeProtected(int flags, String method, String catchType) throws Exception {
        var rule = JsonParser.parseString("""
                {"match":{"method":"%s"},"action":"RETURN_VOID",
                 "at":{"type":"INVOKE","owner":"java/util/function/Consumer","name":"accept","desc":"(Ljava/lang/Object;)V"}}
                """.formatted(method)).getAsJsonObject();
        if (catchType != null) rule.getAsJsonObject("at").addProperty("catch", catchType);
        var type = transform(flags, new Patch(method, List.of(Variant.parse(rule)))).getClass();
        List<String> events = new ArrayList<>(List.of("argument", "setup"));
        Consumer<String> log = events::add;
        type.getMethod(method, Consumer.class, List.class).invoke(null, log, events);
        return events;
    }

    @Test
    void invokeReturnsAfterSetupButBeforeCallAndRemainder() throws Exception {
        for (int flags : FRAME_FLAGS) {
            Class<?> type = transform(flags, atStart("init"),
                    new Patch("wide", List.of(new Variant("wideCall", null, null, true, List.of(), List.of(),
                            new InvokePoint("java/lang/Math", "abs", "(J)J", null), PatchCondition.ALWAYS,
                            Variant.Action.RETURN_VALUE, JsonParser.parseString("-1"), null, null, null)))).getClass();
            List<String> events = new ArrayList<>();
            var init = type.getMethod("init", Thread.class, List.class);
            init.invoke(null, null, events);
            assertTrue(events.isEmpty());
            init.invoke(null, new Thread() {
                public void start() {
                    events.add("start");
                }
            }, events);
            assertEquals(List.of("setup"), events);
            assertEquals(-1L, type.getMethod("wideCall", long.class).invoke(null, -3L));
        }
    }

    @Test
    void ambiguousMissingAndProtectedCallsDoNotCancel() throws Exception {
        assertEquals(List.of("start", "start"), runWorker("twice", atStart("twice")));
        assertEquals(List.of("start", "cleanup"), runWorker("guarded", atStart("guarded")));
        Patch missing = variants("missing", """
                {"match":{"method":"init","static":true},"action":"RETURN_VOID",
                 "at":{"type":"INVOKE","owner":"java/lang/Thread","name":"start","desc":"(I)V"}}
                """);
        assertEquals(List.of("setup", "start", "after"), runWorker("init", missing));
    }

    @Test
    void onlyExactTypedCatchAllowsReturnAfterArgumentEvaluation() throws Exception {
        for (int flags : FRAME_FLAGS) {
            assertEquals(List.of("setup"), invokeProtected(flags, "caught", "java/lang/IllegalArgumentException"));
        }
        var original = List.of("setup", "argument", "after");
        assertEquals(original, invokeProtected(0, "caught", null));
        assertEquals(original, invokeProtected(0, "caught", "java/lang/RuntimeException"));
    }

    @Test
    void declaredCatchMustCoverTheInvocation() throws Exception {
        var patch = variants("uncaught", """
                {"match":{"method":"init"},"action":"RETURN_VOID",
                 "at":{"type":"INVOKE","owner":"java/lang/Thread","name":"start","desc":"()V",
                       "catch":"java/lang/Exception"}}
                """);
        var target = readTarget(ClassReader.EXPAND_FRAMES);
        var failure = assertThrows(IllegalArgumentException.class, () ->
                PatchEngine.applyChecked(target, List.of(patch), (selected, match) -> fail("Unexpected selection")));
        assertTrue(failure.getMessage().contains("java/lang/Exception"));
        assertEquals(List.of("setup", "start", "after"), runWorker("init", patch));
    }

    @Test
    void catchPermissionCannotBypassCleanup() throws Exception {
        assertEquals(List.of("setup", "argument", "cleanup"),
                invokeProtected(0, "nested", "java/lang/IllegalArgumentException"));
        assertEquals(List.of("setup", "argument", "closed"),
                invokeProtected(0, "resource", "java/lang/Throwable"));
    }

    @Test
    void skipInvokeEvaluatesArgumentsAndContinuesLoop() throws Exception {
        var skip = variants("example:log", """
                {"match":{"method":"register"},"action":"SKIP_INVOKE",
                 "at":{"type":"INVOKE","owner":"java/util/function/Consumer","name":"accept","desc":"(Ljava/lang/Object;)V"}}
                """);
        for (int flags : FRAME_FLAGS) {
            var target = readTarget(flags);
            PatchEngine.apply(target, List.of(skip));
            if (flags == ClassReader.EXPAND_FRAMES) {
                // A downstream visitor sees the in-memory tree before ClassWriter normalizes frames.
                for (var method : target.methods) {
                    method.accept(new AnalyzerAdapter(target.name, method.access, method.name, method.desc, null));
                }
            }
            Object instance = instantiate(target);
            List<String> events = new ArrayList<>(List.of("first", "second"));
            List<String> logged = new ArrayList<>();
            Consumer<String> log = logged::add;
            var register = instance.getClass().getMethod("register", Consumer.class, List.class);
            assertEquals(2, register.invoke(instance, log, events));
            assertEquals(List.of("registered", "registered"), events);
            assertTrue(logged.isEmpty());
        }
    }

    @Test
    void skipInvokeDoesNotWidenProtectedReceiverToSuperclass() throws Exception {
        var target = readClass(RangeList.class, ClassReader.EXPAND_FRAMES);
        // javac normally names RangeList. A reference through ArrayList is also legal on this.
        for (var method : target.methods) {
            for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.name.equals("removeRange")) {
                    call.owner = target.superName;
                }
            }
        }
        var skip = variants("example:range", """
                {"match":{"method":"dropFirst"},"action":"SKIP_INVOKE",
                 "at":{"type":"INVOKE","owner":"java/util/ArrayList","name":"removeRange","desc":"(II)V"}}
                """);
        var failure = assertThrows(IllegalArgumentException.class, () ->
                PatchEngine.applyChecked(target, List.of(skip), (patch, match) -> assertNotNull(match)));
        assertTrue(failure.getMessage().contains("protected superclass"));
        assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(target, List.of(skip)).get(skip.id()));
        var list = (ArrayList<?>) instantiate(target);
        list.add(null);
        list.getClass().getMethod("dropFirst").invoke(list);
        assertTrue(list.isEmpty());
    }

    @Test
    void skipInvokeRejectsCallsWithReturnValues() {
        var json = JsonParser.parseString("""
                {"match":{"method":"wideCall"},"action":"SKIP_INVOKE",
                 "at":{"type":"INVOKE","owner":"java/lang/Math","name":"abs","desc":"(J)J"}}
                """).getAsJsonObject();
        assertThrows(IllegalArgumentException.class, () -> Variant.parse(json));
    }
}
