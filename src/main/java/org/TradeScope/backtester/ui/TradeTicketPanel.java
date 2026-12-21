package org.TradeScope.backtester.ui;

import org.TradeScope.backtester.models.TradeType;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TradeTicketPanel extends JPanel {

    private static final Integer[] LEVERAGE_VALUES = {2, 3, 5, 10, 15, 20, 25, 30, 50};

    private final JLabel availableBuyingPower = new JLabel();
    private final JTabbedPane tabs = new JTabbedPane();
    private final List<TabControls> controls = new ArrayList<>();
    private ActionListener buyListener;

    public TradeTicketPanel() {
        setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        JLabel heading = new JLabel("Place Trade");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD));
        add(heading, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.EAST;
        availableBuyingPower.setFont(availableBuyingPower.getFont().deriveFont(11f));
        add(availableBuyingPower, gbc);

        tabs.setPreferredSize(new Dimension(260, 290));
        tabs.setMinimumSize(new Dimension(220, 270));
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(4, 0, 0, 0);
        add(tabs, gbc);
    }

    public void setChartCount(int chartCount) {
        tabs.removeAll();
        controls.clear();
        for (int chartIndex = 0; chartIndex < chartCount; chartIndex++) {
            TabControls tab = createTab(chartIndex);
            controls.add(tab);
            tabs.addTab("Chart " + (chartIndex + 1), tab.panel);
        }
    }

    public void setAvailableBuyingPower(double amount) {
        availableBuyingPower.setText(formatMoney(Math.max(0, amount)) + " available");
    }

    public void setMarketPrice(int chartIndex, double marketPrice) {
        if (isInvalidChart(chartIndex)) {
            return;
        }
        controls.get(chartIndex).marketPrice = marketPrice;
        updatePreview(chartIndex);
    }

    public void clearMarketPrices() {
        for (int i = 0; i < controls.size(); i++) {
            controls.get(i).marketPrice = Double.NaN;
            updatePreview(i);
        }
    }

    public void addBuyListener(ActionListener listener) {
        buyListener = listener;
    }

    public TradeType getTradeType(int chartIndex) {
        return (TradeType) controlsAt(chartIndex).tradeType.getSelectedItem();
    }

    public int getQuantity(int chartIndex) {
        Integer quantity = readQuantity(controlsAt(chartIndex));
        return quantity == null ? 0 : quantity;
    }

    public int getLeverage(int chartIndex) {
        TabControls tab = controlsAt(chartIndex);
        TradeType type = (TradeType) tab.tradeType.getSelectedItem();
        return type == null || !type.isLeveraged()
            ? 1
            : selectedLeverage(tab);
    }

    public double getStopLossPercent(int chartIndex) {
        return ((Number) controlsAt(chartIndex).stopLoss.getValue()).doubleValue();
    }

    public double getTakeProfitPercent(int chartIndex) {
        return ((Number) controlsAt(chartIndex).takeProfit.getValue()).doubleValue();
    }

    private TabControls createTab(int chartIndex) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 8, 8, 8));
        JComboBox<TradeType> tradeType = new JComboBox<>(TradeType.values());
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(100, 1, 1_000_000, 1));
        JComboBox<Integer> leverage = new JComboBox<>(LEVERAGE_VALUES);
        leverage.setEnabled(false);
        JSpinner stopLoss = new JSpinner(new SpinnerNumberModel(2.0, 0.1, 100.0, 0.1));
        JSpinner takeProfit = new JSpinner(new SpinnerNumberModel(4.0, 0.1, 100.0, 0.1));
        JLabel totalPrice = new JLabel("Total price: N/A");
        JLabel liquidationPrice = new JLabel("Liquidation: N/A");
        JButton buy = new JButton("Buy Position");

        TabControls tab = new TabControls(
            panel, tradeType, quantity, leverage, stopLoss, takeProfit,
            totalPrice, liquidationPrice
        );
        tradeType.addActionListener(ignored -> {
            TradeType selected = (TradeType) tradeType.getSelectedItem();
            leverage.setEnabled(selected != null && selected.isLeveraged());
            updatePreview(chartIndex);
        });
        quantity.addChangeListener(ignored -> updatePreview(chartIndex));
        installLiveQuantityPreview(quantity, chartIndex);
        leverage.addActionListener(ignored -> updatePreview(chartIndex));
        buy.setActionCommand(Integer.toString(chartIndex));
        buy.addActionListener(event -> {
            if (buyListener != null) {
                buyListener.actionPerformed(event);
            }
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(new JLabel("Position type"), gbc);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 8, 0);
        panel.add(tradeType, gbc);

        gbc.gridy++;
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        gbc.insets = new Insets(0, 0, 4, 5);
        panel.add(new JLabel("Shares"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(new JLabel("Leverage"), gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 9, 5);
        panel.add(quantity, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 9, 0);
        panel.add(leverage, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 4, 5);
        panel.add(new JLabel("Stop loss %"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(new JLabel("Take profit %"), gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 9, 5);
        panel.add(stopLoss, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 9, 0);
        panel.add(takeProfit, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, 3, 0);
        panel.add(totalPrice, gbc);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 9, 0);
        panel.add(liquidationPrice, gbc);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 0, 0);
        panel.add(buy, gbc);
        gbc.gridy++;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        panel.add(new JPanel(), gbc);
        return tab;
    }

    private void updatePreview(int chartIndex) {
        if (isInvalidChart(chartIndex)) {
            return;
        }

        TabControls tab = controls.get(chartIndex);
        Integer shares = readQuantity(tab);
        if (!Double.isFinite(tab.marketPrice) || shares == null) {
            tab.totalPrice.setText("Total price: N/A");
            tab.liquidationPrice.setText(Double.isFinite(tab.marketPrice)
                ? "Liquidation: —"
                : "Liquidation: N/A");
            return;
        }

        TradeType type = (TradeType) tab.tradeType.getSelectedItem();
        int leverage = type != null && type.isLeveraged()
            ? selectedLeverage(tab)
            : 1;
        tab.totalPrice.setText("Total price: " + formatMoney(tab.marketPrice * shares));

        if (type == null || !type.isLeveraged()) {
            tab.liquidationPrice.setText("Liquidation: N/A");
            return;
        }

        double liquidation = type.isShortPosition()
            ? tab.marketPrice * (1.0 + 1.0 / leverage)
            : tab.marketPrice * (1.0 - 1.0 / leverage);
        tab.liquidationPrice.setText("Liquidation: " + formatMoney(liquidation));
    }

    private void installLiveQuantityPreview(JSpinner quantity, int chartIndex) {
        if (!(quantity.getEditor() instanceof JSpinner.DefaultEditor editor)) {
            return;
        }
        editor.getTextField().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }

            private void refresh() {
                SwingUtilities.invokeLater(() -> updatePreview(chartIndex));
            }
        });
    }

    private Integer readQuantity(TabControls tab) {
        if (!(tab.quantity.getEditor() instanceof JSpinner.DefaultEditor editor)) {
            return (Integer) tab.quantity.getValue();
        }
        try {
            int value = Integer.parseInt(
                editor.getTextField().getText().replace(",", "").trim()
            );
            return value > 0 ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private int selectedLeverage(TabControls tab) {
        Integer selected = (Integer) tab.leverage.getSelectedItem();
        return selected == null ? 2 : selected;
    }

    private boolean isInvalidChart(int chartIndex) {
        return chartIndex < 0 || chartIndex >= controls.size();
    }

    private TabControls controlsAt(int chartIndex) {
        if (isInvalidChart(chartIndex)) {
            throw new IllegalArgumentException("Unknown chart index: " + chartIndex);
        }
        return controls.get(chartIndex);
    }

    private String formatMoney(double amount) {
        String sign = amount < 0 ? "-$" : "$";
        return sign + String.format(Locale.US, "%,.2f", Math.abs(amount));
    }

    private static final class TabControls {
        private final JPanel panel;
        private final JComboBox<TradeType> tradeType;
        private final JSpinner quantity;
        private final JComboBox<Integer> leverage;
        private final JSpinner stopLoss;
        private final JSpinner takeProfit;
        private final JLabel totalPrice;
        private final JLabel liquidationPrice;
        private double marketPrice = Double.NaN;

        private TabControls(
            JPanel panel,
            JComboBox<TradeType> tradeType,
            JSpinner quantity,
            JComboBox<Integer> leverage,
            JSpinner stopLoss,
            JSpinner takeProfit,
            JLabel totalPrice,
            JLabel liquidationPrice
        ) {
            this.panel = panel;
            this.tradeType = tradeType;
            this.quantity = quantity;
            this.leverage = leverage;
            this.stopLoss = stopLoss;
            this.takeProfit = takeProfit;
            this.totalPrice = totalPrice;
            this.liquidationPrice = liquidationPrice;
        }
    }
}
