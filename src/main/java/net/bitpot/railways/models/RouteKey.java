package net.bitpot.railways.models;

import org.jetbrains.annotations.NotNull;

/**
 * Identifies a route. All routes are created again when the list is refreshed, so a route should be
 * found by its key after that.
 */
public record RouteKey(@NotNull String method, @NotNull String path, @NotNull String action) {

    @NotNull
    public static RouteKey of(@NotNull Route route) {
        return new RouteKey(route.getRequestMethod().getName(), route.getPath(), route.getActionTitle());
    }
}
