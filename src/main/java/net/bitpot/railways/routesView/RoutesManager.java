package net.bitpot.railways.routesView;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleUtilCore;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.vfs.VirtualFile;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.parser.RailsRoutesParser;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;

import java.io.File;
import java.util.LinkedList;
import java.util.stream.Stream;

/**
 * Class is responsible for receiving and storing the list of routes for
 * a Rails module.
 */
@State(
        name = "RailwaysModuleConfiguration",
        storages = {@Storage(value = "$MODULE_FILE$")}
)
public class RoutesManager implements PersistentStateComponent<RoutesManager.State> {

    /**
     * Default state. It is set just after RoutesManager is created.
     */
    public static final int DEFAULT     = 0;


    /**
     * This state is set when RoutesManager is requested routes and awaiting
     * for result.
     */
    public static final int UPDATING    = 1;

    /**
     * The state is set when routes were successfully parsed and RouteList
     * created.
     */
    public static final int UPDATED     = 2;

    /**
     * This state is set when routes couldn't be retrieved by some reasons
     */
    public static final int ERROR       = 3;


    private int myRoutesState = DEFAULT;

    private final LinkedList<RoutesManagerListener> listeners = new LinkedList<>();

    private RoutesLoader routesLoader = RailwaysUtils::queryRakeRoutes;

    // Is set from the moment when an update is requested till the end of the update task.
    private boolean updating = false;

    // Routes were changed during the update, so they should be updated once again.
    private boolean updateRequested = false;

    // This field is set only when route update task is being executed.
    private volatile ProgressIndicator routesUpdateIndicator = null;
    private volatile boolean cancelRequested = false;

    private final RailsRoutesParser parser;
    private RouteList routeList = new RouteList();

    // The list of routes was successfully loaded at least once.
    private boolean routesLoaded = false;

    // Rails module
    private final Module module;

    private State myModuleSettings = new State();


    public static class State {
        // Name of rake task which retrieves routes.
        public String routesTaskName = "routes";

        // Environment which is used to run rake task.
        public String environment = null;

        // Automatically update routes when routes.rb file is changed.
        public Boolean autoUpdate = false;

        // Check whether route action is found in the project and highlight
        // actions in route list depending on their availability.
        public boolean liveActionHighlighting = true;
    }


    /**
     * Constructor of RoutesManager.
     *
     * @param railsModule Rails module which routes will be served by
     *                    RoutesManager. Specified module should be a Rails
     *                    application module.
     */
    public RoutesManager(Module railsModule) {
        parser = new RailsRoutesParser(railsModule);
        module = railsModule;
    }


    /**
     * Returns current state of RouteManager.
     * @return Current state.
     */
    public int getRoutesState() {
        return myRoutesState;
    }


    /**
     * Returns plugin module settings.
     * @return ModuleSettings instance.
     */
    @NotNull
    @Override
    public State getState() {
        return myModuleSettings;
    }


    /**
     * This method is called when new component state is loaded. A component should expect this method
     * to be called at any moment of its lifecycle. The method can and will be called several times, if
     * config files were externally changed while IDEA running.
     */
    @Override
    public void loadState(@NotNull State state) {
        myModuleSettings = state;
    }


    /**
     * Returns a module which is served by the RoutesManager.
     *
     * @return Linked module.
     */
    public Module getModule() {
        return module;
    }


    public void addListener(RoutesManagerListener listener) {
        listeners.add(listener);
    }


    @SuppressWarnings("unused")
    public boolean removeListener(RoutesManagerListener listener) {
        return listeners.remove(listener);
    }


    /**
     * Returns current RouteList. Returned value is always valid RouteList
     * object, but this object is recreated each time routes are updated.
     * @return Current route list.
     */
    @NotNull
    public RouteList getRouteList() {
        return routeList;
    }


    private void setRouteList(@NotNull RouteList routes) {
        routeList = routes;
        routesLoaded = true;
    }


    /**
     * Returns true if routes have been successfully loaded at least once, so the route list shows
     * the routes of the application, even if there are none of them.
     */
    public boolean hasLoadedRoutes() {
        return routesLoaded;
    }


