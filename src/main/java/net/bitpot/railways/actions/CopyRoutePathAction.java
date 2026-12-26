package net.bitpot.railways.actions;

import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.tree.RouteTreeNode;
import org.jetbrains.annotations.NotNull;

public class CopyRoutePathAction extends CopyRouteActionBase {

    @Override
    public String getRouteValue(Route route) {
        return route.getShortPath();
    }


    @Override
    protected String getGroupValue(@NotNull RouteTreeNode group) {
        return group.getPath();
    }
}
