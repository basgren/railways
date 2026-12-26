package net.bitpot.railways.navigation;

import com.intellij.ide.util.gotoByName.FilteringGotoByModel;
import com.intellij.navigation.NavigationItem;
import com.intellij.openapi.project.Project;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.requestMethods.OtherRequestMethod;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


public class GotoRouteMethodModel extends FilteringGotoByModel<RequestMethod> {

    public GotoRouteMethodModel(Project project) {
        super(project, ChooseByRouteRegistry.getInstance(project).getRouteContributors());
    }


    @Nullable
    @Override
    protected RequestMethod filterValueFor(NavigationItem item) {
        if (!(item instanceof Route route))
            return null;

        // All rare methods are represented by a single item in the filter.
        RequestMethod method = route.getRequestMethod();
        return method instanceof OtherRequestMethod ? RequestMethods.OTHER : method;
    }


    @Override
    public String getPromptText() {
        return "Enter URL part";
    }


    @NotNull
    @Override
    public String getNotInMessage() {
        return "No matches found";
    }


    @NotNull
    @Override
    public String getNotFoundMessage() {
        return "No matches found";
    }


    @Nullable
    @Override
    public String getCheckBoxName() {
        return null;
    }


    @Override
    public boolean loadInitialCheckBoxState() {
        return false;
    }


    @Override
    public void saveInitialCheckBoxState(boolean state) {
        // Do nothing
    }


    @NotNull
    @Override
    public String[] getSeparators() {
        return new String[0];
    }


    @Nullable
    @Override
    public String getFullName(@NotNull Object element) {
        return ((Route) element).getPath();
    }


    @Override
    public boolean willOpenEditor() {
        return true;
    }
}