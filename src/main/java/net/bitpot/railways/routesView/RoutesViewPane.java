package net.bitpot.railways.routesView;

import com.intellij.ide.PowerSaveMode;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.psi.*;
import com.intellij.ui.content.Content;
import com.intellij.util.Alarm;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;

/**
 * Stores data for a module panel in Routes tool window.
 */
public class RoutesViewPane implements Disposable {

    private final Module myModule;
    private final Content myContent;
    private final RoutesManager myRoutesManager;
    private boolean isInvalidated = false;


    /**
     * Creates a separate panel for Rails module.
     *
     * @param railsApp Rails module that will be represented by this pane.
     * @param toolWindow Parent tool window
     */
    RoutesViewPane(RailsApp railsApp, ToolWindow toolWindow, Content content) {
        myModule = railsApp.getModule();
        myContent = content;

        myRoutesManager = myModule.getService(RoutesManager.class);
        myRoutesManager.initRouteList();

        PsiTreeChangeListener routesChangeListener = new MyPsiTreeChangeListener(toolWindow);

        PsiManager.getInstance(myModule.getProject())
                .addPsiTreeChangeListener(routesChangeListener, this);
    }


    public void dispose() {
        // The listener and its alarm are disposed automatically together with this pane.
    }


    public Content getContent() {
        return myContent;
    }


    public Module getModule() {
        return myModule;
    }


    public RoutesManager getRoutesManager() {
        return myRoutesManager;
    }


    public boolean isRoutesInvalidated() {
        return isInvalidated;
    }


    public void updateRoutes() {
        myRoutesManager.requestRouteListUpdate();
        isInvalidated = false;
    }


    /**
     * Sets flag when routes should be updated, but the actual update was
     * skipped by performance reasons (panel or tool window wasn't visible).
     */
    private void invalidateRoutes() {
        isInvalidated = true;
    }


    private class MyPsiTreeChangeListener extends PsiTreeChangeAdapter {
        private final Alarm alarm = new Alarm(RoutesViewPane.this);
        private final ToolWindow myToolWindow;

        MyPsiTreeChangeListener(ToolWindow toolWindow) {
            myToolWindow = toolWindow;
        }


        @Override
        public void childrenChanged(@NotNull PsiTreeChangeEvent event) {
            if (PowerSaveMode.isEnabled() || !myRoutesManager.getState().autoUpdate)
                return;

            // Handle only changes in routes file.
            PsiFile f = event.getFile();

            if (f == null)
                return;

            // Files can be added while the project is opened, so they are not remembered here.
            VirtualFile changedFile = f.getVirtualFile();
            RailsApp railsApp = RailsApp.fromModule(myModule);
            if (changedFile == null || railsApp == null ||
                    railsApp.getRoutesFiles().allFiles().noneMatch(changedFile::equals))
                return;

            // Don't perform update if panel or tool window is invisible.
            if (!myToolWindow.isVisible() || !myContent.isSelected()) {
                invalidateRoutes();
                return;
            }

            alarm.cancelAllRequests();
            alarm.addRequest(RoutesViewPane.this::updateRoutes, 700, ModalityState.nonModal());
        }
    }
}