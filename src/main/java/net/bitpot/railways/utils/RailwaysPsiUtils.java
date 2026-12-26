package net.bitpot.railways.utils;

import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.stubs.StubIndex;
import com.intellij.psi.util.PsiElementFilter;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.concurrency.AppExecutorUtil;
import com.intellij.util.concurrency.annotations.RequiresBackgroundThread;
import com.intellij.util.concurrency.annotations.RequiresReadLock;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;
import org.jetbrains.plugins.ruby.ruby.codeInsight.resolve.scope.RElementWithFQN;
import org.jetbrains.plugins.ruby.ruby.lang.psi.RPsiElement;
import org.jetbrains.plugins.ruby.ruby.lang.psi.RubyPsiUtil;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.classes.RClass;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.methods.RMethod;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.modules.RModule;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.names.RSuperClass;
import org.jetbrains.plugins.ruby.ruby.lang.psi.holders.RContainer;
import org.jetbrains.plugins.ruby.ruby.lang.psi.indexes.RubyClassModuleNameIndex;
import org.jetbrains.plugins.ruby.ruby.lang.psi.methodCall.RCall;
import org.jetbrains.plugins.ruby.utils.NamingConventions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Class that contains helper methods for working with PSI elements.
 *
 * Created by Basil Gren on 11/27/14.
 */
public class RailwaysPsiUtils {


    /**
     * Searches for controller in application and libraries.
     *
     * @param app Rails app for the current module
     * @param qualifiedClassName Full class name with modules, ex. "Devise::SessionsController"
     * @return Found RClass object or null if nothing is found.
     */
    @Nullable
    public static RClass findControllerClass(RailsApp app, String qualifiedClassName) {
        if ((app == null) || qualifiedClassName.isEmpty())
            return null;

        return findControllerClass(app, List.of(qualifiedClassName));
    }


    /**
     * @param names Possible full names of the class, the first existing one is used.
     */
    @Nullable
    private static RClass findControllerClass(@NotNull RailsApp app, @NotNull List<String> names) {
        RContainer cont = findClassOrModule(names, app.getModule());
        return cont instanceof RClass ? (RClass)cont : null;
    }


    /**
     * Searched for method implementation recursively in current class and all
     * included modules, then if not found, in parent class and all included
     * modules, etc.
     *
     * @param app Rails app.
     * @param ctrlClass Class in which method implementation will be searched for.
     * @param methodName Name of the method to find.
     * @return RMethod object of null.
     */
    @Nullable
    public static RMethod findControllerMethod(RailsApp app,
                                               @NotNull RClass ctrlClass,
                                               @NotNull String methodName) {
        RClass currentClass = ctrlClass;

        // Inheritance can be cyclic while the code is being edited, ex. "class A < A".
        Set<RClass> visitedClasses = new HashSet<>();

        while (visitedClasses.add(currentClass)) {
            ProgressManager.checkCanceled();

            RMethod method = RubyPsiUtil.getMethodWithPossibleZeroArgsByName(currentClass, methodName);
            if (method != null)
                return method;

            method = findMethodInClassModules(app, currentClass, methodName);
            if (method != null)
                return method;

            // Search in parent classes
            RSuperClass psiParentRef = currentClass.getPsiSuperClass();
            if ((psiParentRef == null) || (psiParentRef.getName() == null))
                return null;

            // The class itself is not declared yet when Ruby searches for its parent.
            List<String> names = getPossibleNames(currentClass.getParent(), psiParentRef.getName());
            names.remove(getQualifiedName(currentClass));

            currentClass = findControllerClass(app, names);
            if (currentClass == null)
                return null;
        }

        return null;
    }


    /**
     * Returns full names a class or a module can have. Ruby searches for a short name in all enclosing modules
     * before the top level, ex. "Base" inside of "module Admin" is "Admin::Base" or "Base".
     *
     * @param place Element where the name is used.
     * @param name Name as it is written in the code.
     */
    @NotNull
    private static List<String> getPossibleNames(@Nullable PsiElement place, @NotNull String name) {
        List<String> result = new ArrayList<>();
        if (name.startsWith("::")) {
            result.add(name.substring(2));
            return result;
        }

        for (PsiElement element = place; element != null && !(element instanceof PsiFile); element = element.getParent())
            if (element instanceof RClass || element instanceof RModule)
                result.add(getQualifiedName((RElementWithFQN) element) + "::" + name);

        result.add(name);
        return result;
    }


    /**
     * Performs search of specified class or module in IDE indexes. Several applications in a project
     * can have classes with the same name, so the application itself and its gems are checked before
     * the rest of the project.
     *
     * @param qualifiedName Full name of specified class or module controller
     *                      (with parent modules, ex. Devise::SessionsController)
     * @param module Module of the Rails application.
     * @return RClass object, RModule object or null.
     */
    @Nullable
    public static RContainer findClassOrModule(@NotNull String qualifiedName,
                                               @NotNull Module module) {
        return findClassOrModule(List.of(qualifiedName), module);
    }


    @Nullable
    private static RContainer findClassOrModule(@NotNull List<String> names, @NotNull Module module) {
        // The scope with libraries has only source directories, which are usually not set in Rails modules.
        GlobalSearchScope moduleScope = module.getModuleContentWithDependenciesScope()
                .union(module.getModuleWithDependenciesAndLibrariesScope(true));

        for (GlobalSearchScope scope : List.of(moduleScope, GlobalSearchScope.allScope(module.getProject())))
            for (String name : names) {
                RContainer result = findClassOrModule(name, module.getProject(), scope);
                if (result != null)
                    return result;
            }

        return null;
    }


