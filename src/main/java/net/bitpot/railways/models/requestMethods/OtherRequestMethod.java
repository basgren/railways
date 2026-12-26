package net.bitpot.railways.models.requestMethods;

import net.bitpot.railways.gui.RailwaysIcons;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;

/**
 * Request method that is rarely used in routes, ex. HEAD or OPTIONS. All such methods share the
 * same icon.
 *
 * @param name Name of the method.
 */
public record OtherRequestMethod(@NotNull String name) implements RequestMethod {
    @Override
    public Icon getIcon() {
        return RailwaysIcons.HTTP_METHOD_OTHER;
    }


    @NotNull
    @Override
    public String getName() {
        return name;
    }
}
