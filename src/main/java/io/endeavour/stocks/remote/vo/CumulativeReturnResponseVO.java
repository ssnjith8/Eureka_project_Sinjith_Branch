package io.endeavour.stocks.remote.vo;

import java.math.BigDecimal;
import java.util.Objects;

public class CumulativeReturnResponseVO {

    private String tickerSymbol;
    private BigDecimal cumulativeReturn;

    public String getTickerSymbol() {
        return tickerSymbol;
    }

    public void setTickerSymbol(String tickerSymbol) {
        this.tickerSymbol = tickerSymbol;
    }

    public BigDecimal getCumulativeReturn() {
        return cumulativeReturn;
    }

    public void setCumulativeReturn(BigDecimal cumulativeReturn) {
        this.cumulativeReturn = cumulativeReturn;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        CumulativeReturnResponseVO that = (CumulativeReturnResponseVO) o;
        return Objects.equals(getTickerSymbol(), that.getTickerSymbol());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getTickerSymbol());
    }

    @Override
    public String toString() {
        return "CumulativeReturnResponseVO{" +
                "tickerSymbol='" + tickerSymbol + '\'' +
                ", cumulativeReturn=" + cumulativeReturn +
                '}';
    }
}
