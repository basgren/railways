package net.bitpot.railways.actions;

import org.jetbrains.annotations.NotNull;
import com.intellij.ide.CopyProvider;
import com.intellij.openapi.actionSystem.*;
import net.bitpot.railways.gui.RoutesCopyProvider;
import net.bitpot.railways.models.Route;

import java.util.Arrays;

/**
 * Provides functionality to copy route data from selected items. Requires
 * data context to implement DataProvider interface and provide data for
 * SELECTED_ITEMS and SELECTED_ITEM keys.
 */
public abstract class CopyRouteActionBase extends AnAction {

    /**
     * Should return from route a string to be copied.
     * @param route Route which data will be copied.
     * @return A string to be copied.
     */
    abstract public String getRouteValue(Route route);

    @Override
    public void actionPerformed(AnActionEvent anActionEvent) {
        DataContext ctx = anActionEvent.getDataContext();

        // Other components of the IDE provide items of other types.
        Object[] items = PlatformDataKeys.SELECTED_ITEMS.getData(ctx);
        if (items == null)
            return;

        Route[] routes = Arrays.stream(items)
                .filter(Route.class::isInstance)
                .toArray(Route[]::new);
        if (routes.length == 0)
            return;

        CopyProvider provider = new RoutesCopyProvider(routes) {
            @Override
            public String getCopyValue(Route route) {
                return getRouteValue(route);
            }
        };

        provider.performCopy(ctx);
    }

    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }


    @Override
    public void update(AnActionEvent event) {
        Presentation presentation = event.getPresentation();
        DataContext dataContext = event.getDataContext();

        // Selected item is faster than building selected route list every time,
        // so we'll use it to check whether anything is selected.
        Object selectedItem = PlatformDataKeys.SELECTED_ITEM.getData(dataContext);

        presentation.setEnabled(selectedItem instanceof Route);
        presentation.setVisible(true);
    }
}
