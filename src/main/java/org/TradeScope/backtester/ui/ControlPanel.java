package org.TradeScope.backtester.ui;

import org.TradeScope.backtester.models.TradeType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.List;

public final class ControlPanel extends JPanel {

    private static final double STARTING_ACCOUNT_VALUE = 100_000.0;

    private final String selectedStock;
    private final JComboBox<Integer> chartCount = new JComboBox<>(new Integer[]{1, 2, 4, 6});
    private final JButton fillMissing = new JButton("Fill Missing");
    private final JButton generateData = new JButton("Generate Data");
    private final JButton run = new JButton("Run Backtest");
    private final JButton stop = new JButton("Stop Backtest");
    private final TradeTicketPanel tradeTicket = new TradeTicketPanel();
    private final PositionsPanel positions = new PositionsPanel();

    private boolean fillMissingAvailable;
    private boolean chartSettingsEnabled = true;

    public ControlPanel(String selectedStock) {
        this.selectedStock = selectedStock;
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        chartCount.setSelectedItem(1);
        fillMissing.setEnabled(false);
        stop.setEnabled(false);

        GridBagConstraints gbc = baseConstraints();
        add(new JLabel("Selected stock: " + selectedStock), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(5, 0, 4, 0);
        add(new JLabel("Number of charts:"), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 6, 0);
        add(chartCount, gbc);

        JPanel playbackControls = new JPanel(new GridLayout(2, 2, 5, 5));
        playbackControls.add(generateData);
        playbackControls.add(fillMissing);
        playbackControls.add(run);
        playbackControls.add(stop);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 12, 0);
        add(playbackControls, gbc);

        gbc.gridy++;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 10, 0);
        add(tradeTicket, gbc);

        gbc.gridy++;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        add(positions, gbc);

        tradeTicket.setChartCount(1);
        tradeTicket.setAvailableBuyingPower(STARTING_ACCOUNT_VALUE);
    }

    private GridBagConstraints baseConstraints() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(0, 0, 8, 0);
        return gbc;
    }

    public void setTradeChartCount(int count) { tradeTicket.setChartCount(count); }
    public void setPositions(List<PositionView> views) { positions.setPositions(views); }
    public void setAvailableBuyingPower(double amount) { tradeTicket.setAvailableBuyingPower(amount); }
    public void setTradeMarketPrice(int chartIndex, double price) { tradeTicket.setMarketPrice(chartIndex, price); }
    public void clearTradeMarketPrices() { tradeTicket.clearMarketPrices(); }

    public TradeType getTradeType(int chartIndex) { return tradeTicket.getTradeType(chartIndex); }
    public int getTradeQuantity(int chartIndex) { return tradeTicket.getQuantity(chartIndex); }
    public int getTradeLeverage(int chartIndex) { return tradeTicket.getLeverage(chartIndex); }
    public double getStopLossPercent(int chartIndex) { return tradeTicket.getStopLossPercent(chartIndex); }
    public double getTakeProfitPercent(int chartIndex) { return tradeTicket.getTakeProfitPercent(chartIndex); }

    public void addBuyListener(ActionListener listener) { tradeTicket.addBuyListener(listener); }
    public void addPositionSellListener(ActionListener listener) { positions.addSellListener(listener); }
    public void addPositionFlipListener(ActionListener listener) { positions.addFlipListener(listener); }
    public void addRunListener(ActionListener listener) { run.addActionListener(listener); }
    public void addChartCountListener(ActionListener listener) { chartCount.addActionListener(listener); }
    public void addFillMissingListener(ActionListener listener) { fillMissing.addActionListener(listener); }
    public void addGenerateDataListener(ActionListener listener) { generateData.addActionListener(listener); }
    public void addStopListener(ActionListener listener) { stop.addActionListener(listener); }

    public void setStopButtonEnabled(boolean enabled) { stop.setEnabled(enabled); }
    public void setRunButtonEnabled(boolean enabled) { run.setEnabled(enabled); }

    public void setFillMissingEnabled(boolean enabled) {
        fillMissingAvailable = enabled;
        fillMissing.setEnabled(chartSettingsEnabled && fillMissingAvailable);
    }

    public void setChartSettingsEnabled(boolean enabled) {
        chartSettingsEnabled = enabled;
        chartCount.setEnabled(enabled);
        generateData.setEnabled(enabled);
        fillMissing.setEnabled(enabled && fillMissingAvailable);
    }

    public int getChartCount() {
        Integer count = (Integer) chartCount.getSelectedItem();
        return count == null ? 1 : count;
    }

    public String getSelectedStock() { return selectedStock; }
}
