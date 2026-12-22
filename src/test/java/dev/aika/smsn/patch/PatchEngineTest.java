package dev.aika.smsn.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class PatchEngineTest {
    static AutoCloseable resourceFor(List<String> events) {
        return () -> events.add("closed");
    }

    public static class Parent {
        protected List<String> inherited;
    }

    public static class Target extends Parent {
        private List<String> cached = List.of("initial");
        private Map<String, String> index = Map.of("old", "value");
        private int[][] matrix;
        private static List<String> shared;
        private final List<String> fixed = List.of();
        private Collection<String> broader;
        private long count;

        public List<String> load() {
            return cached == null ? List.of() : cached;
        }

        public static List<String> staticItems() {
            return List.of("old");
        }

        public Map<String, String> lookup() {
            return index;
        }

        public static void run() {
            throw new AssertionError();
        }

        public static void init(Thread worker, List<String> events) {
            if (worker == null) return;
            events.add("setup");
            worker.start();
            events.add("after");
        }

        public static void twice(Thread worker) {
            worker.start();
            worker.start();
        }

        public static void caught(java.util.function.Consumer<String> log, List<String> events) {
            try {
                log.accept(events.remove(0));
            } catch (IllegalArgumentException e) {
                events.add("caught");
            }
            events.add("after");
        }

        public static void nested(java.util.function.Consumer<String> log, List<String> events) {
            try {
                log.accept(events.remove(0));
            } catch (IllegalArgumentException e) {
                events.add("caught");
            } finally {
                events.add("cleanup");
            }
        }

        public static void resource(java.util.function.Consumer<String> log, List<String> events) throws Exception {
            try (AutoCloseable resource = resourceFor(events)) {
                log.accept(events.remove(0));
            }
        }

        public int register(java.util.function.Consumer<String> log, List<String> events) {
            for (int i = 0; i < 2; i++) {
                log.accept(events.remove(0));
                events.add("registered");
            }
            return events.size();
        }

        public static long wideCall(long n) {
            return Math.abs(n);
        }

        public static void guarded(Thread worker, List<String> events) {
            try {
                worker.start();
            } finally {
                events.add("cleanup");
            }
        }

        public boolean flag(long n, double d, String[] strings) {
            return n > d && strings != null;
        }

        public int number() {
            return 42;
        }

        public int number(int n) {
            return n;
        }

        public long wide() {
            return -1;
        }

        public String text() {
            return "original";
        }

        public List<String> items() {
            return List.of("old");
        }

        public Set<String> names() {
            return Set.of("old");
        }

        public int[][] array() {
            return null;
        }

        public CompletableFuture<?> future() {
            return null;
        }

        public CompletableFuture<?> pending() {
            return null;
        }
    }

    private static Patch patch(String name, String desc, String value) {
        return new Patch(name, List.of(new Variant(name, desc, null, null, List.of(), List.of(), null,
                PatchCondition.ALWAYS, value == null ? Variant.Action.RETURN_VOID : Variant.Action.RETURN_VALUE,
                value == null ? null : JsonParser.parseString(value), null, null)));
    }

    private static Patch variants(String id, String json) {
        List<Variant> variants = new ArrayList<>();
        for (JsonElement element : JsonParser.parseString("[" + json + "]").getAsJsonArray()) {
            variants.add(Variant.parse(element.getAsJsonObject()));
        }
        return new Patch(id, variants);
    }

    private static ClassNode readTarget(int flags) throws IOException {
        ClassNode target = new ClassNode();
        try (var input = Target.class.getResourceAsStream("PatchEngineTest$Target.class")) {
            new ClassReader(input).accept(target, flags);
        }
        return target;
    }

    private static Object transform(int flags, Patch... patches) throws ReflectiveOperationException, IOException {
        ClassNode target = readTarget(flags);
        PatchEngine.apply(target, List.of(patches));
        // Don't let ASM recompute frames or stack sizes: the JVM must accept the emitted code as-is.
        ClassWriter writer = new ClassWriter(0);
        target.accept(writer);
        Class<?> result = MethodHandles.lookup().defineHiddenClass(writer.toByteArray(), true).lookupClass();
        return result.getConstructor().newInstance();
    }

    private static Patch atStart(String method) {
        return variants(method, """
                {
                  "match": {
                    "method": "%s",
                    "static": true,
                    "returns": "V"
                  },
                  "at": {
                    "type": "INVOKE",
                    "owner": "java/lang/Thread",
                    "name": "start",
                    "desc": "()V"
                  },
                  "action": "RETURN_VOID"
                }
                """.formatted(method));
    }

    @Test
    void invokeReturnsAfterSetupButBeforeCallAndRemainder() throws Exception {
        for (int flags : new int[]{0, ClassReader.EXPAND_FRAMES}) {
            Class<?> type = transform(flags, atStart("init"),
                    new Patch("wide", List.of(new Variant("wideCall", null, null, true, List.of(), List.of(),
                            new InvokePoint("java/lang/Math", "abs", "(J)J", null), PatchCondition.ALWAYS,
                            Variant.Action.RETURN_VALUE, JsonParser.parseString("-1"), null, null)))).getClass();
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
                {
                  "match": {
                    "method": "init",
                    "static": true
                  },
                  "action": "RETURN_VOID",
                  "at": {
                    "type": "INVOKE",
                    "owner": "java/lang/Thread",
                    "name": "start",
                    "desc": "(I)V"
                  }
                }
                """);
        assertEquals(List.of("setup", "start", "after"), runWorker("init", missing));
    }

    private static final String START = """
            {
              "type": "INVOKE",
              "owner": "java/lang/Thread",
              "name": "start",
              "desc": "()V"
            }
            """;

    private static final String INTERRUPT = """
            {
              "type": "INVOKE",
              "owner": "java/lang/Thread",
              "name": "interrupt",
              "desc": "()V"
            }
            """;

    private static List<String> runWorker(String method, Patch patch) throws Exception {
        var type = transform(0, patch).getClass();
        List<String> events = new ArrayList<>();
        Thread worker = new Thread() {
            public void start() {
                events.add("start");
            }
        };
        if (method.equals("twice")) type.getMethod(method, Thread.class).invoke(null, worker);
        else type.getMethod(method, Thread.class, List.class).invoke(null, worker, events);
        return events;
    }

    @Test
    void descriptorAndExactCallsSelectOnlyOneVariant() throws Exception {
        var rule = variants("worker", """
                {
                  "match": {
                    "method": "init",
                    "desc": "(Ljava/lang/Thread;)V"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "init",
                    "contains": [
                      %2$s
                    ]
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "init",
                    "absent": [
                      %1$s
                    ]
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "init"
                  },
                  "at": %2$s,
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "init",
                    "desc": "(Ljava/lang/Thread;Ljava/util/List;)V",
                    "contains": [
                      %1$s
                    ],
                    "absent": [
                      %2$s
                    ]
                  },
                  "at": %1$s,
                  "action": "RETURN_VOID"
                }
                """.formatted(START, INTERRUPT));
        assertEquals(List.of("setup"), runWorker("init", rule));
    }

    @Test
    void optionalPatchSelectsTheImplementationWithEveryDeclaredMember() throws Exception {
        var rule = variants("worker", """
                {
                  "classMatch": {
                    "fields": [
                      {
                        "name": "cached"
                      },
                      {
                        "name": "inherited"
                      }
                    ]
                  },
                  "match": {
                    "method": "init"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "classMatch": {
                    "fields": [
                      {
                        "name": "shared",
                        "static": false
                      }
                    ]
                  },
                  "match": {
                    "method": "init"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "classMatch": {
                    "fields": [
                      {
                        "name": "cached",
                        "desc": "Ljava/util/Map;"
                      }
                    ]
                  },
                  "match": {
                    "method": "init"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "classMatch": {
                    "methods": [
                      {
                        "name": "run"
                      },
                      {
                        "name": "number",
                        "desc": "(J)I"
                      }
                    ]
                  },
                  "match": {
                    "method": "init"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "classMatch": {
                    "methods": [
                      {
                        "name": "run",
                        "static": false
                      }
                    ]
                  },
                  "match": {
                    "method": "init"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "classMatch": {
                    "fields": [
                      {
                        "name": "shared",
                        "static": true
                      },
                      {
                        "name": "cached",
                        "desc": "Ljava/util/List;"
                      }
                    ],
                    "methods": [
                      {
                        "name": "run"
                      },
                      {
                        "name": "number",
                        "desc": "(I)I",
                        "static": false
                      }
                    ]
                  },
                  "match": {
                    "method": "init"
                  },
                  "at": %s,
                  "action": "RETURN_VOID"
                }
                """.formatted(START));
        assertEquals(List.of("setup"), runWorker("init", new Patch(rule.id(), rule.variants(), true)));
    }

    @Test
    void onlyAnAbsentOptionalMethodIsSilentlySkipped() throws IOException {
        var missing = patch("missing", "()V", null);
        var incompatible = variants("incompatible", """
                {
                  "match": {
                    "method": "missing"
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "run",
                    "desc": "(I)V"
                  },
                  "action": "RETURN_VOID"
                }
                """);
        var wrongClass = variants("wrong_class", """
                {
                  "classMatch": {
                    "fields": [
                      {
                        "name": "missing"
                      }
                    ]
                  },
                  "match": {
                    "method": "run"
                  },
                  "action": "RETURN_VOID"
                }
                """);
        List<String> mismatches = new ArrayList<>();
        PatchEngine.applyChecked(readTarget(0), List.of(missing,
                new Patch("absent", missing.variants(), true),
                new Patch("signature", incompatible.variants(), true),
                new Patch("class", wrongClass.variants(), true)), (patch, match) -> {
            if (match == null) mismatches.add(patch.id());
        });
        assertEquals(List.of("missing", "signature", "class"), mismatches);
    }

    @Test
    void optionalDoesNotPermitAmbiguousOverloads() throws IOException {
        var optional = new Patch("ambiguous", patch("number", null, "0").variants(), true);
        var target = readTarget(0);
        var failure = assertThrows(IllegalArgumentException.class,
                () -> PatchEngine.applyChecked(target, List.of(optional),
                        (patch, match) -> fail("Ambiguous selection")));
        assertTrue(failure.getMessage().contains("Ambiguous"));
    }

    @Test
    void unknownStructureLeavesOriginalBodyIntact() throws Exception {
        var rule = variants("worker", """
                {
                  "match": {
                    "method": "init",
                    "contains": [
                      %1$s,
                      %2$s
                    ]
                  },
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "init",
                    "absent": [
                      %2$s,
                      %1$s
                    ]
                  },
                  "action": "RETURN_VOID"
                }
                """.formatted(START, INTERRUPT));
        assertEquals(List.of("setup", "start", "after"), runWorker("init", rule));
    }

    @Test
    void matchesAcrossMethodsAreAmbiguousForOneLogicalPatch() throws Exception {
        var rule = variants("worker", """
                {
                  "match": {
                    "method": "init"
                  },
                  "at": %s,
                  "action": "RETURN_VOID"
                },
                {
                  "match": {
                    "method": "guarded"
                  },
                  "action": "RETURN_VOID"
                }
                """.formatted(START));
        assertEquals(List.of("setup", "start", "after"), runWorker("init", rule));
        assertEquals(List.of("start", "cleanup"), runWorker("guarded", rule));
    }

    @Test
    void ambiguousOrProtectedInvokeDoesNotFallBackToHead() throws Exception {
        for (String method : List.of("init", "twice", "guarded")) {
            var rule = variants("worker", """
                    {
                      "match": {
                        "method": "%1$s"
                      },
                      "at": %2$s,
                      "action": "RETURN_VOID"
                    },
                    {
                      "match": {
                        "method": "%1$s"
                      },
                      "action": "RETURN_VOID"
                    }
                    """.formatted(method, START));
            var original = switch (method) {
                case "init" -> List.of("setup", "start", "after");
                case "twice" -> List.of("start", "start");
                default -> List.of("start", "cleanup");
            };
            assertEquals(original, runWorker(method, rule), method);
        }
    }

    private static List<String> invokeProtected(int flags, String method, String catchType) throws Exception {
        var rule = JsonParser.parseString("""
                {
                  "match": {
                    "method": "%s"
                  },
                  "action": "RETURN_VOID",
                  "at": {
                    "type": "INVOKE",
                    "owner": "java/util/function/Consumer",
                    "name": "accept",
                    "desc": "(Ljava/lang/Object;)V"
                  }
                }
                """.formatted(method)).getAsJsonObject();
        if (catchType != null) rule.getAsJsonObject("at").addProperty("catch", catchType);
        var type = transform(flags, new Patch(method, List.of(Variant.parse(rule)))).getClass();
        List<String> events = new ArrayList<>(List.of("argument", "setup"));
        java.util.function.Consumer<String> log = events::add;
        type.getMethod(method, java.util.function.Consumer.class, List.class).invoke(null, log, events);
        return events;
    }

    @Test
    void onlyExactTypedCatchAllowsReturnAfterArgumentEvaluation() throws Exception {
        for (int flags : new int[]{0, ClassReader.EXPAND_FRAMES}) {
            assertEquals(List.of("setup"), invokeProtected(flags, "caught", "java/lang/IllegalArgumentException"));
        }
        var original = List.of("setup", "argument", "after");
        assertEquals(original, invokeProtected(0, "caught", null));
        assertEquals(original, invokeProtected(0, "caught", "java/lang/RuntimeException"));
    }

    @Test
    void catchPermissionCannotBypassCleanup() throws Exception {
        assertEquals(List.of("setup", "argument", "cleanup"),
                invokeProtected(0, "nested", "java/lang/IllegalArgumentException"));
        assertEquals(List.of("setup", "argument", "closed"), invokeProtected(0, "resource", "java/lang/Throwable"));
    }

    @Test
    void skipInvokeEvaluatesArgumentsAndContinuesLoop() throws Exception {
        var skip = variants("example:log", """
                {
                  "match": {
                    "method": "register"
                  },
                  "action": "SKIP_INVOKE",
                  "at": {
                    "type": "INVOKE",
                    "owner": "java/util/function/Consumer",
                    "name": "accept",
                    "desc": "(Ljava/lang/Object;)V"
                  }
                }
                """);
        for (int flags : new int[]{0, ClassReader.EXPAND_FRAMES}) {
            Object instance = transform(flags, skip);
            List<String> events = new ArrayList<>(List.of("first", "second"));
            List<String> logged = new ArrayList<>();
            java.util.function.Consumer<String> log = logged::add;
            var register = instance.getClass().getMethod("register", java.util.function.Consumer.class, List.class);
            assertEquals(2, register.invoke(instance, log, events));
            assertEquals(List.of("registered", "registered"), events);
            assertTrue(logged.isEmpty());
        }
    }

    @Test
    void skipInvokeRejectsCallsWithReturnValues() {
        var json = JsonParser.parseString("""
                {
                  "match": {
                    "method": "wideCall"
                  },
                  "action": "SKIP_INVOKE",
                  "at": {
                    "type": "INVOKE",
                    "owner": "java/lang/Math",
                    "name": "abs",
                    "desc": "(J)J"
                  }
                }
                """).getAsJsonObject();
        assertThrows(IllegalArgumentException.class, () -> Variant.parse(json));
    }

    @Test
    void nonStringPredicateArgumentLeavesOriginalBodyIntact() throws Exception {
        var condition = new PatchCondition("quarkCelebration",
                "Ldev/aika/smsn/config/SMSNConfig$QuarkCelebration;", true, 0);
        var invalid = new Patch("wrong_arg", List.of(new Variant("number", "(I)I", null, false, List.of(), List.of(),
                null, condition, Variant.Action.RETURN_VALUE, JsonParser.parseString("0"), null, null)));
        Object target = transform(0, invalid);
        assertEquals(9, target.getClass().getMethod("number", int.class).invoke(target, 9));
    }

    @Test
    void earlyReturnsVerifyWithCompressedAndExpandedFrames() throws Exception {
        for (int flags : new int[]{0, ClassReader.EXPAND_FRAMES}) {
            Object target = transform(flags, patch("run", "()V", null), patch("flag", null, "true"),
                    patch("number", "()I", "0"), patch("wide", null, "9223372036854775807"),
                    patch("text", null, "null"), patch("array", null, "{\"preset\":\"EMPTY_ARRAY\"}"),
                    patch("items", null, "{\"preset\":\"EMPTY_LIST\",\"mutable\":true}"),
                    patch("names", null, "{\"preset\":\"EMPTY_SET\"}"),
                    patch("future", null, "{\"preset\":\"COMPLETED_FUTURE\",\"value\":{\"preset\":\"EMPTY_MAP\"}}"),
                    patch("pending", null, "{\"preset\":\"PENDING_FUTURE\"}"));
            var type = target.getClass();
            type.getMethod("run").invoke(null);
            assertEquals(true,
                    type.getMethod("flag", long.class, double.class, String[].class).invoke(target, 0L, 1d, null));
            assertEquals(0, type.getMethod("number").invoke(target));
            assertEquals(8, type.getMethod("number", int.class).invoke(target, 8));
            assertEquals(Long.MAX_VALUE, type.getMethod("wide").invoke(target));
            assertNull(type.getMethod("text").invoke(target));
            assertEquals(0, ((int[][]) type.getMethod("array").invoke(target)).length);
            List<?> items = (List<?>) type.getMethod("items").invoke(target);
            items.add(null);
            assertEquals(List.of(), type.getMethod("items").invoke(target));
            assertEquals(Set.of(), type.getMethod("names").invoke(target));
            assertEquals(Map.of(), ((CompletableFuture<?>) type.getMethod("future").invoke(target)).getNow(null));
            assertFalse(((CompletableFuture<?>) type.getMethod("pending").invoke(target)).isDone());
        }
    }

    private static Patch store(String method, String field, String value) {
        return variants(method, """
                {
                  "match": {
                    "method": "%s"
                  },
                  "action": {
                    "type": "RETURN_VALUE",
                    "storeField": "%s",
                    "value": %s
                  }
                }
                """.formatted(method, field, value));
    }

    @Test
    void storeFieldReplacesInitializedCacheWithEachFreshReturnValue() throws Exception {
        for (int flags : new int[]{0, ClassReader.EXPAND_FRAMES}) {
            Object target = transform(flags, store("load", "cached", "{\"preset\":\"EMPTY_LIST\",\"mutable\":true}"));
            var type = target.getClass();
            var cache = type.getDeclaredField("cached");
            cache.setAccessible(true);
            assertEquals(List.of("initial"), cache.get(target));
            var load = type.getMethod("load");
            var first = (List<?>) load.invoke(target);
            assertSame(first, cache.get(target));
            assertTrue(first.isEmpty());
            first.add(null);
            var second = (List<?>) load.invoke(target);
            assertNotSame(first, second);
            assertTrue(second.isEmpty());
            assertSame(second, cache.get(target));
        }
    }

    @Test
    void storeFieldPreservesImmutableMapAndArrayReturnValues() throws Exception {
        Object target = transform(0, store("lookup", "index", "{\"preset\":\"EMPTY_MAP\"}"),
                store("array", "matrix", "{\"preset\":\"EMPTY_ARRAY\"}"));
        var type = target.getClass();
        var index = type.getDeclaredField("index");
        index.setAccessible(true);
        var map = (Map<?, ?>) type.getMethod("lookup").invoke(target);
        assertSame(map, index.get(target));
        assertEquals(Map.of(), map);
        assertThrows(UnsupportedOperationException.class, () -> map.put(null, null));
        var matrix = type.getDeclaredField("matrix");
        matrix.setAccessible(true);
        var array = (int[][]) type.getMethod("array").invoke(target);
        assertSame(array, matrix.get(target));
        assertEquals(0, array.length);
    }

    @Test
    void invalidStoreFieldAbortsTheEntirePlan() throws Exception {
        for (String field : List.of("missing", "shared", "fixed", "broader", "inherited")) {
            Object target = transform(0, patch("text", null, "\"changed\""),
                    store("items", field, "{\"preset\":\"EMPTY_LIST\"}"));
            assertEquals("original", target.getClass().getMethod("text").invoke(target), field);
            assertEquals(List.of("old"), target.getClass().getMethod("items").invoke(target), field);
        }
    }

    @Test
    void storeFieldRejectsIncompatibleRulesBeforeMatching() {
        for (String match : List.of("\"static\":true", "\"returns\":\"I\"", "\"desc\":\"()I\"")) {
            assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                    {
                      "match": {
                        "method": "read",
                        %s
                      },
                      "action": {
                        "type": "RETURN_VALUE",
                        "storeField": "cached",
                        "value": null
                      }
                    }
                    """.formatted(match)), match);
        }
        assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                {
                  "match": {
                    "method": "read"
                  },
                  "at": %s,
                  "action": {
                    "type": "RETURN_VALUE",
                    "storeField": "cached",
                    "value": null
                  }
                }
                """.formatted(START)));
        assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                {
                  "match": {
                    "method": "read"
                  },
                  "action": {
                    "type": "RETURN_VOID",
                    "storeField": "cached"
                  }
                }
                """));
    }

    @Test
    void storeFieldRejectsStaticAndPrimitiveMethodsMatchedByName() throws Exception {
        Object staticTarget = transform(0, store("staticItems", "cached", "{\"preset\":\"EMPTY_LIST\"}"));
        assertEquals(List.of("old"), staticTarget.getClass().getMethod("staticItems").invoke(null));
        Object primitiveTarget = transform(0, store("wide", "count", "0"));
        assertEquals(-1L, primitiveTarget.getClass().getMethod("wide").invoke(primitiveTarget));
    }

    @Test
    void completedNullIsNotPendingAndUnmatchedMethodsStayIntact() throws Exception {
        Object target = transform(0,
                patch("future", null, "{\"preset\":\"COMPLETED_FUTURE\",\"value\":null}"),
                patch("text", "(I)Ljava/lang/String;", "null"),
                new Patch("wrong_static", List.of(new Variant("number", "()I", null, true, List.of(), List.of(),
                        null, PatchCondition.ALWAYS, Variant.Action.RETURN_VALUE, JsonParser.parseString("0"),
                        null, null))));
        var type = target.getClass();
        CompletableFuture<?> future = (CompletableFuture<?>) type.getMethod("future").invoke(target);
        assertTrue(future.isDone());
        assertNull(future.join());
        assertEquals("original", type.getMethod("text").invoke(target));
        assertEquals(42, type.getMethod("number").invoke(target));
    }

    @Test
    void invalidOrConflictingPlanLeavesOriginalBodyIntact() throws Exception {
        for (Patch invalid : List.of(patch("number", null, "0"), patch("number", "()I", "null"),
                patch("number", "()I", "2147483648"), patch("number", "()I", "false"),
                patch("text", null, "null"), patch("wide", null, null))) {
            Object target = transform(0, patch("text", null, "\"changed\""), invalid);
            assertEquals("original", target.getClass().getMethod("text").invoke(target));
            assertEquals(42, target.getClass().getMethod("number").invoke(target));
        }
    }

    @Test
    void generatedRulesResolveConfigFieldsAndReturnTypes() throws IOException {
        JsonArray index;
        try (var input = new InputStreamReader(getClass().getResourceAsStream("/smsn/patches.json"),
                StandardCharsets.UTF_8)) {
            index = JsonParser.parseReader(input).getAsJsonArray();
        }
        for (JsonElement entry : index) {
            var json = entry.getAsJsonObject();
            for (JsonElement element : json.getAsJsonArray("variants")) {
                Variant variant = Variant.parse(element.getAsJsonObject());
                if (variant.value() == null || (variant.desc() == null && variant.returns() == null)) continue;
                var type = variant.desc() == null
                        ? Type.getType(variant.returns())
                        : Type.getReturnType(variant.desc());
                var instructions = new InsnList();
                ReturnValue.emit(instructions, type, variant.value());
                assertEquals(type.getOpcode(Opcodes.IRETURN), instructions.getLast().getOpcode(),
                        json.get("id").getAsString());
            }
        }
    }
}