    /**
     * Initializes route list. Does nothing if cache is disabled.
     * When cache is enabled, tries to get routes from cache and if not found
     * tries to update routes.
     */
    public void initRouteList() {
        String cachedOutput = getCachedOutput();
        RouteList cachedRoutes = cachedOutput == null ? null : parser.parse(cachedOutput, null);

        // Previous versions of the plugin could cache an error message instead of routes.
        if (cachedRoutes == null || cachedRoutes.isEmpty())
            updateRouteList();
        else {
            setRouteList(cachedRoutes);
            setState(UPDATED);
        }
    }


    /**
     * Returns true if routes update task is in progress.
     *
     * @return True if routes are being updated.
     */
    public boolean isUpdating() {
        return updating;
    }


    /**
     * Cancels route update if the task is in progress.
     */
    public void cancelRoutesUpdate() {
        if (!isUpdating())
            return;

        updateRequested = false;

        // The task checks this flag when it's started.
        cancelRequested = true;

        ProgressIndicator indicator = routesUpdateIndicator;
        if (indicator != null)
            indicator.cancel();
    }


    /**
     * Updates route list after the routes are changed. If the list is already being updated, it
     * will be updated once again after that, as the current update can miss the changes.
     */
    public void requestRouteListUpdate() {
        if (!updateRouteList())
            updateRequested = true;
    }


    /**
     * Updates route list. The method starts task that call 'rake routes' and parses result after complete.
     * After routes are parsed, Routes panel is updated.
     *
     * @return True if update task is started, false if new task is not started because routes update is in progress.
     */
    public boolean updateRouteList() {
        if (isUpdating())
            return false;

        updating = true;
        cancelRequested = false;
        setState(UPDATING);

        // Save all documents to make sure that requestMethods will be collected using actual files.
        ApplicationManager.getApplication().invokeLater(() -> {
            FileDocumentManager.getInstance().saveAllDocuments();
            (new UpdateRoutesTask(getRoutesFilesMTime())).queue();
        }, module.getDisposed());

        return true;
    }


    @TestOnly
    void setRoutesLoader(@NotNull RoutesLoader loader) {
        routesLoader = loader;
    }


    public int getParserErrorCode() {
        return parser.getErrorCode();
    }


    /**
     * Returns ruby exception stack trace from output of executed rake-task.
     *
     * @return Error stack trace.
     */
    public String getParseErrorStackTrace() {
        return parser.getErrorStacktrace();
    }


    /**
     * Sets new state of RoutesManager and notifies all listeners if the state
     * was changed.
     *
     * @param newState New state of RouteManager.
     */
    private void setState(int newState) {
        if (myRoutesState == newState)
            return;

        myRoutesState = newState;

        // Notify listeners.
        for (RoutesManagerListener l : listeners)
            l.stateChanged(this);
    }


    /**
     * Internal class that is responsible for executing rake task and receiving
     * its output.
     */
    private class UpdateRoutesTask extends Task.Backgroundable {

        // Modification time of the routes files before the update.
        private final long routesMTime;

        private ProcessOutput output;
        private String errorMessage;


        public UpdateRoutesTask(long routesMTime) {
            super(module.getProject(), "Retrieving application routes...", true);
            this.routesMTime = routesMTime;

            setCancelText("Cancel Task");
        }


        @Override
        public void run(@NotNull ProgressIndicator indicator) {
            indicator.setText("Updating route list for module "  +
                    getModule().getName() + "...");
            indicator.setFraction(0.0);
            indicator.setIndeterminate(false);

            // Save indicator to be able to cancel task execution.
            routesUpdateIndicator = indicator;
            if (cancelRequested)
                indicator.cancel();

            indicator.checkCanceled();

            try {
                output = routesLoader.load(getModule(), myModuleSettings.routesTaskName,
                        myModuleSettings.environment);
            } catch (ExecutionException e) {
                errorMessage = e.getMessage();
            }

            indicator.setFraction(1.0);
        }


        @Override
        public void onSuccess() {
            finishUpdate();

            if (!myProject.isOpen() || myProject.isDisposed())
                return;

            if (output != null)
                parseRakeRoutesOutput(output, routesMTime);
            else
                showError(errorMessage);
        }


        @Override
        public void onCancel() {
            finishUpdate();
            updateRequested = false;

            setState(UPDATED);
        }


