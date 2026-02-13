package io.endeavour.stocks.controller;

import io.endeavour.stocks.entity.stocks.Sector;
import io.endeavour.stocks.entity.stocks.StockFundamentals;
import io.endeavour.stocks.entity.stocks.StocksPriceHistory;
import io.endeavour.stocks.request.FundamentalPriceHistoryRequestVO;
import io.endeavour.stocks.request.PriceHistoryRequestVO;
import io.endeavour.stocks.request.SpecificPriceHistoryRequestVO;
import io.endeavour.stocks.request.TopPerformingStocksRequestVO;
import io.endeavour.stocks.service.MarketAnalyticsService;
import io.endeavour.stocks.validation.PriceHistoryValidator;
import io.endeavour.stocks.validation.SpecificPriceHistoryValidator;
import io.endeavour.stocks.validation.TopPerformingStocksValidator;
import io.endeavour.stocks.vo.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping(value = "/stocks")
@Tag(name = "Eureka Stocks API", description = "API that gives interesting insights into the US Stock Market")
public class StocksController {

    //Define a LOGGER instance by passing your current class name
    private static final Logger LOGGER = LoggerFactory.getLogger(StocksController.class);

    @Autowired
    MarketAnalyticsService marketAnalyticsService;

    @Autowired
    PriceHistoryValidator priceHistoryValidator;

    @Autowired
    SpecificPriceHistoryValidator specificPriceHistoryValidator;

    @Autowired
    TopPerformingStocksValidator topPerformingStocksValidator;

    /**
     * Opening up layer 2 for @Valid Request VO's priceHistoryRequestVO and fundamentalPriceHistoryRequestVO and their
     * corresponding endpoints
     * @param binder
     */
    @InitBinder(value = {"priceHistoryRequestVO","fundamentalPriceHistoryRequestVO"})
    protected void bindValidator(WebDataBinder binder){
        binder.addValidators(priceHistoryValidator);
    }

    /**
     * Opening up layer 2 for all specificPriceHistoryRequestVO Request VO's and its endpoint
     * @param binder
     */
    @InitBinder(value = {"specificPriceHistoryRequestVO"})
    protected void anotherBinder(WebDataBinder binder){
        binder.addValidators(specificPriceHistoryValidator);
    }

    /**
     * Opening up layer 2 for topPerformingStocksRequestVO Request VO's and its endpoint
     * @param binder
     */
    @InitBinder(value = {"topPerformingStocksRequestVO"})
    protected void yetAnotherBinder(WebDataBinder binder){
        binder.addValidators(topPerformingStocksValidator);
    }

