package net.bitpot.railways.routesView;

import net.bitpot.railways.parser.RailsRoutesParser;
import org.jetbrains.annotations.NotNull;

/**
 * State of the Routes panel. Unlike the state of RoutesManager, it depends on whether there are
 * routes to show while the list is being refreshed.
 */
public enum PanelState {
    /** Routes are being loaded, there is nothing to show yet. */
    LOADING,
    /** Routes are being loaded, the previous ones are still shown. */
    REFRESHING,
    LOADED,
    /** Routes are successfully loaded, but the application doesn't have any. */
    NO_ROUTES,
    /** Loading was cancelled, there is nothing to show. */
    NOT_LOADED,
    /** Routes cannot be loaded, there is nothing to show. */
    LOAD_ERROR,
    /** The same as LOAD_ERROR, but the reason is a wrong name of the task in the settings. */
    TASK_NOT_FOUND,
    /** Routes cannot be loaded, the previous ones are still shown. */
    REFRESH_ERROR,
    /** The same as REFRESH_ERROR, but the reason is a wrong name of the task in the settings. */
    REFRESH_TASK_NOT_FOUND;


    @NotNull
    public static PanelState of(@NotNull RoutesManager manager) {
        return of(manager.getRoutesState(), manager.hasLoadedRoutes(),
                !manager.getRouteList().isEmpty(), manager.getParserErrorCode());
    }


    @NotNull
    static PanelState of(int managerState, boolean loaded, boolean hasRoutes, int errorCode) {
        return switch (managerState) {
            case RoutesManager.UPDATING -> hasRoutes ? REFRESHING : LOADING;

            case RoutesManager.ERROR -> {
                if (errorCode == RailsRoutesParser.ERROR_RAKE_TASK_NOT_FOUND)
                    yield hasRoutes ? REFRESH_TASK_NOT_FOUND : TASK_NOT_FOUND;

                yield hasRoutes ? REFRESH_ERROR : LOAD_ERROR;
            }

            case RoutesManager.UPDATED -> hasRoutes ? LOADED : loaded ? NO_ROUTES : NOT_LOADED;

            default -> NOT_LOADED;
        };
    }


    public boolean isUpdating() {
        return this == LOADING || this == REFRESHING;
    }


    /**
     * Returns true if there are routes to show.
     */
    public boolean hasRoutes() {
        return this == LOADED || this == REFRESHING || isRefreshError();
    }


    /**
     * Returns true if routes cannot be refreshed, but the previous ones are still shown.
     */
    public boolean isRefreshError() {
        return this == REFRESH_ERROR || this == REFRESH_TASK_NOT_FOUND;
    }
}
