package net.bitpot.railways.models.tree;

import net.bitpot.railways.models.Route;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Node of the route tree. It's either a route without nested nodes or a group: a part of a path with
 * other nodes. If the path of a group has its own routes, they are nested nodes with request methods.
 */
public final class RouteTreeNode {

    @NotNull private final String label;
    @NotNull private final String path;
    @Nullable private final Route route;
    private final int order;
    private final boolean methodNode;

    @Nullable private RouteTreeNode parent;
    private final List<RouteTreeNode> children = new ArrayList<>();
    private int routeCount;


    RouteTreeNode(@NotNull String label, @NotNull String path, @Nullable Route route, int order,
                  boolean methodNode) {
        this.label = label;
        this.path = path;
        this.route = route;
        this.order = order;
        this.methodNode = methodNode;

        routeCount = route == null ? 0 : 1;
    }


    /**
     * Adds a child. All children of the child should be already added.
     */
    void add(@NotNull RouteTreeNode child) {
        child.parent = this;
        children.add(child);
        routeCount += child.routeCount;
    }


    /**
     * Returns a part of the path, ex. "/api/books", or a request method if it's a route of a group.
     */
    @NotNull
    public String getLabel() {
        return label;
    }


    /**
     * Returns full path without a format.
     */
    @NotNull
    public String getPath() {
        return path;
    }


    /**
     * Returns the route or null if the node is a group.
     */
    @Nullable
    public Route getRoute() {
        return route;
    }


    /**
     * Returns position of the route in the list of all routes starting from 1, or 0 for a group.
     */
    public int getOrder() {
        return order;
    }


    /**
     * Returns true if the node is a route with the same path as its group has, and its label is a
     * request method.
     */
    public boolean isMethodNode() {
        return methodNode;
    }


    /**
     * Returns number of routes in the whole branch, or 1 if the node is a route.
     */
    public int getRouteCount() {
        return routeCount;
    }


    @NotNull
    public List<RouteTreeNode> getChildren() {
        return Collections.unmodifiableList(children);
    }


    @Nullable
    public RouteTreeNode getParent() {
        return parent;
    }


    @Override
    public String toString() {
        return label;
    }
}
