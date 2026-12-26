package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.ide.actions.GotoActionBase;
import com.intellij.ide.util.gotoByName.ChooseByNameFilter;
import com.intellij.ide.util.gotoByName.ChooseByNamePopup;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.psi.PsiDocumentManager;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import net.bitpot.railways.navigation.ChooseByRouteNameFilter;
import net.bitpot.railways.navigation.ChooseByRouteRegistry;
import net.bitpot.railways.navigation.GotoRouteFilterConfiguration;
import net.bitpot.railways.navigation.GotoRouteMethodModel;
import net.bitpot.railways.navigation.RouteItemsContributor;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Action opens popup with list of all routes.
 */
public class GotoRouteMethodAction extends GotoActionBase {

    @Override
    protected void gotoActionPerformed(AnActionEvent e) {

        final Project project = e.getData(PlatformDataKeys.PROJECT);
        if (project == null || !prepareRoutes(project)) {
            // Is usually reset when the popup is closed. The action is disabled until then.
            myInAction = null;
            return;
        }

        final GotoRouteMethodModel model = new GotoRouteMethodModel(project);
        PsiDocumentManager.getInstance(project).commitAllDocuments();

        showNavigationPopup(e, model, new GotoActionCallback<RequestMethod>() {

            @Override
            protected ChooseByNameFilter<RequestMethod> createFilter(@NotNull ChooseByNamePopup popup) {
                return new ChooseByRouteNameFilter(popup, model,
                        GotoRouteFilterConfiguration.getInstance(project), project);
            }


            @Override
            public void elementChosen(ChooseByNamePopup popup, Object element) {
                if (element instanceof Route)
                    ((Route) element).navigate(true);
            }
        });
    }


    /**
     * Opens the Routes panel if there is nothing to choose from yet. The panel shows that routes are being
     * loaded or why they cannot be loaded.
     *
     * @return True if routes are loaded and can be shown in the popup.
     */
    private static boolean prepareRoutes(@NotNull Project project) {
        ToolWindow toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Routes");
        // Creates contents of the panel if it hasn't been opened yet, so routes start to load.
        if (toolWindow != null)
            toolWindow.getContentManager();

        for (RouteItemsContributor contributor : ChooseByRouteRegistry.getInstance(project).getRouteContributors())
            if (contributor.getRoutesManager().hasLoadedRoutes())
                return true;

        if (toolWindow != null)
            toolWindow.activate(null);

        return false;
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }


    @Override
    public void update(@NotNull AnActionEvent event) {
        // Disables the action while the popup is opened.
        super.update(event);

        Project project = event.getProject();
        if (project == null || !RailwaysUtils.hasRailsModules(project))
            event.getPresentation().setEnabled(false);
    }
}
