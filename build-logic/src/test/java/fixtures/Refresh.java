package fixtures;

import java.util.EnumSet;
import java.util.List;

class HttpRequest {
    static HttpRequest get(CharSequence url) { throw new AssertionError(); }
    static HttpRequest head(CharSequence url) { throw new AssertionError(); }
    List<String> body() { throw new AssertionError(); }
}

class Refresh {
    static final List<String> SITES;
    static {
        List<String> sites = List.of();
        try {
            sites = HttpRequest.get("sites").body();
        } catch (Exception e) {
            e.printStackTrace();
        }
        SITES = sites;
    }

    Object profile(long id, Object input) {
        HttpRequest.head("profile");
        return input;
    }

    static EnumSet<Thread.State> types() {
        HttpRequest.get("types");
        return EnumSet.noneOf(Thread.State.class);
    }
}

class Changed {
    static final List<String> SITES;
    static int cached;
    static {
        List<String> sites = List.of();
        try {
            sites = HttpRequest.get("sites").body();
            cached = 1;
        } catch (Exception e) {
            e.printStackTrace();
        }
        SITES = sites;
    }

    Object ambiguous(Object a, Object b) { HttpRequest.head("profile"); return a; }
    Object replaced(Object a) { a = HttpRequest.head("profile"); return a; }
    Object writes(Object a) { cached++; HttpRequest.head("profile"); return a; }
    <E extends Enum<E>> EnumSet<E> unknown(Class<E> type) { HttpRequest.get("types"); return EnumSet.noneOf(type); }
    EnumSet<?> ambiguousTypes() {
        return HttpRequest.get("types") == null ? EnumSet.noneOf(Thread.State.class) : EnumSet.noneOf(System.Logger.Level.class);
    }
}
