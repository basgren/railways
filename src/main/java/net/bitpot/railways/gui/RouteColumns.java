package net.bitpot.railways.gui;

import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides which columns are shown and how wide they are, depending on the available width.
 */
final class RouteColumns {

    /**
     * Columns in the order they are shown. The order matches indexes of columns in table models.
     */
    enum Column {
        PATH("Path"), ACTION("Action"), NAME("Name"), ORDER("#");

        final String title;

        Column(String title) {
            this.title = title;
        }
    }

    static final String ORDER_TOOLTIP = "Order in routes.rb: the first match wins";

    private static final int MIN_WIDTH_FOR_TWO = 300;
    private static final int MIN_WIDTH_FOR_THREE = 520;

    // A column is hidden later than it's shown, so it doesn't blink while the panel is being resized.
    private static final int HYSTERESIS = 16;

    private static final int ORDER_WIDTH = 44;


    private RouteColumns() {
    }


    /**
     * Returns columns to be shown.
     *
     * @param width Width of the table without scaling.
     * @param current Columns that are shown now.
     * @param enabled Columns that a user wants to see. The path is always shown.
     */
    @NotNull
    static List<Column> visible(int width, @NotNull List<Column> current, @NotNull Set<Column> enabled) {
        List<Column> result = new ArrayList<>(List.of(Column.PATH));

        if (!fits(width, MIN_WIDTH_FOR_TWO, current.size() > 1))
            return result;

        if (enabled.contains(Column.ACTION))
            result.add(Column.ACTION);

        // The name takes the place of the action if the action is switched off.
        if (enabled.contains(Column.NAME) && (!enabled.contains(Column.ACTION) ||
                fits(width, MIN_WIDTH_FOR_THREE, current.contains(Column.NAME))))
            result.add(Column.NAME);

        // It's narrow, so it's not counted.
        if (enabled.contains(Column.ORDER))
            result.add(Column.ORDER);

        return result;
    }


    private static boolean fits(int width, int minWidth, boolean isShown) {
        return width >= (isShown ? minWidth - HYSTERESIS : minWidth);
    }


    /**
     * Divides the width between columns.
     *
     * @param width Width of the table.
     * @param saved Shares of all columns except the order, or null to use default ones.
     */
    static int[] widths(@NotNull List<Column> columns, int width, @Nullable double[] saved) {
        int[] result = new int[columns.size()];
        int flexibleCount = getFlexibleCount(columns);
        int flexibleWidth = width;

        if (flexibleCount < columns.size()) {
            result[flexibleCount] = JBUI.scale(ORDER_WIDTH);
            flexibleWidth -= result[flexibleCount];
        }

        double[] shares = saved != null && saved.length == flexibleCount ? saved : getDefaultShares(columns);
        int remaining = flexibleWidth;
        for (int i = 0; i < flexibleCount - 1; i++) {
            result[i] = (int) Math.round(flexibleWidth * shares[i]);
            remaining -= result[i];
        }
        result[flexibleCount - 1] = remaining;

        return result;
    }


    // The order has a fixed width and is always the last one.
    private static int getFlexibleCount(List<Column> columns) {
        return columns.contains(Column.ORDER) ? columns.size() - 1 : columns.size();
    }


    private static double[] getDefaultShares(List<Column> columns) {
        boolean hasName = columns.contains(Column.NAME);

        if (columns.contains(Column.ACTION)) {
            if (hasName)
                return new double[]{0.42, 0.34, 0.24};

            return columns.contains(Column.ORDER) ? new double[]{0.555, 0.445} : new double[]{0.56, 0.44};
        }

        return hasName ? new double[]{0.6, 0.4} : new double[]{1};
    }


    /**
     * Returns a key to store widths of columns that are shown together.
     */
    @NotNull
    static String getKey(@NotNull List<Column> columns) {
        return columns.stream().map(Column::name).collect(Collectors.joining(","));
    }


    @NotNull
    static String formatShares(@NotNull List<Column> columns, int[] widths) {
        int count = getFlexibleCount(columns);
        double total = Arrays.stream(widths, 0, count).sum();

        return Arrays.stream(widths, 0, count)
                .mapToObj(width -> String.format(Locale.ROOT, "%.4f", width / total))
                .collect(Collectors.joining(","));
    }


    /**
     * Returns shares of columns or null if the text is wrong.
     */
    @Nullable
    static double[] parseShares(@Nullable String text) {
        if (text == null || text.isEmpty())
            return null;

        try {
            double[] result = Arrays.stream(text.split(",")).mapToDouble(Double::parseDouble).toArray();
            boolean isValid = Arrays.stream(result).allMatch(share -> share > 0 && share <= 1) &&
                    Math.abs(Arrays.stream(result).sum() - 1) < 0.01;

            return isValid ? result : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
