package net.bitpot.railways.actions;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.actionSystem.KeepPopupOnPerform;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.DumbAwareToggleAction;
import com.intellij.ui.BadgeIconSupplier;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Menu of request methods to be shown. If nothing is selected, all methods are shown.
 */
public class MethodFilterGroup extends DefaultActionGroup implements DumbAware {

    private static final List<RequestMethod> METHODS = List.of(RequestMethods.GET, RequestMethods.POST,
            RequestMethods.PATCH, RequestMethods.PUT, RequestMethods.DELETE, RequestMethods.ANY,
            RequestMethods.OTHER);

    private final BadgeIconSupplier icon = new BadgeIconSupplier(AllIcons.General.Filter);
    private final RoutesFilter filter;


    public MethodFilterGroup(@NotNull RoutesFilter filter) {
        this.filter = filter;

        setPopup(true);
        Presentation presentation = getTemplatePresentation();
        presentation.setText("Filter by Method");
        presentation.setIcon(AllIcons.General.Filter);

        addSeparator("Show Only");
        for (RequestMethod method : METHODS)
            add(new MethodAction(method));

        addSeparator();
        add(new AllMethodsAction());
    }


    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setIcon(icon.getInfoIcon(!filter.getMethods().isEmpty()));
    }


    @NotNull
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }


    private class MethodAction extends DumbAwareToggleAction {
        private final RequestMethod method;

        MethodAction(RequestMethod method) {
            super(method == RequestMethods.ANY ? "ANY" : method.getName());
            this.method = method;

            // Several methods can be selected at once.
            getTemplatePresentation().setKeepPopupOnPerform(KeepPopupOnPerform.Always);
        }

        @Override
        public boolean isSelected(@NotNull AnActionEvent e) {
            return filter.getMethods().contains(method);
        }

        @Override
        public void setSelected(@NotNull AnActionEvent e, boolean state) {
            Set<RequestMethod> methods = new HashSet<>(filter.getMethods());
            if (state)
                methods.add(method);
            else
                methods.remove(method);

            filter.setMethods(methods);
        }

        @NotNull
        @Override
        public ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }
    }


    private class AllMethodsAction extends DumbAwareAction {
        AllMethodsAction() {
            super("All Methods");
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent e) {
            filter.setMethods(Set.of());
        }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabled(!filter.getMethods().isEmpty());
        }

        @NotNull
        @Override
        public ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.EDT;
        }
    }
}
