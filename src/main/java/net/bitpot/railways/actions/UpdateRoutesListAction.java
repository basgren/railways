package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.routesView.RoutesManager;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;

/**
 * Updates the list of routes.
 */
public class UpdateRoutesListAction extends AnAction implements DumbAware {

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;

        RoutesManager rm = RoutesView.getInstance(project).getCurrentRoutesManager();
        if (rm == null) return;

        if (rm.isUpdating())
            rm.cancelRoutesUpdate();
        else
            rm.updateRouteList();
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }


    private static void updatePresentation(@NotNull Project project,
                                           Presentation presentation) {
        RoutesManager rm = RoutesView.getInstance(project).getCurrentRoutesManager();
        if (rm == null) return;

        if (rm.isUpdating()) {
            presentation.setIcon(RailwaysIcons.SUSPEND);
            presentation.setText("Cancel");
            presentation.setDescription("Stop loading routes");
        } else {
            presentation.setIcon(RailwaysIcons.UPDATE);
            presentation.setText("Refresh Routes");
            presentation.setDescription("Load the list of routes again");
        }
    }


    /**
     * Updates the state of the action. Default implementation does nothing.
     * Override this method to provide the ability to dynamically change action's
     * state and(or) presentation depending on the context (For example
     * when your action state depends on the selection you can check for
     * selection and change the state accordingly).
     * This method can be called frequently, for instance, if an action is added to a toolbar,
     * it will be updated twice a second. This means that this method is supposed to work really fast,
     * no real work should be done at this phase. For example, checking selection in a tree or a list,
     * is considered valid, but working with a file system is not. If you cannot understand the state of
     * the action fast you should do it in the {@link #actionPerformed(AnActionEvent)} method and notify
     * the user that action cannot be executed if it's the case.
     *
     * @param e Carries information on the invocation place and data available
     */
    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        e.getPresentation().setEnabled(project != null);

        if (project != null)
            updatePresentation(project, e.getPresentation());
    }
}