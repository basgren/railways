package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareToggleAction;
import com.intellij.openapi.project.Project;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.routesView.RoutesView.ViewMode;
import org.jetbrains.annotations.NotNull;

/**
 * Shows routes as a list or as a tree. Exactly one of these actions is always selected.
 */
public abstract class ViewModeAction extends DumbAwareToggleAction {

    private final ViewMode mode;


    private ViewModeAction(@NotNull ViewMode mode) {
        this.mode = mode;
    }


    @Override
    public boolean isSelected(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        return project != null && RoutesView.getInstance(project).getViewMode() == mode;
    }


    @Override
    public void setSelected(@NotNull AnActionEvent e, boolean state) {
        // The current mode cannot be switched off, only another one can be selected.
        Project project = e.getProject();
        if (project != null && state)
            RoutesView.getInstance(project).setViewMode(mode);
    }


    @Override
    public void update(@NotNull AnActionEvent e) {
        super.update(e);
        e.getPresentation().setEnabled(e.getProject() != null);
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }


    public static class ShowList extends ViewModeAction {
        public ShowList() {
            super(ViewMode.LIST);
        }
    }


    public static class ShowTree extends ViewModeAction {
        public ShowTree() {
            super(ViewMode.TREE);
        }
    }
}
