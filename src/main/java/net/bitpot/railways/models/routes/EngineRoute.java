package net.bitpot.railways.models.routes;

import com.intellij.openapi.module.Module;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import net.bitpot.railways.utils.RailwaysPsiUtils;

import javax.swing.*;

public class EngineRoute extends Route {

    private final String engineClass;

    public EngineRoute(Module myModule, RequestMethod requestMethod,
                       String routePath, String routeName, String engineClass) {
        super(myModule, requestMethod, routePath, routeName);

        this.engineClass = engineClass;
    }


    @Override
    public String getQualifiedActionTitle() {
        return engineClass;
    }


    @Override
    public Icon getActionIcon() {
        return RailwaysIcons.NODE_MOUNTED_ENGINE;
    }


    @Override
    public boolean canNavigate() {
        return true;
    }


    @Override
    public void navigate(boolean requestFocus) {
        RailwaysPsiUtils.navigateInBackground(getModule().getProject(), requestFocus,
                () -> RailwaysPsiUtils.findClassOrModule(engineClass, getModule()));
    }
}
