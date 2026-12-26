package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.routesView.RoutesView.ViewMode;
import org.jetbrains.annotations.NotNull;

/**
 * Shows the selected route in the tree or in the list, so its nested routes or neighbours in the
 * order of declaration can be seen.
 */
public class ShowInOtherViewAction extends SingleRouteAction {

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null)
            return;

        RoutesView view = RoutesView.getInstance(project);
        view.setViewMode(view.getViewMode() == ViewMode.TREE ? ViewMode.LIST : ViewMode.TREE);
    }


    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        e.getPresentation().setEnabled(project != null && getRoute(e) != null);

        boolean isTree = project != null && RoutesView.getInstance(project).getViewMode() == ViewMode.TREE;
        e.getPresentation().setText(isTree ? "Show in List" : "Show in Tree");
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }
}
