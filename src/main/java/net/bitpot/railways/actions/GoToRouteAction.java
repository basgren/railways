package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import net.bitpot.railways.models.Route;
import org.jetbrains.annotations.NotNull;

/**
 * Opens action of the selected route.
 */
public class GoToRouteAction extends SingleRouteAction {

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Route route = getRoute(e);
        if (route != null)
            route.navigate(true);
    }


    @Override
    public void update(@NotNull AnActionEvent e) {
        Route route = getRoute(e);
        e.getPresentation().setEnabled(route != null && route.canNavigate());
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }
}
