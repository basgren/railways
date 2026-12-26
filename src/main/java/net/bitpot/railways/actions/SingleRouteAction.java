package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.openapi.project.DumbAware;
import net.bitpot.railways.models.Route;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Action which is enabled only if exactly one route is selected in the Routes panel.
 */
abstract class SingleRouteAction extends AnAction implements DumbAware {

    @Nullable
    protected static Route getRoute(@NotNull AnActionEvent e) {
        // Other components of the IDE provide items of other types.
        Object[] items = e.getData(PlatformDataKeys.SELECTED_ITEMS);
        return items != null && items.length == 1 && items[0] instanceof Route route ? route : null;
    }


    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setEnabled(getRoute(e) != null);
    }
}
