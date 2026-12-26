package net.bitpot.railways.models;

import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.concurrency.annotations.RequiresReadLock;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.utils.RailwaysPsiUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.classes.RClass;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.methods.RMethod;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.methods.Visibility;

import javax.swing.*;


/**
 * Contains information about controller action.
 * <p>
 * Everything that requires reading of Ruby code is collected in {@link #update}, which is called in
 * background. Other methods return collected values, so they can be used for painting in UI thread,
 * where the code cannot be read.
 */
public class RailsActionInfo {

    /**
     * @param psiClass Class which is referenced by route action, it might not have implementation
     *                 of the method, as the method can be inherited.
     * @param className Qualified name of the class.
     * @param psiMethod Route action method.
     * @param visibility Visibility of the method.
     */
    private record Data(@Nullable RClass psiClass, @Nullable String className,
                        @Nullable RMethod psiMethod, @Nullable Visibility visibility) {
        static final Data EMPTY = new Data(null, null, null, null);
    }

    // Is written in background and read in UI thread, so all values are replaced at once.
    @NotNull
    private volatile Data data = Data.EMPTY;


    @Nullable
    public RClass getPsiClass() {
        return data.psiClass;
    }


    /**
     * Returns qualified name of the class, or null if the class is not found.
     */
    @Nullable
    public String getClassName() {
        return data.className;
    }


    @Nullable
    public RMethod getPsiMethod() {
        return data.psiMethod;
    }


    public Icon getIcon() {
        Visibility vis = getMethodVisibility();
        if (vis != null)
            switch (vis) {
                case PRIVATE:
                case PROTECTED:
                    return RailwaysIcons.NODE_METHOD;

                case PUBLIC:
                    return RailwaysIcons.NODE_ROUTE_ACTION;
            }

        return RailwaysIcons.NODE_ERROR;
    }


    @Nullable
    public Visibility getMethodVisibility() {
        return data.visibility;
    }


    // TODO: cache found classes and methods to reuse found values.
    @RequiresReadLock
    public void update(RailsApp app, String controllerShortName, String actionName) {
        if ((app == null) || controllerShortName.isEmpty()) {
            data = Data.EMPTY;
            return;
        }

        RClass psiClass = data.psiClass;
        RMethod psiMethod = data.psiMethod;

        String qualifiedName =
                RailwaysPsiUtils.getControllerClassNameByShortName(controllerShortName);

        if (psiClass != null && (!psiClass.isValid() ||
                !qualifiedName.equalsIgnoreCase(RailwaysPsiUtils.getQualifiedName(psiClass)))) {
            psiMethod = null;
            psiClass = null;
        }

        // Find psiClass if it's not specified or already invalid.
        if (psiClass == null) {
            psiClass = RailwaysPsiUtils.findControllerClass(app, qualifiedName);
        }

        if (psiClass != null) {
            // Even if psiMethod is valid, its name can be different - it usually happens when user edits
            // method name - the psiElement is just updated. A method from a parent class or a module can
            // be overridden at any time, so it's always searched for again.
            if (psiMethod == null || !psiMethod.isValid() || !actionName.equals(psiMethod.getName()) ||
                    !PsiTreeUtil.isAncestor(psiClass, psiMethod, true))
                psiMethod = RailwaysPsiUtils.findControllerMethod(app, psiClass, actionName);
        }

        data = new Data(psiClass, psiClass == null ? null : RailwaysPsiUtils.getQualifiedName(psiClass),
                psiMethod, psiMethod == null ? null : psiMethod.getVisibility());
    }

}