        @Override
        public void onThrowable(@NotNull Throwable error) {
            finishUpdate();
            showError(error.toString());

            super.onThrowable(error);
        }


        @Override
        public void onFinished() {
            if (!updateRequested || module.isDisposed())
                return;

            updateRequested = false;
            updateRouteList();
        }


        private void finishUpdate() {
            routesUpdateIndicator = null;
            updating = false;
        }


        private void showError(@Nullable String message) {
            parser.setError(message == null ? "Unknown error" : message);
            setState(ERROR);
        }
    }


    /**
     * Parses 'rake routes' output and notifies all listeners that route list was updated.
     *
     * @param output Output of the task.
     * @param routesMTime Modification time of the routes files when the task was started.
     */
    private void parseRakeRoutesOutput(@NotNull ProcessOutput output, long routesMTime) {
        RouteList newRoutes = parser.parse(output.getStdout(), output.getStderr(), output.getExitCode());

        // After routes parsing we can have several situations:
        // 1. parser contains routes and isErrorReported = false. Everything is OK.
        // 2. parser contains no routes and isErrorsReported = true. It means that there was an exception thrown.
        // 3. parser contains routes and isErrorReported = true. In the most cases it's warnings (deprecation etc),
        //    so everything is OK.
        // TODO: possibly, we should report about warnings somehow.
        if (newRoutes.isEmpty() && parser.isErrorReported()) {
            // The previous routes are kept: they are more useful than an empty list.
            setState(ERROR);
        } else {
            setRouteList(newRoutes);
            cacheOutput(output.getStdout(), routesMTime);
            setState(UPDATED);
        }
    }


    /**
     * Saves passed output string to cache file and sets the same modification time as routes.rb had
     * before the update. So if the routes were changed meanwhile, the cache won't be used.
     *
     * @param output String that contains stdout of 'rake routes' command.
     * @param routesMTime Modification time of the routes files.
     */
    private void cacheOutput(String output, long routesMTime) {
        try {
            String fileName = getCacheFileName();
            if (fileName == null)
                return;

            // Cache output
            File f = new File(fileName);
            FileUtil.writeToFile(f, output.getBytes(), false);

            f.setLastModified(routesMTime);
        } catch (Exception e) {
            // Do nothing
        }
    }


    /**
     * Returns modification time of the most recently modified routes file in Rails project.
     *
     * @return Modification time of routes.rb file or 0 if it cannot be retrieved.
     */
    private long getRoutesFilesMTime() {
        RailsApp railsApp = RailsApp.fromModule(module);

        if (railsApp == null)
            return 0;

        RailsApp.RoutesFiles<VirtualFile> files = railsApp.getRoutesFiles();

        return getLastModified(files.allFiles()
                .map((routesFile) -> new File(routesFile.getPresentableUrl())));
    }


    /**
     * Returns modification time of the most recently modified file or 0 if there are no files.
     */
    static long getLastModified(@NotNull Stream<File> files) {
        return files.mapToLong(File::lastModified).max().orElse(0);
    }


    /**
     * Returns cached output if cache file exists and actual. Cache file is
     * considered to be actual if its modification time is the same as for
     * routes.rb file of current project.
     *
     * @return String that contains cached output or null if no valid cache
     * date is found.
     */
    @Nullable
    private String getCachedOutput() {
        try {
            String fileName = getCacheFileName();
            if (fileName == null)
                return null;

            File f = new File(fileName);

            // Check if cached file still contains actual data. Cached file and routes.rb file should have the same
            // modification time.
            long routesMTime = getRoutesFilesMTime();
            if (routesMTime != f.lastModified())
                return null;

            return FileUtil.loadFile(f);
        } catch (Exception e) {
            return null;
        }
    }


    /**
     * Returns name of the cache file which contains output data.
     *
     * @return Name of the cache file.
     */
    @Nullable
    private String getCacheFileName() {
        // TODO: check where cache file is placed in IntelliJ IDEA
        File moduleDir = new File(ModuleUtilCore.getModuleDirPath(getModule()));
        if (!moduleDir.isDirectory())
            return null;

        return new File(moduleDir, "railways.cache").getPath();
    }

}