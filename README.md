# TradeScope

TradeScope is a Java desktop application for practicing and evaluating retail day-trading strategies against historical market data.

The application retrieves intraday stock data through the Alpaca Markets API and presents randomly selected historical trading sessions as candlestick charts. The long-term goal is to allow traders to run their own trading algorithms or decision rules against unfamiliar historical sessions and evaluate how those strategies would have performed.

TradeScope is primarily a portfolio and learning project focused on:

* Java application development
* API integration
* financial market data
* object-oriented application structure
* historical market-data processing
* custom chart rendering
* backtesting concepts

## Current Application

TradeScope currently allows the user to:

* Select a supported stock
* Generate multiple randomly selected historical trading days independently of playback
* Retrieve 1-minute OHLCV market data from Alpaca
* Begin each chart with a 30-candle window and reveal one new candle every 500 milliseconds
* Stop and resume sequential historical-candle playback
* Compare multiple historical sessions simultaneously
* View 1, 2, 4, or 6 trading sessions in the same interface
* Preserve generated session data when changing the chart count
* Fetch only the missing sessions after increasing the chart count
* Open multiple stock, leveraged-long, and leveraged-short positions per chart
* Track buying power and realized/unrealized profit and loss
* Close, flip, or automatically liquidate individual leveraged positions
* Configure stop-loss and take-profit percentages for every position
* Automatically execute stop-loss, take-profit, and liquidation triggers from candle highs/lows
* Aggregate candles from the recorded interval up to 30-minute timeframes
* Pan charts through revealed time and price data without exposing future candles
* Inspect visual risk/reward guides and add named dotted price lines

The playback and simulated execution systems allow manual strategy testing without exposing later candles in a session.

## Why Random Trading Days?

A common problem when manually testing a trading strategy is hindsight bias.

If a trader deliberately chooses a specific historical date, they may already know how the market behaved that day.

TradeScope instead selects random historical trading sessions.

The intended workflow is:

```text
Select Stock
    ↓
Generate Random Historical Sessions
    ↓
Display the First 30 One-Minute Candles
    ↓
Run, Stop, or Resume Sequential Playback
    ↓
Place or Manage Simulated Positions
    ↓
Evaluate Per-Chart and Total P&L
```

This allows a strategy to be tested against historical market conditions without deliberately selecting favorable or familiar trading sessions.

## Screenshots

### Stock Selection

![TradeScope stock selector](docs/images/stock-selector.png)

The application begins with a simple stock-selection interface.

### Historical Session Viewer

![TradeScope candlestick charts](docs/images/backtester.png)

Users can display multiple randomly selected trading sessions simultaneously.

Each chart represents a different historical trading day using 1-minute candlestick data.

## Features

### Historical Market Data

TradeScope retrieves historical stock data through the Alpaca Markets API.

Market data includes:

* Open
* High
* Low
* Close
* Volume
* Timestamp

The current implementation retrieves 1-minute bars during regular U.S. market hours.

### Random Trading Session Selection

Historical sessions are selected randomly from the previous two years.

Dates without available market data are skipped and replaced with another trading day.

This provides traders with unfamiliar market sessions to test against.

### Candlestick Visualization

TradeScope includes a custom Swing candlestick-chart implementation rather than relying entirely on a third party charting framework.

Each chart displays:

* bullish candles
* bearish candles
* candle bodies
* high/low wicks
* intraday price movement
* timeframe, price, and time scales
* precise OHLC hover information
* crosshair price/time inspection

Charts support mouse-wheel timeframe aggregation and bounded two-dimensional panning. Holding **Ctrl** while using the wheel zooms the price scale instead. Horizontal movement is limited to candles already revealed by playback, and reserved space on the right shows where future candles will appear.

Trade-ticket stop-loss and take-profit values are execution rules only; they never add chart drawings or change chart scaling. The independent **Drawing** menu provides long/short risk-reward tools with translucent reward/risk zones and midpoint percentages. It also provides named price lines; Ctrl-clicking a custom price line renames it.

### Multiple Session Comparison

Users can display:

```text
1
2
4
6
```

historical trading sessions simultaneously.

This makes it possible to compare how a trading strategy may behave across different market conditions.

Changing the chart count does not discard sessions that have already been generated. If the count is increased beyond the available data, the **Fill Missing** control retrieves only the additional sessions needed to populate the grid.

