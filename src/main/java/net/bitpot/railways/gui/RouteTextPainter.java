package net.bitpot.railways.gui;

import com.intellij.ui.SimpleColoredComponent;
import com.intellij.ui.SimpleTextAttributes;
import net.bitpot.railways.models.RailsActionInfo;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.parser.route.RouteActionChunk;
import net.bitpot.railways.parser.route.RouteActionParser;
import net.bitpot.railways.parser.route.RoutePathParser;
import net.bitpot.railways.parser.route.TextChunk;
import org.jetbrains.annotations.NotNull;

/**
 * Adds colored text of routes to cells of the list. Text that matches the filter is
 * highlighted.
 */
final class RouteTextPainter {

    private RouteTextPainter() {
    }


    /**
     * Appends path of the route.
     *
     * @param actionVisible False if actions are not shown in the view, see appendHiddenMatch.
     * @param nameVisible False if route names are not shown in the view.
     */
    static void appendPath(@NotNull SimpleColoredComponent cell, @NotNull Route route,
                           @NotNull RoutesFilter filter, boolean actionVisible, boolean nameVisible) {
        for (TextChunk chunk : RoutePathParser.getInstance().highlight(route.getPathChunks(),
                filter.findMatchedString(route.getShortPath())))
            cell.append(chunk.getText(), chunk.getTextAttrs());

        appendHiddenMatch(cell, route, filter, actionVisible, nameVisible);
    }


    /**
     * Appends the action or the name if it's not visible, but it's the only thing that matches the
     * filter. Otherwise it's not clear why the route is found.
     */
    static void appendHiddenMatch(@NotNull SimpleColoredComponent cell, @NotNull Route route,
                                  @NotNull RoutesFilter filter, boolean actionVisible, boolean nameVisible) {
        if (filter.getSearchText().isEmpty())
            return;

        String action = route.getActionTitle();
        String name = route.getRouteName();
        boolean isActionFound = !filter.findMatchedString(action).isEmpty();
        boolean isNameFound = !filter.findMatchedString(name).isEmpty();

        if (!filter.findMatchedString(route.getShortPath()).isEmpty() ||
                (actionVisible && isActionFound) || (nameVisible && isNameFound))
            return;

        if (isActionFound)
            appendGrayed(cell, action, filter);
        else if (isNameFound)
            appendGrayed(cell, name, filter);
    }


    private static void appendGrayed(SimpleColoredComponent cell, String text, RoutesFilter filter) {
        String match = filter.findMatchedString(text);
        int start = text.indexOf(match);

        cell.append("  " + text.substring(0, start), SimpleTextAttributes.GRAYED_ATTRIBUTES);
        cell.append(match, RailwaysColors.getRegularAttributes(true));
        cell.append(text.substring(start + match.length()), SimpleTextAttributes.GRAYED_ATTRIBUTES);
    }


    /**
     * Appends action of the route. A controller or a method is gray if it's not found.
     */
    static void appendAction(@NotNull SimpleColoredComponent cell, @NotNull Route route,
                             @NotNull RoutesFilter filter) {
        RailsActionInfo action = route instanceof SimpleRoute simpleRoute ? simpleRoute.getActionInfo() : null;

        for (TextChunk chunk : RouteActionParser.getInstance().highlight(route.getActionChunks(),
                filter.findMatchedString(route.getActionTitle()))) {
            boolean isMissing = action != null &&
                    ((chunk.getType() == RouteActionChunk.CONTAINER && action.getPsiClass() == null) ||
                            (chunk.getType() == RouteActionChunk.ACTION && action.getPsiMethod() == null));

            if (isMissing)
                cell.append(chunk.getText(), RailwaysColors.getMissingItemAttributes(chunk.isHighlighted()));
            else
                cell.append(chunk.getText(), chunk.getTextAttrs());
        }
    }


    /**
     * Returns a tooltip of the action or null if there is nothing to explain.
     */
    static String getActionTooltip(@NotNull Route route) {
        if (!(route instanceof SimpleRoute simpleRoute) || simpleRoute.getActionInfo().getPsiMethod() != null)
            return null;

        return simpleRoute.getActionInfo().getPsiClass() != null ?
                "Cannot find action declaration" : "Cannot find controller declaration";
    }
}
