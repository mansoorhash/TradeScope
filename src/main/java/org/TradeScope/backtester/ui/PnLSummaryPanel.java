package org.TradeScope.backtester.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PnLSummaryPanel extends JPanel {

    private static final Color PROFIT_COLOR = new Color(22, 135, 82);
    private static final Color LOSS_COLOR = new Color(200, 55, 55);

    private final List<JLabel> chartLabels = new ArrayList<>();
    private final JLabel totalLabel = new JLabel();

    public PnLSummaryPanel(int chartCount) {
        setLayout(new FlowLayout(FlowLayout.LEFT, 20, 9));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(190, 195, 202)),
            BorderFactory.createEmptyBorder(0, 8, 0, 8)
        ));
        setChartCount(chartCount);
        updateTotal(0);
    }

    public void setChartCount(int chartCount) {
        removeAll();
        chartLabels.clear();

        JLabel heading = new JLabel("P&L");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD));
        add(heading);

        for (int i = 0; i < chartCount; i++) {
            JLabel label = new JLabel("Chart " + (i + 1) + ": $0.00");
            chartLabels.add(label);
            add(label);
        }

        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD));
        add(totalLabel);
        revalidate();
        repaint();
    }

    public void setChartPnL(int chartIndex, double pnl) {
        if (chartIndex < 0 || chartIndex >= chartLabels.size()) {
            return;
        }

        JLabel label = chartLabels.get(chartIndex);
        label.setText("Chart " + (chartIndex + 1) + ": " + formatMoney(pnl));
        label.setForeground(pnlColor(pnl));
    }

    public void updateTotal(double totalPnl) {
        totalLabel.setText("Total: " + formatMoney(totalPnl));
        totalLabel.setForeground(pnlColor(totalPnl));
    }

    private Color pnlColor(double pnl) {
        if (pnl > 0.000001) {
            return PROFIT_COLOR;
        }
        if (pnl < -0.000001) {
            return LOSS_COLOR;
        }
        return Color.DARK_GRAY;
    }

    private String formatMoney(double amount) {
        String sign = amount < 0 ? "-$" : "$";
        return sign + String.format(Locale.US, "%,.2f", Math.abs(amount));
    }
}
