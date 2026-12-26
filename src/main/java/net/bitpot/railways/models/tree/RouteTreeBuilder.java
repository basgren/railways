package net.bitpot.railways.models.tree;

import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteSorter;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Groups routes by segments of their paths. The order of declaration is lost in the tree, so nodes
 * are sorted alphabetically, and every node keeps the position of its route.
 */
public final class RouteTreeBuilder {

    private static final Comparator<OwnRoute> ROUTE_COMPARATOR = Comparator
            .comparing(OwnRoute::route, RouteSorter.SAME_PATH_COMPARATOR)
            .thenComparingInt(OwnRoute::order);

    private static final Comparator<Segment> SEGMENT_COMPARATOR =
            Comparator.comparing(segment -> segment.label, RouteSorter.SEGMENT_COMPARATOR);

    private static final Comparator<Segment> GROUPS_FIRST_COMPARATOR = Comparator
            .comparing((Segment segment) -> !isGroup(segment))
            .thenComparing(SEGMENT_COMPARATOR);


    private record OwnRoute(@NotNull Route route, int order) {}


    /**
     * Part of a path with the routes that end there.
     */
    private static class Segment {
        String label;
        final String path;
        List<OwnRoute> routes = new ArrayList<>();
        Map<String, Segment> children = new LinkedHashMap<>();

        Segment(String label, String path) {
            this.label = label;
            this.path = path;
        }
    }


    private RouteTreeBuilder() {
    }


    /**
     * Builds the tree.
     *
     * @param routes All routes in the order of declaration.
     * @param included Checks whether a route should be added to the tree. Routes that are not added
     *                 don't change positions of the others.
     * @param groupsFirst True if nodes with nested ones should go before all other nodes. Routes of
     *                    a node itself, which are shown as request methods, are always the first.
     * @return Root node which has neither a label nor a route.
     */
    @NotNull
    public static RouteTreeNode build(@NotNull List<Route> routes, @NotNull Predicate<Route> included,
                                      boolean groupsFirst) {
        Segment root = new Segment("", "");

        int order = 0;
        for (Route route : routes) {
            order++;
            if (included.test(route))
                findSegment(root, route.getPath()).routes.add(new OwnRoute(route, order));
        }

        return createNode(root, groupsFirst ? GROUPS_FIRST_COMPARATOR : SEGMENT_COMPARATOR);
    }


    private static Segment findSegment(Segment root, String path) {
        Segment segment = root;

        for (String label : RouteSorter.splitPath(path)) {
            String segmentPath = segment.path + label;
            segment = segment.children.computeIfAbsent(label, key -> new Segment(key, segmentPath));
        }

        return segment;
    }


    private static RouteTreeNode createNode(Segment segment, Comparator<Segment> comparator) {
        segment.routes.sort(ROUTE_COMPARATOR);

        if (segment.children.isEmpty() && segment.routes.size() == 1) {
            OwnRoute item = segment.routes.getFirst();
            return new RouteTreeNode(segment.label, segment.path, item.route(), item.order(), false);
        }

        // Routes of a group are nested nodes too, so only nodes without children can be opened.
        RouteTreeNode node = new RouteTreeNode(segment.label, segment.path, null, 0, false);
        for (OwnRoute item : segment.routes)
            node.add(new RouteTreeNode(getMethodLabel(item.route().getRequestMethod()),
                    segment.path, item.route(), item.order(), true));

        segment.children.values().stream()
                .sorted(comparator)
                .map(RouteTreeBuilder::mergeChain)
                .forEach(child -> node.add(createNode(child, comparator)));

        return node;
    }


    /**
     * Returns true if the node of the segment will have nested nodes after its chain is merged.
     */
    private static boolean isGroup(Segment segment) {
        while (isChain(segment))
            segment = segment.children.values().iterator().next();

        return !segment.children.isEmpty() || segment.routes.size() > 1;
    }


    private static boolean isChain(Segment segment) {
        return segment.routes.isEmpty() && segment.children.size() == 1;
    }


    /**
     * Joins a segment without routes with its only child.
     */
    private static Segment mergeChain(Segment segment) {
        String label = segment.label;

        while (isChain(segment)) {
            segment = segment.children.values().iterator().next();
            label += segment.label;
        }

        segment.label = label;
        return segment;
    }


    private static String getMethodLabel(RequestMethod method) {
        return method.getName().toUpperCase(Locale.ROOT);
    }
}
