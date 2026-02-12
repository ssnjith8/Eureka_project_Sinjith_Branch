package io.endeavour.stocks.request;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class TopPerformingStocksRequestVO {

    @Positive(message = "Limit should always be a positive integer")
    @NotNull(message = "Limit value is mandatory and cannot be null")
    @Max(value = 20, message = "Limit cannot be more than 20")
    private int limit;

    @NotNull(message = "From Date is mandatory and cannot be null")
    @Past(message = "From Date cannot be current Date or in the future")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate fromDate;

    @NotNull(message = "To Date is mandatory and cannot be null")
    @Past(message = "To Date cannot be current Date or in the future")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate toDate;

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public void setFromDate(LocalDate fromDate) {
        this.fromDate = fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public void setToDate(LocalDate toDate) {
        this.toDate = toDate;
    }

    @Override
    public String toString() {
        return "TopPerformingStocksRequestVO{" +
                "limit=" + limit +
                ", fromDate=" + fromDate +
                ", toDate=" + toDate +
                '}';
    }
}
