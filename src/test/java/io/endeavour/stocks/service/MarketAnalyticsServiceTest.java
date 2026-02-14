package io.endeavour.stocks.service;

import io.endeavour.stocks.StockException;
import io.endeavour.stocks.entity.stocks.StockFundamentals;
import io.endeavour.stocks.remote.StockCalculationsClient;
import io.endeavour.stocks.remote.vo.CumulativeReturnResponseVO;
import io.endeavour.stocks.repository.stocks.StockFundamentalsRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MarketAnalyticsServiceTest {

    private static Logger LOGGER = LoggerFactory.getLogger(MarketAnalyticsServiceTest.class);

    @Autowired
    MarketAnalyticsService marketAnalyticsService;

    @MockBean //Create a fake version of StockFundamentalsRepo which represents a connection to the StocksDB
    StockFundamentalsRepository stockFundamentalsRepository;

    @MockBean //Creating a fake version of StockCalcClient which represents a connection to the Calculations API
    StockCalculationsClient stockCalculationsClient;

    /**
     * This test case is used to test the Happy path i.e. does our business code return Top N stocks when everything is fine
     */
    @Test
    public void testTopNPerformingStocks_HappyPath()
    {
        List<StockFundamentals> dummyOutputList = List.of(
                createStockFundamental("AAPL", new BigDecimal("100"), new BigDecimal("1.39")),
                createStockFundamental("MSFT", new BigDecimal("123"), new BigDecimal("2.14")),
                createStockFundamental("NVDA", new BigDecimal("137"), new BigDecimal("1.17")),
                createStockFundamental("GOOGL", new BigDecimal("128"), new BigDecimal("0.86")),
                createStockFundamental("INTC", new BigDecimal("62"), new BigDecimal("0.74"))
        );

        //When the findAll method is called on the StockFundamentalsRepository, return a dummyOutputList, instead of performing actual StocksDB call
        Mockito.when(stockFundamentalsRepository.findAll())
                .thenReturn(dummyOutputList);

        List<CumulativeReturnResponseVO> dummyWSResponseList = List.of(
                createWSResponseVO("AAPL", new BigDecimal("1.79")),
                createWSResponseVO("NVDA", new BigDecimal("3.25")),
                createWSResponseVO("INTC", new BigDecimal("0.75")),
                createWSResponseVO("MSFT", new BigDecimal("2.14")),
                createWSResponseVO("GOOGL", new BigDecimal("1.28"))
        );


        //When the getCumulativeReturn() method StockCalculationsClient is called, return the given dummyList, instead of calling the actual Calculations API
        Mockito.when(stockCalculationsClient.getCumulativeReturn(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn(dummyWSResponseList);

        LOGGER.info("Before calling the business service method");
        //Actual business call that is being Unit-Tested
        List<StockFundamentals> topNPerformingStocksList = marketAnalyticsService.getTopNPerformingStocks(LocalDate.now().minusMonths(5), LocalDate.now(), 3);

        LOGGER.info("After calling the business service method");
        //Check 1. Since I asked for Top3 stocks, am I get back 3 stocks?
        assertEquals(3, topNPerformingStocksList.size());

        //Check 2. Check if stocks are ordered by Cumulative Return desc
        assertEquals("NVDA", topNPerformingStocksList.get(0).getTickerSymbol());
        assertEquals("AAPL", topNPerformingStocksList.get(2).getTickerSymbol());

        //Check 3. Make sure Intel is excluded from the Business response list

        StockFundamentals dummySF = new StockFundamentals();
        dummySF.setTickerSymbol("INTC");

        assertFalse(topNPerformingStocksList.contains(dummySF));
//        assertTrue(!topNPerformingStocksList.contains(dummySF));

    }

    /**
     * This test case is used to test the scenario where in the Calculations API and its endPoint does not return cumulativeReturns
     * for all tickers sent to it
     */
    @Test
    public void testTopNPerformingStocks_CalcAPINotReturningAllRecords(){
        List<StockFundamentals> dummyOutputList = List.of(
                createStockFundamental("AAPL", new BigDecimal("100"), new BigDecimal("1.39")),
                createStockFundamental("MSFT", new BigDecimal("123"), new BigDecimal("2.14")),
                createStockFundamental("NVDA", new BigDecimal("137"), new BigDecimal("1.17")),
                createStockFundamental("GOOGL", new BigDecimal("128"), new BigDecimal("0.86")),
                createStockFundamental("INTC", new BigDecimal("62"), new BigDecimal("0.74"))
        );

        Mockito.when(stockFundamentalsRepository.findAll())
                .thenReturn(dummyOutputList);

        List<CumulativeReturnResponseVO> dummyWSResponseList = List.of(
                createWSResponseVO("AAPL", new BigDecimal("1.79")),
                createWSResponseVO("NVDA", new BigDecimal("3.25")),
                createWSResponseVO("INTC", new BigDecimal("0.75")),
                createWSResponseVO("GOOGL", null)

        );

        Mockito.when(stockCalculationsClient.getCumulativeReturn(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn(dummyWSResponseList);

        List<StockFundamentals> topNPerformingStocksList = marketAnalyticsService.getTopNPerformingStocks(LocalDate.now().minusMonths(4), LocalDate.now(), 4);

        //Check 1. Do we get back 3 Top Stocks?
        assertEquals(3, topNPerformingStocksList.size());

    }

    @Test
    public void testTopNPerformingStocks_CalcAPIDown(){
        List<StockFundamentals> dummyOutputList = List.of(
                createStockFundamental("AAPL", new BigDecimal("100"), new BigDecimal("1.39")),
                createStockFundamental("MSFT", new BigDecimal("123"), new BigDecimal("2.14")),
                createStockFundamental("NVDA", new BigDecimal("137"), new BigDecimal("1.17")),
                createStockFundamental("GOOGL", new BigDecimal("128"), new BigDecimal("0.86")),
                createStockFundamental("INTC", new BigDecimal("62"), new BigDecimal("0.74"))
        );

        Mockito.when(stockFundamentalsRepository.findAll())
                .thenReturn(dummyOutputList);

        //Simulate Calculations Webservice being down
        Mockito.when(stockCalculationsClient.getCumulativeReturn(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn(Collections.emptyList());

        //Statement to check that a StockException is thrown when an emptyList is returned from Calculations API
        assertThrows(StockException.class, () -> marketAnalyticsService.getTopNPerformingStocks(LocalDate.now().minusMonths(6), LocalDate.now(), 10));

        Exception exception = assertThrows(StockException.class, () -> marketAnalyticsService.getTopNPerformingStocks(LocalDate.now().minusMonths(6), LocalDate.now(), 10));

        String expectedMessageChunk = "down";
        assertTrue(exception.getMessage().toUpperCase().contains(expectedMessageChunk.toUpperCase()));

    }


    /**
     * Method that can create a dummy Stock Fundamentals entity object with the given inputs
     * @param tickerSymbol
     * @param marketCap
     * @param currentRatio
     * @return
     */
    private StockFundamentals createStockFundamental(String tickerSymbol, BigDecimal marketCap, BigDecimal currentRatio ){
        StockFundamentals stockFundamentals = new StockFundamentals();
        stockFundamentals.setTickerSymbol(tickerSymbol);
        stockFundamentals.setMarketCap(marketCap);
        stockFundamentals.setCurrentRatio(currentRatio);

        return stockFundamentals;
    }

    /**
     * Method that can create a dummy Calculatins API endpoint Response object with the given inputs
     * @param tickerSymbol
     * @param cumulativeReturn
     * @return
     */
    private CumulativeReturnResponseVO createWSResponseVO(String tickerSymbol, BigDecimal cumulativeReturn){
        CumulativeReturnResponseVO wsResponseVO = new CumulativeReturnResponseVO();
        wsResponseVO.setTickerSymbol(tickerSymbol);
        wsResponseVO.setCumulativeReturn(cumulativeReturn);
        return wsResponseVO;
    }

}