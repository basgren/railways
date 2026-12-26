package net.bitpot.railways.gui;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.LayeredIcon;
import icons.RubyIcons;

import javax.swing.*;

/**
 * Class contains all plugin icons.
 */
public class RailwaysIcons {
    private static final String PLUGIN_ICONS_PATH = "/net/bitpot/railways/icons/";

    private static Icon pluginIcon(String name) {
        return IconLoader.getIcon(PLUGIN_ICONS_PATH + name, RailwaysIcons.class);
    }

    public static final Icon HTTP_METHOD_ANY = pluginIcon("method_any.svg");
    public static final Icon HTTP_METHOD_GET = pluginIcon("method_get.svg");
    public static final Icon HTTP_METHOD_POST = pluginIcon("method_post.svg");
    public static final Icon HTTP_METHOD_PUT = pluginIcon("method_put.svg");
    public static final Icon HTTP_METHOD_PATCH = pluginIcon("method_patch.svg");
    public static final Icon HTTP_METHOD_DELETE = pluginIcon("method_delete.svg");
    public static final Icon HTTP_METHOD_OTHER = pluginIcon("method_other.svg");
    public static final Icon RAKE = RubyIcons.Rake.Rake_runConfiguration;

    // Icons for table items
    public static final Icon NODE_CONTROLLER = AllIcons.Nodes.Class;
    public static final Icon NODE_ERROR = AllIcons.General.Error;
    public static final Icon NODE_INLINE_HANDLER = AllIcons.Nodes.Lambda;
    public static final Icon NODE_METHOD = AllIcons.Nodes.Method;
    public static final Icon NODE_MOUNTED_ENGINE = AllIcons.Nodes.Plugin;
    public static final Icon NODE_REDIRECT = pluginIcon("redirect.png");
    public static final Icon NODE_ROUTE_ACTION = RubyIcons.Rails.ProjectView.Action_method;
    public static final Icon NODE_UNKNOWN = pluginIcon("unknown.png");
    
    public static final Icon UPDATE = AllIcons.Actions.Refresh;
    public static final Icon SUSPEND = AllIcons.Actions.Suspend;

    // The same icon as mounted engines have in the list of routes, but crossed out. Is referenced in plugin.xml
    @SuppressWarnings("unused")
    public static final Icon HIDE_MOUNTED_ROUTES = new LayeredIcon(NODE_MOUNTED_ENGINE, pluginIcon("disabledSlash.svg"));
}
