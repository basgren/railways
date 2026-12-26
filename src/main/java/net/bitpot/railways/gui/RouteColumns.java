package net.bitpot.railways.gui;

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
        PATH("Path"), ACTION("Action"), NAME("Name");

        final String title;

        Column(String title) {
            this.title = title;
        }
    }

    private static final int MIN_WIDTH_FOR_TWO = 300;
    private static final int MIN_WIDTH_FOR_THREE = 520;

    // A column is hidden later than it's shown, so it doesn't blink while the panel is being resized.
    private static final int HYSTERESIS = 16;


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

        return result;
    }


    private static boolean fits(int width, int minWidth, boolean isShown) {
        return width >= (isShown ? minWidth - HYSTERESIS : minWidth);
    }


    /**
     * Divides the width between columns.
     *
     * @param width Width of the table.
     * @param saved Shares of the columns, or null to use default ones.
     */
    static int[] widths(@NotNull List<Column> columns, int width, @Nullable double[] saved) {
        int[] result = new int[columns.size()];
        int last = columns.size() - 1;

        double[] shares = saved != null && saved.length == columns.size() ? saved : getDefaultShares(columns);
        int remaining = width;
        for (int i = 0; i < last; i++) {
            result[i] = (int) Math.round(width * shares[i]);
            remaining -= result[i];
        }
        result[last] = remaining;

        return result;
    }


    private static double[] getDefaultShares(List<Column> columns) {
        boolean hasName = columns.contains(Column.NAME);

        if (columns.contains(Column.ACTION))
            return hasName ? new double[]{0.42, 0.34, 0.24} : new double[]{0.56, 0.44};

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
        double total = Arrays.stream(widths).sum();

        return Arrays.stream(widths)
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
