package net.bitpot.railways.routesView;

import com.intellij.ide.PowerSaveMode;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.components.StoragePathMacros;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.module.ModuleType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowAnchor;
import com.intellij.openapi.wm.ToolWindowContentUiType;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.openapi.wm.ex.ToolWindowManagerEx;
import com.intellij.openapi.wm.ex.ToolWindowManagerListener;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.ui.content.*;
import com.intellij.util.Alarm;
import com.intellij.util.messages.MessageBusConnection;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.gui.MainPanel;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.navigation.ChooseByRouteRegistry;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;

import javax.swing.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implements tool window logic. Synchronizes the number of tool window panes
 * with the number of opened Rails modules in the project.
 */
@State(
        name="RoutesToolWindow",
        storages= {
                @Storage(value = StoragePathMacros.WORKSPACE_FILE)
        }
)
public class RoutesView implements PersistentStateComponent<RoutesView.State>,
        Disposable {

    public static RoutesView getInstance(Project project) {
        return project.getService(RoutesView.class);
    }

    @NotNull private final Project myProject;
    private ContentManager myContentManager;

    private final MainPanel mainPanel;

    private final ArrayList<RoutesViewPane> myPanes = new ArrayList<>();
    private RoutesViewPane currentPane = null;
    private ToolWindow myToolWindow;
    private final MessageBusConnection myConnection;

    private State myState = new State();
    private boolean isVertical = true;


    public RoutesView(@NotNull Project project) {
        myProject = project;
        mainPanel = new MainPanel(project, this);
        myConnection = myProject.getMessageBus().connect();

        // Subscribe on files changes to update Route list regularly.
        // We connect to project bus, as module bus don't work with this topic
        MessageBusConnection conn = project.getMessageBus().connect();
        conn.subscribe(PsiModificationTracker.TOPIC, new PSIModificationListener());
    }


    // The class and its fields should be public, otherwise they are not persisted.
    public static class State {
        public int selectedTabId;
        public boolean hideMountedRoutes;

        public ViewMode viewMode = ViewMode.LIST;
        public boolean actionColumn = true;
        public boolean nameColumn = true;
        public boolean orderColumn = true;

        // The tree is always sorted alphabetically, as it doesn't keep the order of declaration.
        public boolean listAlphabetical = false;
        public boolean groupsFirst = false;

        // Details take different place depending on the position of the tool window.
        public boolean detailsAtSide = true;
        public boolean detailsAtBottom = false;

        // Columns that are shown together -> their shares of the width.
        public Map<String, String> columnWidths = new HashMap<>();
    }


    public enum ViewMode {
        LIST, TREE
    }

    @NotNull
    @Override
    public RoutesView.State getState() {
        return myState;
    }


    @Override
    public void loadState(@NotNull RoutesView.State state) {
        myState = state;
    }


    /**
     * Initializes tool window.
     *
     * @param toolWindow Tool window to initialize.
     */
    synchronized void initToolWindow(final ToolWindow toolWindow) {
        myToolWindow = toolWindow;
        myContentManager = toolWindow.getContentManager();

        if (!ApplicationManager.getApplication().isUnitTestMode())
            toolWindow.setContentUiType(ToolWindowContentUiType.getInstance("combo"), null);

        // Add all modules that are already added till this moment.
        Module[] modules = ModuleManager.getInstance(myProject).getModules();
        for (Module m : modules)
            addModulePane(m);

        // Add listener to update mainPanel when a module is selected from
        // tool window header.
        myContentManager.addContentManagerListener(new ContentManagerListener() {
            @Override
            public void selectionChanged(@NotNull ContentManagerEvent event) {
                // When user selects a module from tool window combo,
                // selectionChanges is called twice:
                // 1. With 'remove' operation -  for previously selected item,
                // 2. With 'add' operation - for newly selected item.
                if (event.getOperation() == ContentManagerEvent.ContentOperation.add) {
                    viewSelectionChanged();
                    refreshRouteActionsStatus();
                }
            }
        });


        // Open tab that was active in previous IDE session
        if (myState.selectedTabId < myContentManager.getContentCount()) {
            Content savedContent = myContentManager.getContent(myState.selectedTabId);
            if (savedContent != null)
                myContentManager.setSelectedContent(savedContent);
        }

        mainPanel.setSettings(myState);
        mainPanel.getRouteFilter().setMountedRoutesVisible(!myState.hideMountedRoutes);

        myConnection.subscribe(ToolWindowManagerListener.TOPIC, new ToolWindowManagerListener() {

            /**
             * This method is called when ToolWindow changes its state, i.e.
             * expanded/collapsed, docked to another panel, etc.
             */
            @Override
            public void stateChanged(@NotNull ToolWindowManager toolWindowManager) {
                // We have to check if our tool window is still registered, as
                // otherwise it will raise an exception when project is closed.
                if (ToolWindowManagerEx.getInstanceEx(myProject).getToolWindow("Routes") == null)
                    return;

                updateToolWindowOrientation(toolWindow);

                if (toolWindow.isVisible())
                    if (currentPane != null && currentPane.isRoutesInvalidated())
                        currentPane.updateRoutes();

                refreshRouteActionsStatus();
            }
        });

        updateToolWindowOrientation(toolWindow);
    }


    public boolean isMountedRoutesVisible() {
        return mainPanel.getRouteFilter().isMountedRoutesVisible();
    }


    public void setMountedRoutesVisible(boolean value) {
        mainPanel.getRouteFilter().setMountedRoutesVisible(value);
        myState.hideMountedRoutes = !value;
    }


    /**
     * Returns true if a user wants to see actions. They are shown only if there is enough space.
     */
    public boolean isActionColumnEnabled() {
        return myState.actionColumn;
    }


    public void setActionColumnEnabled(boolean value) {
        myState.actionColumn = value;
        mainPanel.updateColumns();
    }


    /**
     * Returns true if a user wants to see names. They are shown only if there is enough space.
     */
    public boolean isNameColumnEnabled() {
        return myState.nameColumn;
    }


    public void setNameColumnEnabled(boolean value) {
        myState.nameColumn = value;
        mainPanel.updateColumns();
    }


    public boolean isOrderColumnEnabled() {
        return myState.orderColumn;
    }


    public void setOrderColumnEnabled(boolean value) {
        myState.orderColumn = value;
        mainPanel.updateColumns();
    }


    /**
     * Returns true if the list is sorted by paths instead of the order of declaration.
     */
    public boolean isListAlphabetical() {
        return myState.listAlphabetical;
    }


    public void setListAlphabetical(boolean value) {
        myState.listAlphabetical = value;
        mainPanel.updateSorting();
    }


    /**
     * Returns true if nodes with nested ones go first in the tree.
     */
    public boolean isGroupsFirst() {
        return myState.groupsFirst;
    }


    public void setGroupsFirst(boolean value) {
        myState.groupsFirst = value;
        mainPanel.updateSorting();
    }


    @NotNull
    public ViewMode getViewMode() {
        return myState.viewMode;
    }


    public void setViewMode(@NotNull ViewMode mode) {
        myState.viewMode = mode;
        mainPanel.setViewMode(mode);
    }


    /**
     * Returns true if the tool window is on the left or on the right.
     */
    public boolean isVertical() {
        return isVertical;
    }


    public boolean isDetailsVisible() {
        return isVertical ? myState.detailsAtSide : myState.detailsAtBottom;
    }


    public void setDetailsVisible(boolean value) {
        if (isVertical)
            myState.detailsAtSide = value;
        else
            myState.detailsAtBottom = value;

        mainPanel.setDetailsVisible(value);
    }


    // Is called very often, see MainPanel.setOrientation.
    void updateToolWindowOrientation(ToolWindow toolWindow) {
        if (toolWindow.isDisposed())
            return;

        ToolWindowAnchor anchor = toolWindow.getAnchor();
        isVertical = (anchor == ToolWindowAnchor.LEFT ||
                anchor == ToolWindowAnchor.RIGHT);

        mainPanel.setOrientation(isVertical);
        mainPanel.setDetailsVisible(isDetailsVisible());
    }


    private void viewSelectionChanged() {
        Content content = myContentManager.getSelectedContent();
        if (content == null) return;

        // Find selected pane by content.
        RoutesViewPane pane = null;
        int index = 0;
        for(RoutesViewPane p: myPanes) {
            if (p.getContent() == content) {
                pane = p;
                myState.selectedTabId = index;
                break;
            }

            index++;
        }

        setCurrentPane(pane);
    }


    @Override
    public void dispose() {
        myConnection.disconnect();
    }


    private JComponent getComponent() {
        return mainPanel.getRootPanel();
    }


    @Nullable
    public RoutesManager getCurrentRoutesManager() {
        return (currentPane == null) ? null : currentPane.getRoutesManager();
    }


    @TestOnly
    List<RoutesViewPane> getPanes() {
        return myPanes;
    }


    private void setCurrentPane(RoutesViewPane pane) {
        if (currentPane == pane)
            return;

        currentPane = pane;

        if (pane != null) {
            mainPanel.setDataSource(pane);

            if (pane.isRoutesInvalidated())
                pane.updateRoutes();

            syncPanelWithRoutesManager(pane.getRoutesManager());
        }
    }


    /**
     * Makes the tool window available if the project has Rails modules and adds panes for
     * the modules that don't have them yet. Should be called from EDT.
     *
     * @param project Project which Rails modules should be synchronized.
     */
    public static void syncRailsModules(@NotNull Project project) {
        if (!RailwaysUtils.hasRailsModules(project))
            return;

        ToolWindow toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Routes");
        if (toolWindow != null)
            toolWindow.setAvailable(true);

        RoutesView routesView = getInstance(project);
        for (Module module : ModuleManager.getInstance(project).getModules())
            routesView.addModulePane(module);
    }


    public void addModulePane(Module module) {
        // Skip if RoutesView is not initialized or if added module is not
        // Rails application.
        RailsApp railsApp = RailsApp.fromModule(module);
        if ((myContentManager == null) || railsApp == null)
            return;

        // Skip if the module already has a pane.
        for (RoutesViewPane pane : myPanes)
            if (pane.getModule() == module)
                return;

        // Register content, so we'll have a combo-box instead tool window
        // title, and each item will represent a module.
        String contentTitle = module.getName();
        Content content = myContentManager.getFactory().createContent(getComponent(),
                contentTitle, false);
        content.setTabName(contentTitle);
        content.setIcon(ModuleType.get(module).getIcon());

        // Set tool window icon to be the same as selected module icon
        content.putUserData(ToolWindow.SHOW_CONTENT_ICON, Boolean.TRUE);
        myContentManager.addContent(content);

        // Bind content with pane for further use
        RoutesViewPane pane = new RoutesViewPane(railsApp, myToolWindow, content);
        Disposer.register(this, pane);
        myPanes.add(pane);

        // Register contributor
        ChooseByRouteRegistry.getInstance(myProject)
                .addContributorFor(pane.getRoutesManager());

        // Subscribe to RoutesManager events.
        pane.getRoutesManager().addListener(new MyRoutesManagerListener());

        // And select pane if it's the first one.
        if (myPanes.size() == 1)
            setCurrentPane(pane);
    }


    /**
     * Removes the pane of a module that is removed from a project. Can be called from any thread.
     *
     * @param project Project which contained the module.
     * @param module Removed module.
     */
    public static void onModuleRemoved(@NotNull Project project, @NotNull Module module) {
        ApplicationManager.getApplication().invokeLater(() -> {
            // Don't create the view and all its UI if it's not used yet.
            RoutesView view = project.getServiceIfCreated(RoutesView.class);
            if (view != null)
                view.removeModulePane(module);
        }, project.getDisposed());
    }


    private void removeModulePane(Module module) {
        // Find corresponding content by module...
        for (RoutesViewPane pane : myPanes)
            if (pane.getModule() == module) {
                // ... and remove it from panels list.
                myContentManager.removeContent(pane.getContent(), true);
                myPanes.remove(pane);

                // Another pane is already selected, if there is any.
                if (currentPane == pane)
                    setCurrentPane(null);

                // Remove contributor
                ChooseByRouteRegistry.getInstance(myProject)
                        .removeContributor(pane.getRoutesManager());

                Disposer.dispose(pane);
                break;
            }
    }


    /**
     * Updates appearance of MainPanel according to the state of RoutesManager.
     *
     * @param routesManager Routes manager which state will be used for
     *                      appearance sync.
     */
    private void syncPanelWithRoutesManager(RoutesManager routesManager) {
        mainPanel.setRoutes(routesManager.getRouteList(), routesManager);
        mainPanel.showState(PanelState.of(routesManager));

        if (routesManager.getRoutesState() == RoutesManager.UPDATED)
            updateRouteActionsStatus();
    }

    private boolean isLiveHighlightingEnabled() {
        return currentPane != null && currentPane.getRoutesManager().getState().liveActionHighlighting;
    }

    private void refreshRouteActionsStatus() {
        if (currentPane == null)
            return;

        RoutesManager rm = currentPane.getRoutesManager();
        RouteList routes = rm.getRouteList();
        if (rm.isUpdating() || routes.size() == 0 || !isLiveHighlightingEnabled())
            return;

        updateRouteActionsStatus();
    }


    /**
     * Finds actions of the routes from the current pane and then repaints them.
     */
    private void updateRouteActionsStatus() {
        RoutesViewPane pane = currentPane;
        if (pane == null)
            return;

        RouteList routes = pane.getRoutesManager().getRouteList();
        RailwaysUtils.updateActionsStatus(pane.getModule(), routes, this, () -> {
            if (pane == currentPane && routes == pane.getRoutesManager().getRouteList())
                mainPanel.refresh();
        });
    }


    private class PSIModificationListener implements PsiModificationTracker.Listener {
        final Alarm alarm = new Alarm(RoutesView.this);

        @Override
        public void modificationCountChanged() {
            if (PowerSaveMode.isEnabled() ||
                    myToolWindow == null || !myToolWindow.isVisible() ||
                    !isLiveHighlightingEnabled())
                return;

            alarm.cancelAllRequests();
            alarm.addRequest(RoutesView.this::refreshRouteActionsStatus, 1000, ModalityState.nonModal());
        }
    }



    private class MyRoutesManagerListener implements RoutesManagerListener {
        @Override
        public void stateChanged(final RoutesManager routesManager) {
            // Railways can invoke this event from another thread
            UIUtil.invokeLaterIfNeeded(() -> {
                // Synchronize with routesManager only if it belongs to
                // currently selected pane.
                if (routesManager == getCurrentRoutesManager())
                    syncPanelWithRoutesManager(routesManager);
            });
        }
    }
}
