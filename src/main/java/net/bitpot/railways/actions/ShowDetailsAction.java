package net.bitpot.railways.actions;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareToggleAction;
import com.intellij.openapi.project.Project;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;

/**
 * Shows or hides details of the selected route.
 */
public class ShowDetailsAction extends DumbAwareToggleAction {

    @Override
    public boolean isSelected(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        return project != null && RoutesView.getInstance(project).isDetailsVisible();
    }


    @Override
    public void setSelected(@NotNull AnActionEvent e, boolean state) {
        Project project = e.getProject();
        if (project != null)
            RoutesView.getInstance(project).setDetailsVisible(state);
    }


    @Override
    public void update(@NotNull AnActionEvent e) {
        super.update(e);

        Project project = e.getProject();
        e.getPresentation().setEnabled(project != null);

        // The icon shows where the details are.
        boolean isVertical = project == null || RoutesView.getInstance(project).isVertical();
        e.getPresentation().setIcon(isVertical ?
                AllIcons.Actions.PreviewDetailsVertically : AllIcons.Actions.PreviewDetails);
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }
}
