# K-CYPHER Trading Indicator Parity Standard

Status: initial implementation contract (January 2027)

The Web implementation in `backend/kprime-indicators.js` is the reference contract. Native Android must match these definitions for the same ordered OHLCV candle window.

## Canonical definitions

- Input: chronological OHLCV candles; prices must be finite and positive, volume finite and non-negative, and high/low must contain open and close.
- EMA: seed with the simple average of the first N closes, then use alpha = 2 / (N + 1). Warm-up values before N candles are unavailable.
- EMA 9 and EMA 21: calculated independently on the same close series.
- RSI 14: Wilder's average gain/loss, seeded from the first 14 close-to-close changes. Flat data returns 50; no losses with positive gains returns 100.
- MACD: EMA 12 minus EMA 26. The signal is EMA 9 over the valid MACD series, with the same SMA-seeded EMA rule. Histogram = MACD - signal.
- VWAP: typical price ((high + low + close) / 3) multiplied by volume, cumulatively divided by cumulative volume over the supplied candle window. It is not session-reset. If cumulative volume is zero, VWAP is unavailable (null), not the last traded price.
- Minimum history for the native Trading Studio snapshot: 35 candles.
- Calculations are read-only and informational. They do not place orders or represent calibrated probabilities.

## Parity validation

Android's `NativeTradingIndicatorCalculatorTest` uses a deterministic 100-candle golden vector generated from the Web formula definitions. It checks EMA 9/21, RSI 14, MACD, signal, histogram and VWAP to a 1e-9 tolerance, plus zero-volume and invalid-input behavior.

When indicator definitions change, update the Web reference, this contract, Android implementation and golden tests together. Do not silently alter warm-up, candle-window or VWAP session semantics.
