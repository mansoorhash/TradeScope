package org.TradeScope.backtester.ui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.Locale;

public final class PositionsPanel extends JPanel {

    private final JPanel positions = new JPanel();
    private ActionListener sellListener;
    private ActionListener flipListener;

    public PositionsPanel() {
        setLayout(new BorderLayout(0, 4));

        JLabel heading = new JLabel("Positions");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD));
        add(heading, BorderLayout.NORTH);

        positions.setLayout(new BoxLayout(positions, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(
            positions,
            JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        scrollPane.setMinimumSize(new Dimension(220, 140));
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);
        add(scrollPane, BorderLayout.CENTER);
        setPositions(List.of());
    }

    public void setPositions(List<PositionView> positionViews) {
        positions.removeAll();
        if (positionViews.isEmpty()) {
            JLabel emptyLabel = new JLabel("No open positions");
            emptyLabel.setForeground(Color.GRAY);
            emptyLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            positions.add(emptyLabel);
        } else {
            positionViews.stream()
                .map(this::createPositionRow)
                .forEach(positions::add);
        }
        positions.revalidate();
        positions.repaint();
    }

    public void addSellListener(ActionListener listener) {
        sellListener = listener;
    }

    public void addFlipListener(ActionListener listener) {
        flipListener = listener;
    }

    private JPanel createPositionRow(PositionView position) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(215, 218, 223)),
            BorderFactory.createEmptyBorder(5, 7, 5, 5)
        ));

        JLabel details = new JLabel(position.description());
        JLabel pnl = new JLabel(formatMoney(position.pnl()));
        pnl.setForeground(position.pnl() < 0
            ? new Color(200, 55, 55)
            : new Color(22, 135, 82));

        JPanel actions = new JPanel(new GridLayout(2, 1, 0, 3));
        actions.add(createActionButton("SELL", position.positionId(), true));
        actions.add(createActionButton("FLIP", position.positionId(), false));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.anchor = GridBagConstraints.WEST;
        row.add(details, gbc);
        gbc.gridy = 1;
        row.add(pnl, gbc);
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.gridheight = 2;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.EAST;
        row.add(actions, gbc);
        return row;
    }

    private JButton createActionButton(String text, int positionId, boolean sellAction) {
        JButton button = new JButton(text);
        button.setActionCommand(Integer.toString(positionId));
        button.addActionListener(event -> {
            ActionListener listener = sellAction ? sellListener : flipListener;
            if (listener != null) {
                listener.actionPerformed(event);
            }
        });
        return button;
    }

    private String formatMoney(double amount) {
        String sign = amount < 0 ? "-$" : "$";
        return sign + String.format(Locale.US, "%,.2f", Math.abs(amount));
    }
}
