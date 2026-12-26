package net.bitpot.railways.gui;

import com.intellij.openapi.util.NlsSafe;
import com.intellij.ui.HyperlinkLabel;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.util.ui.JBUI;
import net.bitpot.railways.models.RailsActionInfo;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.parser.route.RoutePathParser;
import net.bitpot.railways.parser.route.TextChunk;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shows details of the selected route: its path, position in routes.rb, action and name.
 */
public class RouteDetailsPanel extends JPanel {

    private static final int LINE_HEIGHT = 24;
    private static final int ICON_TEXT_GAP = 6;
    private static final int ICON_WIDTH = 16;
    private static final int ORDER_GAP = 8;

    private final SimpleColoredComponent pathLabel = createLabel();
    private final SimpleColoredComponent orderLabel = createLabel();
    // Only one of them has a text, depending on whether the action can be opened.
    private final HyperlinkLabel actionLink = new HyperlinkLabel();
    private final SimpleColoredComponent actionLabel = createLabel();
    private final SimpleColoredComponent nameLabel = createLabel();

    private final Map<JComponent, JComponent> lines = new HashMap<>();

    // Is null if there is no single selected route.
    @Nullable private Route route;


    public RouteDetailsPanel() {
        super(new GridBagLayout());

        setBorder(JBUI.Borders.empty(8, 12));
        setOpaque(false);

        actionLink.setIconTextGap(JBUI.scale(ICON_TEXT_GAP));
        actionLink.addHyperlinkListener(e -> {
            if (route != null)
                route.navigate(false);
        });

        addLine(createPathPanel(), 0);
        addLine(actionLink, 1);
        addLine(actionLabel, 2);
        addLine(nameLabel, 3);

        // Keeps the lines on top.
        add(Box.createGlue(), new GridBagConstraints(0, 4, 1, 1, 1, 1, GridBagConstraints.NORTH,
                GridBagConstraints.BOTH, JBUI.emptyInsets(), 0, 0));

        showRoutes(List.of(), 0);
    }


    private static SimpleColoredComponent createLabel() {
        SimpleColoredComponent label = new SimpleColoredComponent();
        label.setOpaque(false);
        label.setIpad(JBUI.emptyInsets());
        label.setMyBorder(null);
        label.setIconTextGap(JBUI.scale(ICON_TEXT_GAP));
        return label;
    }


    /**
     * Puts the order right after the path. If there is not enough space, only the path is cut.
     */
    private JPanel createPathPanel() {
        orderLabel.setToolTipText(RouteColumns.ORDER_TOOLTIP);
        orderLabel.setIpad(JBUI.insetsLeft(ORDER_GAP));

        JPanel panel = new JPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                Dimension path = pathLabel.getPreferredSize();
                Dimension order = orderLabel.getPreferredSize();
                return new Dimension(path.width + order.width, Math.max(path.height, order.height));
            }

