package net.bitpot.railways.utils;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.ExecutionModes;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationType;
import com.intellij.notification.Notifications;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.actionSystem.ex.ActionUtil;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.util.concurrency.AppExecutorUtil;
import net.bitpot.railways.gui.ErrorInfoDlg;
import net.bitpot.railways.gui.StringFormatter;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.routesView.RoutesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.gem.RubyGemExecutionContext;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;

import java.util.HashMap;
import java.util.Map;

/**
 * Class that contains all API methods for Railways plugin.
 */
public class RailwaysUtils {
    @SuppressWarnings("unused")
    private final static Logger log = Logger.getInstance(RailwaysUtils.class.getName());

    public final static StringFormatter STRIP_REQUEST_FORMAT = RailwaysUtils::stripRequestFormat;

    /**
     * Returns true if specified project has at least one Ruby on Rails module.
     *
     * @param project Project which should be checked for Rails modules.
     * @return True if a project has at least one Ruby on Rails module.
     */
    public static boolean hasRailsModules(Project project) {
        Module[] modules = ModuleManager.getInstance(project).getModules();
        for (Module m : modules)
            if (RailsApp.fromModule(m) != null)
                return true;

        return false;
    }


    /**
     * Internally used method that runs rake task and gets its output. This
     * method should be called from backgroundable task.
     *
     * @param module Rails module for which rake task should be run.
     * @return Output of 'rake routes'.
     * @throws ExecutionException If the task cannot be started.
     */
    @NotNull
    public static ProcessOutput queryRakeRoutes(@NotNull Module module, @NotNull String routesTaskName,
                                                @Nullable String railsEnv) throws ExecutionException {
        // Get root path of Rails application from module.
        RailsApp app = RailsApp.fromModule(module);
        if ((app == null) || (app.getRailsApplicationRoot() == null))
            throw new ExecutionException("Rails application is not found in '" + module.getName() + "' module");

        String moduleContentRoot = app.getRailsApplicationRoot().getPresentableUrl();

        ModuleRootManager mManager = ModuleRootManager.getInstance(module);
        Sdk sdk = mManager.getSdk();
        if (sdk == null) {
            String message = "Cannot update route list for '" + module.getName() +
                    "' module, because its SDK is not set";
            Notifications.Bus.notify(new Notification("Railways", "Railways error", message,
                    NotificationType.ERROR), module.getProject());
            throw new ExecutionException(message);
        }

        // Should be passed as an environment variable: recent Rails versions ignore
        // "RAILS_ENV=..." argument, as "rails routes" is not a rake task anymore.
        Map<String, String> envs = new HashMap<>();
        if (railsEnv != null)
            envs.put("RAILS_ENV", railsEnv);

        // Will work on IntelliJ platform since 2017.3
        ProcessOutput output = RubyGemExecutionContext.create(sdk, "rails")
                .withModule(module)
                .withWorkingDirPath(moduleContentRoot)
                .withExecutionMode(new ExecutionModes.SameThreadMode())
                .withAdditionalEnvs(envs)
                .withArguments(routesTaskName, "--trace")
                .executeScript();
        if (output == null)
            throw new ExecutionException("Cannot run 'rails " + routesTaskName + "'");

        return output;
    }


    /**
     * Shows a dialog with 'rake routes' error stacktrace.
     *
     * @param routesManager RoutesManager which error stacktrace should be
     *                      displayed.
     */
    public static void showErrorInfo(@NotNull RoutesManager routesManager) {
        ErrorInfoDlg.showError("Error information:",
                routesManager.getParseErrorStackTrace());
    }


    /**
     * Invokes action with specified ID. This method provides very simple
     * implementation of invoking action manually when ActionEvent and
     * DataContext are unavailable. Created DataContext in this method provides
     * only CommonDataKeys.PROJECT value.
     *
     * @param actionId ID of action to invoke
     * @param project Current project
     */
    public static void invokeAction(String actionId, final Project project) {
        AnAction act = ActionManager.getInstance().getAction(actionId);

        // For simple actions which don't heavily use data context, we can create
        // it manually.
        DataContext dataContext = SimpleDataContext.getProjectContext(project);

        ActionUtil.performAction(act, AnActionEvent.createEvent(act, dataContext, null,
                ActionPlaces.UNKNOWN, ActionUiKind.NONE, null));
    }


    /**
     * Finds actions of the routes in background. If the project is being indexed, waits until the
     * indexing is finished.
     *
     * @param module Rails module which routes belong to.
     * @param routeList Routes to update.
     * @param parent The update is cancelled when this object is disposed.
     * @param onUpdated Is called in UI thread when all routes are updated.
     */
    public static void updateActionsStatus(@NotNull Module module, @NotNull RouteList routeList,
                                           @NotNull Disposable parent, @NotNull Runnable onUpdated) {
        // TODO: investigate multiple calls of this method when switching focus from code to tool window without any changes.

        ReadAction.nonBlocking(() -> {
                    RailsApp app = module.isDisposed() ? null : RailsApp.fromModule(module);
                    if (app == null)
                        return;

                    for (Route route : routeList) {
                        ProgressManager.checkCanceled();
                        route.updateActionStatus(app);
                    }
                })
                .inSmartMode(module.getProject())
                .expireWith(parent)
                .coalesceBy(RailwaysUtils.class, module)
                .finishOnUiThread(ModalityState.nonModal(), ignored -> onUpdated.run())
                .submit(AppExecutorUtil.getAppExecutorService());
    }


    private final static String FORMAT_STR = "(.:format)";

    @NotNull
    public static String stripRequestFormat(@NotNull String routePath) {
        int endIndex = routePath.length() - FORMAT_STR.length();
        if (routePath.indexOf(FORMAT_STR) == endIndex)
            return routePath.substring(0, endIndex);

        return routePath;
    }

}
