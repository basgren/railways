package net.bitpot.railways.models.routes;

import com.intellij.openapi.module.Module;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

/**
 * Route which is handled by a proc or a lambda declared right in the routes file.
 */
public class InlineHandlerRoute extends Route {

    private final String title;


    public InlineHandlerRoute(@Nullable Module module, RequestMethod requestMethod,
                              String routePath, String routeName, String title) {
        super(module, requestMethod, routePath, routeName);

        this.title = title;
    }


    @Override
    public String getQualifiedActionTitle() {
        return title;
    }


    @Override
    public Icon getActionIcon() {
        return RailwaysIcons.NODE_INLINE_HANDLER;
    }
}
