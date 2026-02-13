package io.endeavour.stocks.vo;

import java.util.List;
import java.util.Objects;

public class SubSectorVO {
    private String subSectorName;
    private int subSectorID;
    private String sectorName;

    private List<StockVO> topStocks;

    public String getSubSectorName() {
        return subSectorName;
    }

    public void setSubSectorName(String subSectorName) {
        this.subSectorName = subSectorName;
    }

    public int getSubSectorID() {
        return subSectorID;
    }

    public void setSubSectorID(int subSectorID) {
        this.subSectorID = subSectorID;
    }

    public String getSectorName() {
        return sectorName;
    }

    public void setSectorName(String sectorName) {
        this.sectorName = sectorName;
    }

    public List<StockVO> getTopStocks() {
        return topStocks;
    }

    public void setTopStocks(List<StockVO> topStocks) {
        this.topStocks = topStocks;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        SubSectorVO that = (SubSectorVO) o;
        return getSubSectorID() == that.getSubSectorID();
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getSubSectorID());
    }

    @Override
    public String toString() {
        return "SubSectorVO{" +
                "subSectorName='" + subSectorName + '\'' +
                ", subSectorID=" + subSectorID +
                ", sectorName='" + sectorName + '\'' +
                ", topStocks=" + topStocks +
                '}';
    }
}