### Sequential Candle Playback

Generated sessions initially display up to 30 one-minute candles. Selecting **Run Backtest** advances all loaded sessions together, revealing one candle every 500 milliseconds while maintaining a rolling 30-candle window.

Playback can be paused with **Stop Backtest** and continued from the same position. Attempting to run before generating data displays an error message.

### Backtest Controls

The control panel separates data loading from playback:

* **Generate Data** replaces the current session data with a new random set for the selected chart count.
* **Fill Missing** becomes available when the chart count exceeds the number of loaded sessions.
* **Run Backtest** starts or resumes candle playback.
* **Stop Backtest** pauses playback.

Chart-count and data-generation controls are locked during playback so the active simulation cannot be structurally changed mid-run.

## Supported Stocks

The current stock selector includes:

* AAPL
* MSFT
* NVDA
* AMZN
* TSLA

Additional symbols can be added as the application develops.

## Backtesting Workflow

The current application implements historical data retrieval, visualization, sequential playback, manual trade entry, position management, liquidation, and live P&L reporting.

The backtesting workflow is:

```text
Historical Alpaca Data (implemented)
        ↓
Candle Conversion (implemented)
        ↓
Rolling Sequential Playback (implemented)
        ↓
Manual Entry / Exit Decisions (implemented)
        ↓
Simulated Positions (implemented)
        ↓
Per-Chart and Total P&L (implemented)
```

The workflow is intentionally manual. TradeScope calculates position and chart results across multiple randomly selected sessions without assuming or documenting any unconfirmed automation roadmap.

## Historical Data vs. Candle Generation

TradeScope does not generate artificial future candles.

Because complete historical market sessions are already available through Alpaca, the application can instead progress through real historical candles sequentially.

Conceptually:

```text
Historical Trading Day

09:30
09:31
09:32
09:33
09:34
  ...
15:59
16:00
```

A strategy can process one candle at a time without seeing future candles.

This allows TradeScope to simulate a live trading environment while still using real historical market data.

## Project Structure

```text
TradeScope/
├── src/main/java/org/TradeScope/
│
├── StockBacktester.java
│
├── api/
│   └── Stocks.java
│
├── backtester/
│   ├── BacktesterController.java
│   ├── BacktesterGUI.java
│   ├── TradingController.java
│   │
│   ├── chart/
│   │   ├── CandleAggregator.java
│   │   ├── CandlestickChart.java
│   │   ├── CandlestickPainter.java
│   │   ├── ChartPanel.java
│   │   ├── NamedPriceLine.java
│   │   ├── RiskRewardDrawing.java
│   │   └── RiskRewardManager.java
│   │
│   ├── models/
│   │   ├── BacktestPortfolio.java
│   │   ├── BacktestSession.java
│   │   ├── Candle.java
│   │   ├── Position.java
│   │   └── TradeType.java
│   │
│   └── ui/
│       ├── ChartGridPanel.java
│       ├── ControlPanel.java
│       ├── PnLSummaryPanel.java
│       ├── PositionsPanel.java
│       ├── PositionView.java
│       └── TradeTicketPanel.java
│
└── stockSelector/
    └── StockSelectorGUI.java
```

## Architecture

TradeScope separates the application into several responsibilities.

```text
Stock Selector
      │
      ▼
Backtester GUI
      │
      ▼
Backtester Controller
      │
      ├───────────────┐
      ▼               ▼
 Alpaca API       Chart Grid
      │               │
      ▼               ▼
Historical Bars   Candlestick Charts
      │
      ▼
 Candle Models
```

This structure separates:

* API communication
* application control flow
* data models
* UI components
* chart rendering
* portfolio and position accounting

## Main Components

### `StockBacktester`

Application entry point.

Initializes the stock-selection interface.

### `StockSelectorGUI`

Allows the user to select the stock that will be used for the backtesting session.

### `BacktesterGUI`

Creates the main application window containing:

* chart grid
* stock information
* chart-count selector
* backtest controls

### `BacktesterController`

Coordinates communication between the UI and historical market-data layer.

Responsibilities include:

