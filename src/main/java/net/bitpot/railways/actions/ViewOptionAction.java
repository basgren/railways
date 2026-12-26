package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.KeepPopupOnPerform;
import com.intellij.openapi.project.DumbAwareToggleAction;
import com.intellij.openapi.project.Project;
import net.bitpot.railways.gui.MainPanel;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.routesView.RoutesView.ViewMode;
import org.jetbrains.annotations.NotNull;

/**
 * Option of the "View Options" menu. Options of columns are also in the menu of their headers.
 */
public abstract class ViewOptionAction extends DumbAwareToggleAction {

    private ViewOptionAction() {
        // Several options can be changed at once.
        getTemplatePresentation().setKeepPopupOnPerform(KeepPopupOnPerform.Always);
    }


    protected abstract boolean getValue(@NotNull RoutesView view);


    protected abstract void setValue(@NotNull RoutesView view, boolean value);


    @Override
    public boolean isSelected(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        return project != null && getValue(RoutesView.getInstance(project));
    }


    @Override
    public void setSelected(@NotNull AnActionEvent e, boolean state) {
        Project project = e.getProject();
        if (project != null)
            setValue(RoutesView.getInstance(project), state);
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


    public static class ActionColumn extends ViewOptionAction {
        @Override
        protected boolean getValue(@NotNull RoutesView view) {
            return view.isActionColumnEnabled();
        }

        @Override
        protected void setValue(@NotNull RoutesView view, boolean value) {
            view.setActionColumnEnabled(value);
        }
    }


    public static class NameColumn extends ViewOptionAction {
        @Override
        protected boolean getValue(@NotNull RoutesView view) {
            return view.isNameColumnEnabled();
        }

        @Override
        protected void setValue(@NotNull RoutesView view, boolean value) {
            view.setNameColumnEnabled(value);
        }
    }


    public static class OrderColumn extends ViewOptionAction {
        @Override
        protected boolean getValue(@NotNull RoutesView view) {
            return view.isOrderColumnEnabled();
        }

        @Override
        protected void setValue(@NotNull RoutesView view, boolean value) {
            view.setOrderColumnEnabled(value);
        }

        @Override
        public void update(@NotNull AnActionEvent e) {
            super.update(e);

            // The menu of headers belongs to the current view, and the list doesn't have this column.
            Project project = e.getProject();
            if (project != null && MainPanel.COLUMNS_MENU_PLACE.equals(e.getPlace())) {
                e.getPresentation().setVisible(RoutesView.getInstance(project).getViewMode() == ViewMode.TREE);
                e.getPresentation().setText("Order Column");
            }
        }
    }


    public static class EngineRoutes extends ViewOptionAction {
        @Override
        protected boolean getValue(@NotNull RoutesView view) {
            return view.isMountedRoutesVisible();
        }

        @Override
        protected void setValue(@NotNull RoutesView view, boolean value) {
            view.setMountedRoutesVisible(value);
        }
    }


    public static class ListAlphabetically extends ViewOptionAction {
        @Override
        protected boolean getValue(@NotNull RoutesView view) {
            return view.isListAlphabetical();
        }

        @Override
        protected void setValue(@NotNull RoutesView view, boolean value) {
            view.setListAlphabetical(value);
        }
    }


    public static class GroupsFirst extends ViewOptionAction {
        @Override
        protected boolean getValue(@NotNull RoutesView view) {
            return view.isGroupsFirst();
        }

        @Override
        protected void setValue(@NotNull RoutesView view, boolean value) {
            view.setGroupsFirst(value);
        }
    }
}
