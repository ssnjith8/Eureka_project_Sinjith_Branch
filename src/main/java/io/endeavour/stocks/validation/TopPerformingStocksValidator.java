package io.endeavour.stocks.validation;

import io.endeavour.stocks.request.TopPerformingStocksRequestVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import java.time.LocalDate;

@Component
public class TopPerformingStocksValidator implements Validator {

    private static final Logger LOGGER = LoggerFactory.getLogger(TopPerformingStocksValidator.class);

    @Override
    public boolean supports(Class<?> clazz) {
        if(TopPerformingStocksRequestVO.class.isAssignableFrom(clazz)){
            return true;
        }
        return false;
    }

    @Override
    public void validate(Object target, Errors errors) {
        TopPerformingStocksRequestVO request = (TopPerformingStocksRequestVO)target;

        //Check 1 : First validation - From Date cannot be greater than ToDate
        if(isFromDateMoreThanToDate(request.getFromDate(), request.getToDate())){
            //Adding Global error using reject
            errors.reject("invalid.Dates", "FromDate cannot be greater than ToDate");
        }
    }

    /**
     * Method that checks if fromDate is greater than toDate
     * @param fromDate
     * @param toDate
     * @return
     */
    private boolean isFromDateMoreThanToDate(LocalDate fromDate, LocalDate toDate) {
        return fromDate.isAfter(toDate);
    }
}