    @GetMapping(value = "/getSingleStockPriceHistory/{tickerSymbol}")
    public List<StockPriceHistoryVO> getSingleStockPriceHistory(@PathVariable(value = "tickerSymbol") String tickerSymbol,
                                                                @RequestParam(value = "fromDate") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fromDate,
                                                                @RequestParam(value = "toDate") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate toDate,
                                                                @RequestParam(value = "sortColumn", required = true) Optional<String> sortColumn,
                                                                @RequestParam(value = "sortOrder",required = true) Optional<String> sortOrder)
    {
        //Input parameters validation
        if(fromDate.isAfter(toDate)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fromDate cannot be greater than toDate");
        }

        List<StockPriceHistoryVO> singlePriceHistoryList = marketAnalyticsService.getSinglePriceHistory
                (tickerSymbol, fromDate, toDate, sortColumn, sortOrder);

        //Checking the response from lower layers before sending out
        if(singlePriceHistoryList==null || singlePriceHistoryList.isEmpty()){
            LOGGER.error("No Price History data returned from the database for Ticker Symbol {}, fromdate {}, toDate {}",
                    tickerSymbol, fromDate, toDate);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Could not find Price History for given Stock "+tickerSymbol+
                    ", fromDate "+fromDate+", toDate "+toDate);
        }
        LOGGER.info("Retrieved {} stock Price History records for ticker {} in the date range {} {}",
                singlePriceHistoryList.size(), tickerSymbol, fromDate, toDate);
        return singlePriceHistoryList;
    }

    /**
     * This method gets a List of Ticker Symbols, a date range as fromDate and toDate and returns stock price history
     * for all the tickers in the given data range
     *
     * @return
     */
    @PostMapping(value = "/getMultipleStockPriceHistory")
    public List<StockPriceHistoryVO> getMultiplePriceHistory(@Valid @RequestBody PriceHistoryRequestVO priceHistoryRequestVO){
//        LOGGER.debug("Entered method getMultiplePriceHistory in {}", getClass());
        LOGGER.info("Input List of tickers : {}, fromDate : {}, toDate: {}", priceHistoryRequestVO.getTickersList(),
                priceHistoryRequestVO.getFromDate(), priceHistoryRequestVO.getToDate());
        System.out.println("Input List of tickers : "+priceHistoryRequestVO.getTickersList()+", fromDate : "+priceHistoryRequestVO.getFromDate()+
                ", toDate : "+priceHistoryRequestVO.getToDate());

        if(priceHistoryRequestVO.getFromDate().isAfter(priceHistoryRequestVO.getToDate())){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fromDate cannot be greater than toDate");
        }
        return marketAnalyticsService.getMultiplePriceHistory(priceHistoryRequestVO.getTickersList(),
                priceHistoryRequestVO.getFromDate(),
                priceHistoryRequestVO.getToDate());
    }

    /**
     * Web Method that gets all StockFundamentals data with names
     * @return
     */
    @GetMapping(value = "/getAllStockFundamentalsWithNames")
    public List<StockFundamentalsWithNamesVO> getAllStockFundamentalsWithNames(){
        List<StockFundamentalsWithNamesVO> allStockFundamentalsWithNamesList = marketAnalyticsService.getAllStockFundamentalsWithNames();

        if(allStockFundamentalsWithNamesList.isEmpty()){
            LOGGER.error("No Stock Fundamentals data returned from the database");
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No Stock Fundamentals Found in the DB");
        }
        LOGGER.info("Retrieved {} Stock Fundamentals records from the database",
                allStockFundamentalsWithNamesList.size());
        return allStockFundamentalsWithNamesList;
    }

    @GetMapping(value = "/getAllStockFundamentalsJPA")
    public List<StockFundamentals> getAllStockFundamentalsJPA(){
        return marketAnalyticsService.getAllStockFundamentalsJPA();
    }

    @GetMapping(value = "/getAllSectorsJPA")
    public List<Sector> getAllSectorsJPA(){
        return marketAnalyticsService.getAllSectorsJPA();
    }

    @GetMapping(value = "/getStockFundamentalsForSector")
    public List<StockFundamentals> getStockFundamentalsForSector(@RequestParam(value = "sectorID") int sectorID){
        return marketAnalyticsService.getStockFundamentalsForSector(sectorID);
    }

    @PostMapping(value = "/getSpecificStockPriceHistory")
    public ResponseEntity<StocksPriceHistory> getSpecificStockPriceHistory(@Valid @RequestBody SpecificPriceHistoryRequestVO specificPriceHistoryRequestVO){
        return ResponseEntity.of(
                marketAnalyticsService.getSpecificStockPriceHistory(specificPriceHistoryRequestVO.getTickerSymbol(), specificPriceHistoryRequestVO.getTradingDate()));
    }

    @GetMapping(value = "/getTopStockForEachSector")
    public List<TopStockBySectorVO> getTopStockForEachSector(){
        return marketAnalyticsService.getTopStockForEachSector();
    }

    @GetMapping(value = "/getTop3StockForEachSector")
    public List<SectorVO> getTop3StockForEachSector(){
        return marketAnalyticsService.getTop3StockForEachSector();
    }

    @PostMapping(value = "/getFundamentalPriceHistory")
    public FundamentalVO getFundamentalPriceHistory(@Valid @RequestBody FundamentalPriceHistoryRequestVO fundamentalPriceHistoryRequestVO){
        return marketAnalyticsService.getFundamentalPriceHistory(fundamentalPriceHistoryRequestVO.getTickerSymbol(), fundamentalPriceHistoryRequestVO.getStartDate(), fundamentalPriceHistoryRequestVO.getEndDate());
    }

    @GetMapping(value = "/getTopNStocksNativeSQL/{limit}")
    public List<StockFundamentals> getTopNStocksNativeSQL(@PathVariable(value = "limit") int num){
        return marketAnalyticsService.getTopNStocksNativeSQL(num);
    }

    @GetMapping(value = "/getTopNStocksJPQL/{limit}")
    public List<StockFundamentals> getTopNStocksJPQL(@PathVariable(value = "limit") int num){
        return marketAnalyticsService.getTopNStocksJPQL(num);
    }

    @GetMapping(value = "/getTopNStocksCriteria/{limit}")
    public List<StockFundamentals> getTopNStocksCriteria(@PathVariable(value = "limit") int num){
        return marketAnalyticsService.getTopNStocksCriteria(num);
    }

    @GetMapping(value = "/getNonNullCurrentRatioStocks")
    public List<StockFundamentals> getNonNullCurrentRatioStocks(){
        return marketAnalyticsService.getNonNullCurrentRatioStocks();
    }

    @PostMapping(value = "/getTopNPerformingStocks")
    @Operation(method = "getTopNPerformingStocks",
            description = "Returns the Top N best performing stocks in the entire market by cumulative return for the given time period")
    public List<StockFundamentals> getTopNPerformingStocks(@RequestBody @Valid TopPerformingStocksRequestVO topPerformingStocksRequestVO){
        return marketAnalyticsService.getTopNPerformingStocks(
                topPerformingStocksRequestVO.getFromDate(),
                topPerformingStocksRequestVO.getToDate(),
                topPerformingStocksRequestVO.getLimit()
        );
    }

    @PostMapping(value = "/getTopPerformingStocksBySubSector")
    public List<SubSectorVO> getTopPerformingStocksBySubSector(@RequestBody @Valid TopPerformingStocksRequestVO topPerformingStocksRequestVO){
        return marketAnalyticsService.getTopPerformingStocksEachSubSector(
                topPerformingStocksRequestVO.getLimit(),
                topPerformingStocksRequestVO.getFromDate(),
                topPerformingStocksRequestVO.getToDate()
        );
    }

    /**
     * Exception handler method that captures 2 kinds of exceptions thrown anywhere in the code
     * In this example, IllegalStateException and NullPointerException are captured and a
     * Http Status code 400 for Bad Request is sent back
     * @param e
     * @return
     */
    @ExceptionHandler({IllegalStateException.class, NullPointerException.class})
    public ResponseEntity<?> exceptionHandlerMethod(Throwable e){
        return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

}
