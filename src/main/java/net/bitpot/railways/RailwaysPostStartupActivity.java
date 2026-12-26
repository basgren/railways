package net.bitpot.railways;

import com.intellij.facet.Facet;
import com.intellij.facet.FacetManager;
import com.intellij.facet.FacetManagerListener;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.ModuleListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import com.intellij.util.messages.MessageBusConnection;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Keeps the Routes tool window in sync with Rails modules of a project.
 * <p>
 * The IDE uses the same instance of this class for all opened projects, so it must not store
 * any project-related state.
 */
public class RailwaysPostStartupActivity implements ProjectActivity {

    @Nullable
    @Override
    public Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        MessageBusConnection connection = project.getMessageBus().connect();
        connection.subscribe(ModuleListener.TOPIC, new ProjectModulesListener());
        connection.subscribe(FacetManager.FACETS_TOPIC, new RailsFacetListener());

        // Rails modules could have been detected before the listeners were subscribed.
        syncRailsModules(project);

        return Unit.INSTANCE;
    }


    /**
     * Shows the tool window and adds panes for Rails modules that were not known when the tool
     * window was registered. The IDE can detect Rails in a module after the project is opened.
     */
    private static void syncRailsModules(@NotNull Project project) {
        ApplicationManager.getApplication().invokeLater(
                () -> RoutesView.syncRailsModules(project), project.getDisposed());
    }


    private static class RailsFacetListener implements FacetManagerListener {
        @Override
        public void facetAdded(@NotNull Facet facet) {
            syncRailsModules(facet.getModule().getProject());
        }
    }


    private static class ProjectModulesListener implements ModuleListener {
        @Override
        public void modulesAdded(@NotNull Project project, @NotNull List<? extends Module> modules) {
            syncRailsModules(project);
        }

        @Override
        public void moduleRemoved(@NotNull Project project, @NotNull Module module) {
            RoutesView.getInstance(project).removeModulePane(module);
        }
    }
}