            @Override
            public void doLayout() {
                int orderWidth = orderLabel.getPreferredSize().width;
                int pathWidth = Math.max(0, Math.min(pathLabel.getPreferredSize().width, getWidth() - orderWidth));

                pathLabel.setBounds(0, 0, pathWidth, getHeight());
                orderLabel.setBounds(pathWidth, 0, orderWidth, getHeight());
            }
        };
        panel.setOpaque(false);
        panel.add(pathLabel);
        panel.add(orderLabel);
        return panel;
    }


    private void addLine(JComponent label, int row) {
        // The height doesn't depend on the content, so the panel doesn't jump when another route is selected.
        JPanel line = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(super.getPreferredSize().width,
                        Math.max(JBUI.scale(LINE_HEIGHT), super.getPreferredSize().height));
            }

            @Override
            public Dimension getMinimumSize() {
                return new Dimension(0, getPreferredSize().height);
            }
        };
        line.setOpaque(false);
        line.add(label, BorderLayout.CENTER);
        lines.put(label, line);

        add(line, new GridBagConstraints(0, row, 1, 1, 1, 0, GridBagConstraints.NORTHWEST,
                GridBagConstraints.HORIZONTAL, JBUI.emptyInsets(), 0, 0));
    }


    /**
     * Shows information about selected routes.
     *
     * @param order Position in the list of all routes starting from 1 if a single route is selected.
     */
    public void showRoutes(@NotNull List<Route> routes, int order) {
        clear();

        if (routes.size() == 1)
            showRoute(routes.get(0), order);
        else
            pathLabel.append(routes.isEmpty() ? "No route selected" : routes.size() + " routes selected",
                    SimpleTextAttributes.GRAYED_ATTRIBUTES);

        update();
    }


    /**
     * Shows information about a group of routes with the same beginning of a path.
     */
    public void showGroup(@NotNull String path, int routeCount) {
        clear();

        appendPath(path);
        nameLabel.append(RouteTextPainter.formatRouteCount(routeCount),
                SimpleTextAttributes.GRAYED_ATTRIBUTES);

        update();
    }


    private void clear() {
        route = null;

        pathLabel.clear();
        pathLabel.setToolTipText(null);
        orderLabel.clear();
        orderLabel.setVisible(false);
        nameLabel.clear();
        nameLabel.setIpad(JBUI.emptyInsets());

        actionLink.setHyperlinkText("");
        actionLabel.clear();
        showActionAsLink(false);
    }


    private void showRoute(Route route, int order) {
        this.route = route;

        pathLabel.setIcon(route.getRequestMethod().getIcon());
        pathLabel.append(route.getRequestMethod().getName().toUpperCase(Locale.ROOT) + " ",
                SimpleTextAttributes.REGULAR_ATTRIBUTES);
        appendPath(route.getShortPath());

        if (order > 0) {
            orderLabel.append("#" + order, SimpleTextAttributes.GRAYED_ATTRIBUTES);
            orderLabel.setVisible(true);
        }

        String action = route.getQualifiedActionTitle();
        showActionAsLink(route.canNavigate());
        if (route.canNavigate()) {
            actionLink.setHyperlinkText(action);
            actionLink.setIcon(route.getActionIcon());
            actionLink.setToolTipText(getActionTooltip(route));
        } else {
            actionLabel.setIcon(route.getActionIcon());
            actionLabel.append(action, SimpleTextAttributes.REGULAR_ATTRIBUTES);
            actionLabel.setToolTipText(getActionTooltip(route));
        }

        // Is aligned with the text of other lines.
        nameLabel.setIpad(JBUI.insetsLeft(ICON_WIDTH + ICON_TEXT_GAP));
        if (route.getRouteName().isEmpty())
            nameLabel.append("No name", SimpleTextAttributes.GRAYED_ATTRIBUTES);
        else {
            nameLabel.append("Name: ", SimpleTextAttributes.GRAYED_ATTRIBUTES);
            nameLabel.append(route.getRouteName(), SimpleTextAttributes.REGULAR_ATTRIBUTES);
        }
    }


    private void showActionAsLink(boolean isLink) {
        lines.get(actionLink).setVisible(isLink);
        lines.get(actionLabel).setVisible(!isLink);
    }


    private void appendPath(@NotNull @NlsSafe String path) {
        for (TextChunk chunk : RoutePathParser.getInstance().parse(path))
            pathLabel.append(chunk.getText(), chunk.getTextAttrs());

        pathLabel.setToolTipText(path);
    }


    private static String getActionTooltip(Route route) {
        if (!(route instanceof SimpleRoute simpleRoute))
            return route.getQualifiedActionTitle();

        RailsActionInfo action = simpleRoute.getActionInfo();
        if (action.getPsiMethod() != null)
            return "Go to action declaration";

        return action.getPsiClass() != null ? "Go to controller declaration" : "Cannot find controller declaration";
    }


    private void update() {
        revalidate();
        repaint();
    }
}
