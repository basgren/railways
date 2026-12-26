package net.bitpot.railways.actions;

import com.intellij.ide.TextCopyProvider;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.openapi.actionSystem.Presentation;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.tree.RouteTreeNode;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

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

        List<String> values = getValues(ctx).toList();
        if (values.isEmpty())
            return;

        new TextCopyProvider() {
            @Override
            public Collection<String> getTextLinesToCopy() {
                return values;
            }
        }.performCopy(ctx);
    }


    /**
     * Returns a string to be copied for a group of routes in the tree, or an empty string if there
     * is nothing to copy.
     */
    protected String getGroupValue(@NotNull RouteTreeNode group) {
        return "";
    }


    private Stream<String> getValues(@NotNull DataContext context) {
        Object[] items = PlatformDataKeys.SELECTED_ITEMS.getData(context);
        if (items == null)
            return Stream.empty();

        // Other components of the IDE provide items of other types.
        return Arrays.stream(items)
                .map(item -> item instanceof Route route ? getRouteValue(route) :
                        item instanceof RouteTreeNode group ? getGroupValue(group) : "")
                .filter(value -> !value.isEmpty());
    }

    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }


    @Override
    public void update(AnActionEvent event) {
        Presentation presentation = event.getPresentation();

        // The stream is lazy, so only the first suitable item is processed.
        presentation.setEnabled(getValues(event.getDataContext()).findFirst().isPresent());
        presentation.setVisible(true);
    }
}