* requesting historical market data
* selecting historical sessions
* converting Alpaca bars into TradeScope candle objects
* retaining generated session data when the chart grid changes
* tracking an independent playback position for each session
* advancing all charts on a 500-millisecond Swing timer
* updating each chart with a rolling 30-candle window
* coordinating generate, fill, run, and stop controls

### `TradingController`

Coordinates simulated orders, position flips, buying power, risk triggers, and P&L presentation. Trading rules remain separate from historical-data playback and independent chart drawings.

### `BacktestPortfolio` and `Position`

Domain classes responsible for open positions, required margin, liquidation, stop-loss/take-profit prices, realized P&L, and per-chart portfolio state.

### `Stocks`

Handles communication with Alpaca's historical stock-data API.

### `Candle`

Represents an individual market candle containing:

```text
Timestamp
Open
High
Low
Close
Volume
```

### `CandlestickChart` and `CandlestickPainter`

The interactive chart owns viewport, zoom, pan, and hover state. Rendering is delegated to a dedicated painter so chart interaction and drawing remain separate responsibilities.

### `ChartGridPanel`

Controls the layout of multiple historical trading sessions.

## Tech Stack

* Java
* Java Swing
* Maven
* Alpaca Markets API
* Alpaca Java SDK
* Git

## Requirements

TradeScope currently requires:

* Java
* Maven
* An Alpaca Markets account
* Alpaca API credentials

The Maven project is currently configured to target **Java 26**.

Java 26 is not currently required by any known TradeScope-specific feature and may be changed to another supported Java version in the future.

## Alpaca API Configuration

TradeScope reads Alpaca credentials from environment variables.

Required variables:

```text
APCA_TRADING_KEY_ID
APCA_TRADING_SECRET_KEY
```

Example:

### macOS / Linux

```bash
export APCA_TRADING_KEY_ID="your_key_id"
export APCA_TRADING_SECRET_KEY="your_secret_key"
```

### Windows PowerShell

```powershell
$env:APCA_TRADING_KEY_ID="your_key_id"
$env:APCA_TRADING_SECRET_KEY="your_secret_key"
```

Do not commit real Alpaca credentials to the repository.

## Installation

Clone the repository:

```bash
git clone https://github.com/mansoorhash/TradeScope.git
cd TradeScope
```

Compile the application:

```bash
mvn clean compile
```

## Running TradeScope

The application's main class is:

```text
org.TradeScope.StockBacktester
```

The project can be run through an IDE or Maven.

For example:

```bash
mvn exec:java -Dexec.mainClass="org.TradeScope.StockBacktester"
```

Make sure the Alpaca environment variables are configured before launching the application.

## Current Development Status

TradeScope is an active portfolio project.

### Implemented

* Alpaca historical market-data integration
* 1-minute OHLCV retrieval
* random historical-session selection
* stock selection
* candle data model
* custom candlestick rendering
* dynamic multi-chart interface
* controller-based application structure
* separate data-generation and playback controls
* rolling 30-candle historical playback
* synchronized 500-millisecond playback across loaded charts
* stop-and-resume playback
* generated-data preservation when changing the chart count
* on-demand loading for missing charts
* retry behavior for unavailable or failed historical-data requests
* manual stock, leveraged-long, and leveraged-short execution
* multiple independent positions per chart
* live buying-power and order-value previews
* per-position close and confirmed flip controls
* isolated-margin liquidation simulation using candle highs and lows
* configurable stop-loss/take-profit execution plus independent chart risk/reward tools
* Ctrl+wheel price zoom and named dotted price annotations
* realized and unrealized P&L by chart and in total
* bounded chart panning, candle aggregation, OHLC hover, and crosshair inspection
* playback-safe locking of chart-data controls

No additional features or major improvements are currently confirmed. The application may receive minor refinements and maintenance updates as needed, but there is no committed roadmap beyond the functionality documented above.

## Project Goals

TradeScope is not intended to be an enterprise trading platform.

The project is designed to demonstrate practical experience with several software-development and finance concepts, including:

* building structured Java applications
* working with external APIs
* processing financial time-series data
* modeling OHLCV market data
* designing UI components with Java Swing
* rendering custom financial charts
* separating application responsibilities
* understanding backtesting and market simulation concepts

## Disclaimer

TradeScope is an educational and software-development project.

It is not financial advice, a brokerage platform, or a guarantee of trading performance.

Historical performance does not guarantee future results.
