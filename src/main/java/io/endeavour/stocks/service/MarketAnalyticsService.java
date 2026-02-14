package io.endeavour.stocks.service;

import io.endeavour.stocks.StockException;
import io.endeavour.stocks.dao.PriceHistoryDAO;
import io.endeavour.stocks.dao.StockFundamentalsDAO;
import io.endeavour.stocks.entity.stocks.Sector;
import io.endeavour.stocks.entity.stocks.StockFundamentals;
import io.endeavour.stocks.entity.stocks.StocksPriceHistory;
import io.endeavour.stocks.entity.stocks.StocksPriceHistoryPK;
import io.endeavour.stocks.remote.StockCalculationsClient;
import io.endeavour.stocks.remote.vo.CumulativeReturnRequestVO;
import io.endeavour.stocks.remote.vo.CumulativeReturnResponseVO;
import io.endeavour.stocks.repository.stocks.SectorRepository;
import io.endeavour.stocks.repository.stocks.StockFundamentalsRepository;
import io.endeavour.stocks.repository.stocks.StocksPriceHistoryRepository;
import io.endeavour.stocks.vo.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MarketAnalyticsService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MarketAnalyticsService.class);

//    @Autowired //Autowire by name
    PriceHistoryDAO priceHistoryDAO;
    StockFundamentalsDAO stockFundamentalsDAO;
    StockFundamentalsRepository stockFundamentalsRepository;
    SectorRepository sectorRepository;
    StocksPriceHistoryRepository stocksPriceHistoryRepository;
    StockCalculationsClient stockCalculationsClient;

    @Autowired //Constructor autowiring
    public MarketAnalyticsService(PriceHistoryDAO priceHistoryDAO,
                                  StockFundamentalsDAO stockFundamentalsDAO,
                                  StockFundamentalsRepository stockFundamentalsRepository,
                                  SectorRepository sectorRepository,
                                  StocksPriceHistoryRepository stocksPriceHistoryRepository,
                                  StockCalculationsClient stockCalculationsClient) {
        this.priceHistoryDAO = priceHistoryDAO;
        this.stockFundamentalsDAO = stockFundamentalsDAO;
        this.stockFundamentalsRepository=stockFundamentalsRepository;
        this.sectorRepository=sectorRepository;
        this.stocksPriceHistoryRepository=stocksPriceHistoryRepository;
        this.stockCalculationsClient = stockCalculationsClient;
    }

    public List<StockPriceHistoryVO> getSinglePriceHistory(String tickerSymbol, LocalDate fromDate, LocalDate toDate, Optional<String> sortColumn, Optional<String> sortOrder){

        String sortColumnString = sortColumn.orElse("TRADINGDATE");
        String sortOrderString = sortOrder.orElse("ASC");

        Comparator sortComparator = switch(sortColumnString.toUpperCase()) {
            case ("TRADINGDATE") -> Comparator.comparing(StockPriceHistoryVO::getTradingDate);
            case ("OPENPRICE") -> Comparator.comparing(StockPriceHistoryVO::getOpenPrice);
            case ("CLOSEPRICE") -> Comparator.comparing(StockPriceHistoryVO::getClosePrice);
            case ("HIGHPRICE") -> Comparator.comparing(StockPriceHistoryVO::getHighPrice);
            case ("LOWPRICE") -> Comparator.comparing(StockPriceHistoryVO::getLowPrice);
            case ("TICKERSYMBOL") -> Comparator.comparing(StockPriceHistoryVO::getTickerSymbol);
            default -> throw new IllegalStateException("Unexpected Column value entered " + sortColumnString.toUpperCase());
        };

        //If sortOrder is desc, reverse the comparator
        if(sortOrderString.equalsIgnoreCase("DESC")){
            sortComparator = sortComparator.reversed();
        }

        List<StockPriceHistoryVO> priceHistoryList = priceHistoryDAO.getSingleStockPriceHistory(tickerSymbol, fromDate, toDate);

        priceHistoryList.sort(sortComparator);

        return priceHistoryList;
    }


    public List<StockPriceHistoryVO> getMultiplePriceHistory(List<String> tickersList, LocalDate fromDate, LocalDate toDate) {
        return priceHistoryDAO.getMultiplePriceHistory(tickersList, fromDate, toDate);
    }

    public List<StockFundamentalsWithNamesVO> getAllStockFundamentalsWithNames(){
        return stockFundamentalsDAO.getAllStockFundamentalsWithNames()
                .stream()
                .sorted(Comparator.comparing(StockFundamentalsWithNamesVO::getTickerName))
                .toList();
    }

    public List<StockFundamentals> getAllStockFundamentalsJPA() {
        List<StockFundamentals> stocksList = stockFundamentalsRepository.findAll();
        Collections.sort(stocksList);
        return stocksList;
    }

    public List<Sector> getAllSectorsJPA() {
        return sectorRepository.findAll();
    }

    public List<StockFundamentals> getStockFundamentalsForSector(int sectorID) {
        return stockFundamentalsRepository.findBySector_SectorID(sectorID);
    }

    public Optional<StocksPriceHistory> getSpecificStockPriceHistory(String tickerSymbol, LocalDate tradingDate) {

        StocksPriceHistoryPK priceHistoryPK = new StocksPriceHistoryPK();
        priceHistoryPK.setTickerSymbol(tickerSymbol);
        priceHistoryPK.setTradingDate(tradingDate);

        return stocksPriceHistoryRepository.findById(priceHistoryPK);
    }

    public List<TopStockBySectorVO> getTopStockForEachSector() {
        List<TopStockBySectorVO> topStockForEachSectorList = stockFundamentalsRepository.getTopStockForEachSector();
        topStockForEachSectorList.sort(Comparator.comparing(TopStockBySectorVO::getSectorName));
        return topStockForEachSectorList;
    }

    public List<SectorVO> getTop3StockForEachSector() {
        List<TopStockBySectorVO> topStocksForEachSectorList = stockFundamentalsRepository.getTop3StocksForEachSector();

        List<SectorVO> finalOutputList = new ArrayList<>();

        //Grouping the earliest list by Sector Name
        Map<String, List<TopStockBySectorVO>> stocksListBySectorNameMap = topStocksForEachSectorList.stream()
                .collect(Collectors.groupingBy(TopStockBySectorVO::getSectorName));

        //Each entry in the map represents a Sector, so each iteration should result in a SectorVO object
        stocksListBySectorNameMap.forEach((sectorName, stocksList) -> {
            SectorVO sectorVO = new SectorVO();
            sectorVO.setSectorName(sectorName);

            List<StockVO> topStocksList = new ArrayList<>();
            //Each entry in the list represents a Top Stock, so each iteration should result in a StockVO object and
            //each of them go into the TopStocksList in SectorVO object
            stocksList.forEach(eachStock -> {
                sectorVO.setSectorID(eachStock.getSectorID());

                StockVO stockVO = new StockVO();
                stockVO.setTickerName(eachStock.getTickerName());
                stockVO.setTickerSymbol(eachStock.getTickerSymbol());
                stockVO.setMarketCap(eachStock.getMarketCap());
                topStocksList.add(stockVO);
            });
            sectorVO.setTopStocks(topStocksList);
            finalOutputList.add(sectorVO);

        });
        finalOutputList.sort(Comparator.comparing(SectorVO::getSectorName));
        return finalOutputList;
    }

    public FundamentalVO getFundamentalPriceHistory(String tickerSymbol, LocalDate startDate, LocalDate endDate) {
        List<FundamentalsPriceHistoryVO> fundamentalPriceHistoryList = stocksPriceHistoryRepository.getFundamentalPriceHistory(startDate, endDate, tickerSymbol);
        //Final object to be returned that represents a Stock and its basic Fundamental Details
        FundamentalVO fundamentalVO = new FundamentalVO();

        //List that contains the tradingHistory for the given stock
        List<TradingHistoryVO> tradingHistoryVOList = new ArrayList<>();

        //For each iteration of original list, set Fundamental records into the main Fundamentals object and construct
        // a TradingHistoryVO object and add it to its list
        fundamentalPriceHistoryList.forEach(eachPriceHistoryRecord -> {

            fundamentalVO.setTickerSymbol(eachPriceHistoryRecord.getTickerSymbol());
            fundamentalVO.setTickerName(eachPriceHistoryRecord.getTickerName());
            fundamentalVO.setMarketCap(eachPriceHistoryRecord.getMarketCap());
            fundamentalVO.setCurrentRatio(eachPriceHistoryRecord.getCurrentRatio());

            //Each iteration of this list is a trading History record, so create the corresponding object for it
            TradingHistoryVO tradingHistoryVO = new TradingHistoryVO();
            tradingHistoryVO.setTradingDate(eachPriceHistoryRecord.getTradingDate());
            tradingHistoryVO.setOpenPrice(eachPriceHistoryRecord.getOpenPrice());
            tradingHistoryVO.setClosePrice(eachPriceHistoryRecord.getClosePrice());
            tradingHistoryVO.setHighPrice(eachPriceHistoryRecord.getHighPrice());
            tradingHistoryVO.setLowPrice(eachPriceHistoryRecord.getLowPrice());
            tradingHistoryVOList.add(tradingHistoryVO);
        });
        //Add the tradingHistory list to the main Fundamentals object
        fundamentalVO.setTradingHistory(tradingHistoryVOList);

        //Order priceHistory data for that stock by Trading Date desc
        fundamentalVO.getTradingHistory().sort(Comparator.comparing(TradingHistoryVO::getTradingDate).reversed());
        return fundamentalVO;
    }

    public List<StockFundamentals> getTopNStocksNativeSQL(int num) {
        return stockFundamentalsRepository.getTopNStocksSQL(num);
    }

    public List<StockFundamentals> getTopNStocksJPQL(int num) {
        return stockFundamentalsDAO.getTopNStocksJPQL(num);
    }

    public List<StockFundamentals> getTopNStocksCriteria(int num) {
        return stockFundamentalsDAO.getTopNStocksCriteriaAPI(num);
    }

    public List<StockFundamentals> getNonNullCurrentRatioStocks() {
        return stockFundamentalsRepository.getNonNullCurrentRatioStocks();
    }


    public List<StockFundamentals> getTopNPerformingStocks(LocalDate fromDate, LocalDate toDate, int num){
        List<StockFundamentals> allStocksList = getAllStocksWithCumulativeReturn(fromDate, toDate);

        List<StockFundamentals> finalOutputList = allStocksList.stream()
                .filter(stockFundamentals -> stockFundamentals.getCumulativeReturn() != null)
                .sorted(Comparator.comparing(StockFundamentals::getCumulativeReturn).reversed())
                .limit(num)
                .toList();

        return finalOutputList;
    }

    public List<SubSectorVO> getTopPerformingStocksEachSubSector(int num, LocalDate fromDate, LocalDate toDate){
        List<StockFundamentals> allStocksWithCumulativeReturnList = getAllStocksWithCumulativeReturn(fromDate, toDate);

        Map<String, List<StockFundamentals>> stocksListBySubSectorNameMap = allStocksWithCumulativeReturnList.stream()
                .collect(Collectors.groupingBy(StockFundamentals::getSubSectorName));

        List<SubSectorVO> finalOutputList = new ArrayList<>();

        stocksListBySubSectorNameMap.forEach((subSectorName, stocksList) -> {
            List<StockFundamentals> topStocksList = stocksList.stream()
                    .filter(stockFundamentals -> stockFundamentals.getCumulativeReturn() != null)
                    .sorted(Comparator.comparing(StockFundamentals::getCumulativeReturn).reversed())
                    .limit(num)
                    .toList();

            SubSectorVO subSectorVO = new SubSectorVO();

            subSectorVO.setSubSectorName(subSectorName);
            List<StockVO> topStocks = new ArrayList<>();

            topStocksList.forEach(topStock -> {
                subSectorVO.setSubSectorID(topStock.getSubSectorID());
                subSectorVO.setSectorName(topStock.getSectorName());

                StockVO stockVO = new StockVO();
                stockVO.setTickerName(topStock.getTickerName());
                stockVO.setTickerSymbol(topStock.getTickerSymbol());
                stockVO.setCumulativeReturn(topStock.getCumulativeReturn());
                stockVO.setMarketCap(topStock.getMarketCap());
                topStocks.add(stockVO);
            });
            subSectorVO.setTopStocks(topStocks);
            finalOutputList.add(subSectorVO);
        });
        finalOutputList.sort(Comparator.comparing(SubSectorVO::getSubSectorName));
        return finalOutputList;
    }

    /**
     * Method that returns List of all Stock Fundamental entities along with their cumulative returns for the
     * requested time Period
     */
    private List<StockFundamentals> getAllStocksWithCumulativeReturn(LocalDate fromDate, LocalDate toDate) {
        List<StockFundamentals> allStocksList = stockFundamentalsRepository.findAll();

        List<String> allTickerSymbolsList = allStocksList.stream()
                .map(stockFundamentals -> stockFundamentals.getTickerSymbol())
                .toList();

        LOGGER.info("Sent {} of stocks to the Cumulative Return endpoint of the Calculations API", allTickerSymbolsList.size());

        CumulativeReturnRequestVO requestVO = new CumulativeReturnRequestVO();
        requestVO.setTickers(allTickerSymbolsList);

        List<CumulativeReturnResponseVO> cumulativeReturnList = stockCalculationsClient.getCumulativeReturn(fromDate, toDate, requestVO);

        if(cumulativeReturnList==null || cumulativeReturnList.isEmpty() || cumulativeReturnList.size()==0){
            throw new StockException("Calculation API is down");
        }

        //Convert above one-one list to a Map
        Map<String, BigDecimal> cumulativeReturnByTickerMap = cumulativeReturnList.stream()
                .filter(cumulativeReturnResponseVO -> cumulativeReturnResponseVO.getCumulativeReturn()!=null) //Code fix to handle scenario when a null Cumulative Return is returned from API call
                .collect(Collectors.toMap(
                        CumulativeReturnResponseVO::getTickerSymbol,
                        CumulativeReturnResponseVO::getCumulativeReturn
                ));

        LOGGER.info("Received cumulative Return response for {} stocks from the Calculations API ", cumulativeReturnList.size());

        //For each entry in the AllStocksList, set cumulativeReturn into the Entity object by getting cumulative Return value from the earlier map
        allStocksList.forEach(eachStock -> {
            eachStock.setCumulativeReturn(cumulativeReturnByTickerMap.get(eachStock.getTickerSymbol()));
        });
        return allStocksList;
    }
}
