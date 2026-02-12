package io.endeavour.stocks.remote.vo;

import java.util.List;

public class CumulativeReturnRequestVO {
    private List<String> tickers;

    public List<String> getTickers() {
        return tickers;
    }

    public void setTickers(List<String> tickers) {
        this.tickers = tickers;
    }

    @Override
    public String toString() {
        return "CumulativeReturnRequestVO{" +
                "tickers=" + tickers +
                '}';
    }
}
