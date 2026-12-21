package org.TradeScope;

import org.TradeScope.stockSelector.StockSelectorGUI;
import javax.swing.SwingUtilities;

public final class StockBacktester {

    private StockBacktester() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(StockSelectorGUI::new);
    }
}
