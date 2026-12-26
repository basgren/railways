package net.bitpot.railways.models;

import net.bitpot.railways.models.requestMethods.OtherRequestMethod;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Class that contains all parameters of routes filtration. It's shared by all views of routes.
 */
public class RoutesFilter {

    // Request method in the beginning of the filter text, ex. "GET /books"
    private static final Pattern METHOD_PREFIX = Pattern.compile(
            "^(GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS|TRACE|CONNECT|LINK|UNLINK|ANY)\\s+(.*)$",
            Pattern.CASE_INSENSITIVE);

    private final List<Runnable> listeners = new ArrayList<>();

    private String filterText = "";

    // Filter text is divided into these parts. If there is a method in the text, it overrides
    // selected methods.
    @Nullable private RequestMethod methodPrefix = null;
    @NotNull private String searchText = "";
    @NotNull private Pattern searchPattern = buildPattern("");

    // Empty set means any method.
    @NotNull private Set<RequestMethod> methods = Set.of();
    private boolean mountedRoutesVisible = true;


    private static Pattern buildPattern(String text) {
        // Escape regex special chars except "*"
        text = text.replaceAll("[\\\\.\\[\\]{}()+\\-?^$|]", "\\\\$0");
        String regex = text.replace("*", ".*?");
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }


    /**
     * Adds a listener which is called after every change of the filter.
     */
    public void addListener(@NotNull Runnable listener) {
        listeners.add(listener);
    }


    private void notifyListeners() {
        for (Runnable listener : listeners)
            listener.run();
    }


    /**
     * Returns the text exactly as it was typed by a user.
     */
    @NotNull
    public String getFilterText() {
        return filterText;
    }


    public void setFilterText(@NotNull String text) {
        if (updateFilterText(text))
            notifyListeners();
    }


    private boolean updateFilterText(@NotNull String text) {
        if (filterText.equals(text))
            return false;

        filterText = text;

        Matcher matcher = METHOD_PREFIX.matcher(text);
        if (matcher.matches()) {
            String name = matcher.group(1).toUpperCase(Locale.ROOT);
            methodPrefix = name.equals("ANY") ? RequestMethods.ANY : RequestMethods.get(name);
            text = matcher.group(2);
        } else
            methodPrefix = null;

        searchText = text.toLowerCase(Locale.ROOT);
        searchPattern = buildPattern(searchText);
        return true;
    }


    /**
     * Returns the text to search for in lower case, without a request method.
     */
    @NotNull
    public String getSearchText() {
        return searchText;
    }


    @NotNull
    public Set<RequestMethod> getMethods() {
        return methods;
    }


    /**
     * Sets request methods of the routes to be shown.
     *
     * @param methods Request methods. Empty set means any method, RequestMethods.OTHER means all
     *                methods that are not listed in RequestMethods.
     */
    public void setMethods(@NotNull Set<RequestMethod> methods) {
        if (this.methods.equals(methods))
            return;

        this.methods = Set.copyOf(methods);
        notifyListeners();
    }


    public boolean isMountedRoutesVisible() {
        return mountedRoutesVisible;
    }


    public void setMountedRoutesVisible(boolean value) {
        if (mountedRoutesVisible != value) {
            mountedRoutesVisible = value;
            notifyListeners();
        }
    }


    /**
     * Returns true if a user searches for routes by a text or by a request method. Hidden routes of
     * mounted engines are not taken into account.
     */
    public boolean isActive() {
        return !filterText.isEmpty() || !methods.isEmpty();
    }


    /**
     * Resets the text and the request methods.
     */
    public void clear() {
        if (!isActive())
            return;

        updateFilterText("");
        methods = Set.of();
        notifyListeners();
    }


    /**
     * Returns false if the route is hidden together with other routes of mounted engines.
     */
    public boolean isShown(@NotNull Route route) {
        return mountedRoutesVisible || route.getParentEngine() == null;
    }


    /**
     * Checks whether specified route matches current filter.
     *
     * @param route Route to be matched against current filter.
     * @return True if route matches filter, false otherwise.
     */
    public boolean match(@NotNull Route route) {
        return isShown(route) && matchSearch(route);
    }


    /**
     * The same as match(), but hidden routes of mounted engines are found too.
     */
    boolean matchSearch(@NotNull Route route) {
        return matchMethod(route.getRequestMethod()) &&
                (searchPattern.matcher(route.getShortPath()).find() ||
                        searchPattern.matcher(route.getActionTitle()).find() ||
                        searchPattern.matcher(route.getRouteName()).find());
    }


    private boolean matchMethod(RequestMethod method) {
        if (methodPrefix != null)
            return methodPrefix.equals(method);

        return methods.isEmpty() || methods.contains(method) ||
                (method instanceof OtherRequestMethod && methods.contains(RequestMethods.OTHER));
    }


    public String findMatchedString(String text) {
        Matcher matcher = searchPattern.matcher(text);
        return matcher.find() ? matcher.group() : "";
    }

}
