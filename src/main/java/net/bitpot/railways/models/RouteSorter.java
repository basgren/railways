package net.bitpot.railways.models;

import net.bitpot.railways.models.requestMethods.RequestMethod;
import net.bitpot.railways.models.routes.EngineRoute;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Alphabetical order of routes. Paths are compared by segments.
 */
public final class RouteSorter {

    // Methods in the order they are shown, all other methods go after them.
    private static final List<RequestMethod> METHOD_ORDER = List.of(RequestMethods.GET,
            RequestMethods.POST, RequestMethods.PATCH, RequestMethods.PUT, RequestMethods.DELETE,
            RequestMethods.ANY);

    /**
     * Compares routes with the same path. An engine goes before its root route. Equal routes should
     * stay in the order of declaration.
     */
    public static final Comparator<Route> SAME_PATH_COMPARATOR = Comparator
            .comparing((Route route) -> !(route instanceof EngineRoute))
            .thenComparingInt(route -> getMethodOrder(route.getRequestMethod()));

    /**
     * Compares segments of paths, see splitPath.
     */
    public static final Comparator<String> SEGMENT_COMPARATOR = Comparator
            .comparingInt(RouteSorter::getSegmentKind)
            .thenComparing(label -> label.toLowerCase(Locale.ROOT))
            .thenComparing(Comparator.naturalOrder());


    private record Item(@NotNull Route route, @NotNull List<String> segments) {}


    private RouteSorter() {
    }


    /**
     * Returns a new list sorted by paths.
     *
     * @param routes Routes in the order of declaration.
     */
    @NotNull
    public static List<Route> sort(@NotNull List<Route> routes) {
        Comparator<Item> comparator = Comparator
                .comparing(Item::segments, RouteSorter::compareSegments)
                .thenComparing(Item::route, SAME_PATH_COMPARATOR);

        return routes.stream()
                .map(route -> new Item(route, splitPath(route.getPath())))
                .sorted(comparator)
                .map(Item::route)
                .toList();
    }


    /**
     * Divides a path into segments. Every segment starts with a slash if it has one in the path.
     * Optional parts in parentheses are not divided. The format is omitted.
     */
    @NotNull
    public static List<String> splitPath(@NotNull String path) {
        path = RailwaysUtils.stripRequestFormat(path);

        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;

        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);

            if (c == '(')
                depth++;
            else if (c == ')')
                depth--;
            else if (c == '/' && depth == 0 && i > start) {
                result.add(path.substring(start, i));
                start = i;
            }
        }

        result.add(path.substring(start));
        return result;
    }


    private static int compareSegments(List<String> first, List<String> second) {
        int commonSize = Math.min(first.size(), second.size());
        for (int i = 0; i < commonSize; i++) {
            int result = SEGMENT_COMPARATOR.compare(first.get(i), second.get(i));
            if (result != 0)
                return result;
        }

        return Integer.compare(first.size(), second.size());
    }


    private static int getMethodOrder(RequestMethod method) {
        int index = METHOD_ORDER.indexOf(method);
        return index < 0 ? METHOD_ORDER.size() : index;
    }


    /**
     * Plain segments go first, then parameters and optional parts, then globs.
     */
    private static int getSegmentKind(String label) {
        if (label.startsWith("/*"))
            return 2;

        return label.startsWith("/:") || label.startsWith("(") ? 1 : 0;
    }
}
