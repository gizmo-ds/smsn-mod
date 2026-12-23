package dev.aika.smsn.patch;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

final class PatchTestSupport {
    static final int[] FRAME_FLAGS = {0, ClassReader.EXPAND_FRAMES};
    static final String START = "{\"type\":\"INVOKE\",\"owner\":\"java/lang/Thread\",\"name\":\"start\",\"desc\":\"()V\"}";
    static final String INTERRUPT = "{\"type\":\"INVOKE\",\"owner\":\"java/lang/Thread\",\"name\":\"interrupt\",\"desc\":\"()V\"}";

    private PatchTestSupport() {
    }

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
        public boolean initialized;
        public static String current = "local";
        public static String newest;
        public static boolean reading = true;
        public static Map<String, String> players;

        public void refresh() {
            throw new AssertionError();
        }

        public static BufferedReader bundled(long marker, String path) {
            try {
                String local = Long.toString(marker);
                local.trim();
                throw new AssertionError();
            } catch (Exception missing) {
                return null;
            }
        }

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

        public static void caught(Consumer<String> log, List<String> events) {
            try {
                log.accept(events.remove(0));
            } catch (IllegalArgumentException e) {
                events.add("caught");
            }
            events.add("after");
        }

        public static void nested(Consumer<String> log, List<String> events) {
            try {
                log.accept(events.remove(0));
            } catch (IllegalArgumentException e) {
                events.add("caught");
            } finally {
                events.add("cleanup");
            }
        }

        public static void resource(Consumer<String> log, List<String> events) throws Exception {
            try (AutoCloseable resource = resourceFor(events)) {
                log.accept(events.remove(0));
            }
        }

        public int register(Consumer<String> log, List<String> events) {
            for (int i = 0; i < 2; i++) {
                log.accept(events.remove(0));
                events.add("registered");
            }
            return events.size();
        }

        public static long wideCall(long n) {
            return Math.abs(n);
        }

        public static void locked(Thread worker, List<String> events) {
            synchronized (events) {
                worker.start();
            }
            events.add("after");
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

        public BufferedReader reader() {
            return null;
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

    static Patch patch(String name, String desc, String value) {
        return new Patch(name, List.of(new Variant(name, desc, null, null, List.of(), List.of(), null,
                PatchCondition.ALWAYS, value == null ? Variant.Action.RETURN_VOID : Variant.Action.RETURN_VALUE,
                value == null ? null : JsonParser.parseString(value), null, null, null)));
    }

    static Patch variants(String id, String json) {
        List<Variant> variants = new ArrayList<>();
        for (JsonElement element : JsonParser.parseString("[" + json + "]").getAsJsonArray()) {
            variants.add(Variant.parse(element.getAsJsonObject()));
        }
        return new Patch(id, variants);
    }

    static Patch atStart(String method) {
        return variants(method, """
                {"match":{"method":"%s","static":true,"returns":"V"},"at":%s,"action":"RETURN_VOID"}
                """.formatted(method, START));
    }

    static ClassNode readClass(Class<?> type, int flags) throws IOException {
        String resource = type.getName().substring(type.getPackageName().length() + 1) + ".class";
        ClassNode node = new ClassNode();
        try (var input = type.getResourceAsStream(resource)) {
            new ClassReader(input).accept(node, flags);
        }
        return node;
    }

    static ClassNode readTarget(int flags) throws IOException {
        return readClass(Target.class, flags);
    }

    static Object transform(int flags, Patch... patches) throws ReflectiveOperationException, IOException {
        ClassNode target = readTarget(flags);
        PatchEngine.apply(target, List.of(patches));
        return instantiate(target);
    }

    static Object instantiate(ClassNode target) throws ReflectiveOperationException {
        // Don't let ASM recompute frames or stack sizes: the JVM must accept the emitted code as-is.
        ClassWriter writer = new ClassWriter(0);
        target.accept(writer);
        Class<?> result = MethodHandles.lookup().defineHiddenClass(writer.toByteArray(), true).lookupClass();
        return result.getConstructor().newInstance();
    }

    static List<String> runWorker(String method, Patch patch) throws Exception {
        return runWorker(method, transform(0, patch).getClass());
    }

    static List<String> runWorker(String method, Class<?> type) throws Exception {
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
}