    @Nullable
    private static RContainer findClassOrModule(String qualifiedName, Project project, GlobalSearchScope scope) {
        // Search should be performed using only class name, without modules.
        // For example, if we have Devise::SessionsController, we should search
        // for only 'SessionsController'
        String className = qualifiedName.substring(qualifiedName.lastIndexOf(':') + 1);
        // The name is not finished yet, ex. "Devise::".
        if (className.isEmpty())
            return null;

        Collection<RElementWithFQN> items = findClassesAndModules(className, project, scope);

        for (RElementWithFQN item: items) {
            String name = getQualifiedName(item);

            // Perform case insensitive comparison to avoid mess with acronyms. The index also has constants,
            // ex. "Trackable = Module.new", they are not classes or modules for the IDE.
            if (qualifiedName.equalsIgnoreCase(name) && item instanceof RContainer container)
                return container;
        }

        return null;
    }


    /**
     * Returns full name of a class or a module, including the modules it is declared in. Note that
     * RElementWithFQN.getFQN() returns the name as it is written in the declaration.
     *
     * @param element Class or module.
     * @return Full name, ex. "Devise::SessionsController"
     */
    @NotNull
    public static String getQualifiedName(@NotNull RElementWithFQN element) {
        return element.getFQNWithNesting().getFullPath();
    }


    /**
     * Finds specified ruby class or module in IDE index.
     *
     * @param name Name of class or module to search for. This should be a name
     *             without any modules, so to find `Devise::SessionsController`, we should pass
     *             only "SessionsController".
     * @param project Current project.
     * @param scope Place to search in.
     * @return Collection of PSI elements which match specified name.
     */
    @NotNull
    private static Collection<RElementWithFQN> findClassesAndModules(String name, Project project,
                                                                     GlobalSearchScope scope) {
        return StubIndex.getElements(RubyClassModuleNameIndex.KEY,
                name, project, scope, RElementWithFQN.class);
    }


    /**
     * Finds an element in background and opens it in the editor. Does nothing while the project is
     * being indexed, as the element cannot be found at that time.
     *
     * @param project Current project.
     * @param requestFocus True if the editor should be focused.
     * @param finder Returns an element to open or null. It is called in a read action and can be
     *               called several times.
     */
    public static void navigateInBackground(@NotNull Project project, boolean requestFocus,
                                            @NotNull Supplier<? extends PsiElement> finder) {
        ReadAction.nonBlocking(() -> {
                    PsiElement element = DumbService.isDumb(project) ? null : finder.get();
                    PsiFile file = element == null ? null : element.getContainingFile();
                    if (file == null || file.getVirtualFile() == null)
                        return null;

                    return new OpenFileDescriptor(project, file.getVirtualFile(), element.getTextOffset());
                })
                .expireWith(RoutesView.getInstance(project))
                .finishOnUiThread(ModalityState.defaultModalityState(), descriptor -> {
                    if (descriptor != null)
                        descriptor.navigate(requestFocus);
                })
                .submit(AppExecutorUtil.getAppExecutorService());
    }


    /**
     * Returns the class name of a controller, taking into account acronyms declared in the application,
     * ex. "HTMLPagesController" for "html_pages". Should be called in background, as it reads Ruby code.
     *
     * @param shortName Name of the controller as it's written in routes, ex. "admin/users".
     * @param module Module of the Rails application.
     */
    @RequiresBackgroundThread
    @RequiresReadLock
    public static String getControllerClassName(@NotNull String shortName, @NotNull Module module) {
        return NamingConventions.toCamelCase(shortName + "_controller", module);
    }


    /**
     * Returns the class name of a controller by common rules. Doesn't read any code.
     */
    public static String getControllerClassNameByShortName(String shortName) {
        return StringUtil.join(getControllerClassPathByShortName(shortName), "::");
    }


    static String[] getControllerClassPathByShortName(String shortName) {
        // Process namespaces
        String[] classPath = (shortName + "_controller").split("/");
        for(int i = 0; i < classPath.length; i++)
            classPath[i] = NamingConventions.toCamelCase(classPath[i]);

        return classPath;
    }


    /**
     * Filter that selects only 'include Module::Name' expressions.
     */
    private final static PsiElementFilter INCLUDE_MODULE_FILTER = psiElement ->
            (psiElement instanceof RCall) &&
            ((RCall)psiElement).getCommand().equals("include");


    /**
     * Performs search in all modules that are included in specified class. So
     * if ruby-class contains explicit includes:
     *
     *     include Admin::MyModule
     *     include Concerns::Logging
     *
     * the specified methodName will be searched in both modules, starting from the last one.
     *
     * @param app Rails app.
     * @param ctrlClass Class to look for modules.
     * @param methodName Method name to search within modules of specified ruby
     *                   class
     * @return First method which name matches methodName or null
     */
    @Nullable
    private static RMethod findMethodInClassModules(RailsApp app, RClass ctrlClass, String methodName) {
        PsiElement[] elements = PsiTreeUtil.collectElements(ctrlClass,
                INCLUDE_MODULE_FILTER);

        // Iterate from the end of the list as next included module can override
        // same-named methods of previously included module.
        int i = elements.length;
        while (--i >= 0) {
            RCall includeMethodCall = (RCall)elements[i];

            // Unlike separate calls, the first module in the list of arguments has a priority.
            for (RPsiElement moduleNameArg : includeMethodCall.getArguments()) {
                RContainer cont = findClassOrModule(getPossibleNames(ctrlClass, moduleNameArg.getText()),
                        app.getModule());

                RMethod method = cont instanceof RModule ?
                        RubyPsiUtil.getMethodWithPossibleZeroArgsByName(cont, methodName) : null;
                if (method != null)
                    return method;
            }
        }

        return null;
    }
}
