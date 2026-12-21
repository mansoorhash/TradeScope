package org.TradeScope.stockSelector;

import org.TradeScope.backtester.BacktesterGUI;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

public final class StockSelectorGUI {

    private static final String[] SUPPORTED_STOCKS = {
        "AAPL", "MSFT", "NVDA", "AMZN", "TSLA"
    };

    public StockSelectorGUI() {
        JFrame frame = new JFrame("TradeScope - Stock Selector");
        JComboBox<String> stocks = new JComboBox<>(SUPPORTED_STOCKS);
        JButton continueButton = new JButton("Continue");
        continueButton.addActionListener(event -> {
            new BacktesterGUI((String) stocks.getSelectedItem());
            frame.dispose();
        });

        JPanel content = new JPanel(new GridLayout(0, 1, 0, 6));
        content.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));
        content.add(new JLabel("Select a stock:"));
        content.add(stocks);
        content.add(continueButton);

        frame.add(content, BorderLayout.CENTER);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setPreferredSize(new Dimension(340, 165));
        frame.setResizable(false);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
