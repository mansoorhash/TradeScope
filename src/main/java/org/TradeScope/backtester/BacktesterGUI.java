package org.TradeScope.backtester;

import org.TradeScope.backtester.ui.ChartGridPanel;
import org.TradeScope.backtester.ui.ControlPanel;
import org.TradeScope.backtester.ui.PnLSummaryPanel;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

public final class BacktesterGUI {

    private final JFrame frame;

    public BacktesterGUI(String selectedStock) {

        frame = new JFrame("TradeScope");

        ChartGridPanel chartGridPanel = new ChartGridPanel();
        ControlPanel controlPanel = new ControlPanel(selectedStock);
        PnLSummaryPanel pnlSummaryPanel = new PnLSummaryPanel(controlPanel.getChartCount());
        frame.setJMenuBar(createMenuBar(chartGridPanel));

        /*
         * Controller connects the control panel
         * to the chart panel and handles application logic.
         */
        new BacktesterController(
            controlPanel,
            chartGridPanel,
            pnlSummaryPanel
        );

        JSplitPane splitPane =
            new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                chartGridPanel,
                controlPanel
            );

        splitPane.setResizeWeight(0.75);
        splitPane.setDividerLocation(898);

        frame.add(splitPane, BorderLayout.CENTER);
        frame.add(pnlSummaryPanel, BorderLayout.SOUTH);

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        frame.setSize(1250, 750);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JMenuBar createMenuBar(ChartGridPanel chartGrid) {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(event -> frame.dispose());
        fileMenu.add(exit);

        JMenu drawingMenu = new JMenu("Drawing");
        JMenuItem priceLine = new JMenuItem("Price Line");
        priceLine.setAccelerator(KeyStroke.getKeyStroke(
            KeyEvent.VK_L,
            InputEvent.CTRL_DOWN_MASK
        ));
        priceLine.addActionListener(event -> chartGrid.beginPriceLineDrawing());

        JMenuItem longPosition = new JMenuItem("Long Position Tool");
        longPosition.addActionListener(event -> promptForRiskTool(chartGrid, false));

        JMenuItem shortPosition = new JMenuItem("Short Position Tool");
        shortPosition.addActionListener(event -> promptForRiskTool(chartGrid, true));

        JMenuItem cancelDrawing = new JMenuItem("Cancel Drawing");
        cancelDrawing.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
        cancelDrawing.addActionListener(event -> chartGrid.cancelPriceLineDrawing());

        JMenuItem clearLines = new JMenuItem("Clear All Drawings");
        clearLines.addActionListener(event -> chartGrid.clearDrawings());

        JMenuItem renameHint = new JMenuItem("Ctrl-click a line to rename");
        renameHint.setEnabled(false);
        drawingMenu.add(priceLine);
        drawingMenu.add(longPosition);
        drawingMenu.add(shortPosition);
        drawingMenu.add(cancelDrawing);
        drawingMenu.addSeparator();
        drawingMenu.add(clearLines);
        drawingMenu.addSeparator();
        drawingMenu.add(renameHint);

        menuBar.add(fileMenu);
        menuBar.add(drawingMenu);
        return menuBar;
    }

    private void promptForRiskTool(ChartGridPanel chartGrid, boolean shortPosition) {
        chartGrid.beginRiskRewardDrawing(
            shortPosition
        );
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> new BacktesterGUI("AAPL"));
    }
}
