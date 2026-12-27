package com.campus.stock.entity;

import java.util.Date;

/** 股票基础信息（stock 表）。 */
public class Stock {
    private String code;
    private String name;
    private Integer market;     // 1=沪 0=深
    private String industry;
    private Integer hs300;      // is_hs300
    private Date updatedAt;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getMarket() {
        return market;
    }

    public void setMarket(Integer market) {
        this.market = market;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public Integer getHs300() {
        return hs300;
    }

    public void setHs300(Integer hs300) {
        this.hs300 = hs300;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
}
