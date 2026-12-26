package net.bitpot.railways.parser.route;

import com.intellij.ui.SimpleTextAttributes;
import net.bitpot.railways.gui.RailwaysColors;
import org.jetbrains.annotations.NotNull;


public class RoutePathChunk extends TextChunk {
    public final static int PLAIN = 0;
    public final static int PARAMETER = 1;
    public final static int OPTIONAL = 2;


    public RoutePathChunk(@NotNull String text, int chunkType, int offsetAbs) {
        super(text, chunkType, offsetAbs);
    }

    @Override
    public SimpleTextAttributes getTextAttrs() {
        return switch (getType()) {
            case RoutePathChunk.PARAMETER -> RailwaysColors.getParameterAttributes(isHighlighted());
            case RoutePathChunk.OPTIONAL -> RailwaysColors.getOptionalAttributes(isHighlighted());
            default -> RailwaysColors.getRegularAttributes(isHighlighted());
        };
    }
}