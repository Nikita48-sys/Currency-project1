package entity;

import java.math.BigDecimal;

public class ExchangeRate {
    private int id;
    private Currency basecurrencyid;
    private Currency targetcurrencyid;
    private BigDecimal rate;

    public ExchangeRate(int id, Currency basecurrencyid, Currency targetcurrencyid, BigDecimal rate) {
        this.id = id;
        this.basecurrencyid = basecurrencyid;
        this.targetcurrencyid = targetcurrencyid;
        this.rate = rate;
    }

    public ExchangeRate() {

    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Currency getBasecurrencyid() {
        return basecurrencyid;
    }

    public void setBasecurrencyid(Currency basecurrencyid) {
        this.basecurrencyid = basecurrencyid;
    }

    public Currency getTargetcurrencyid() {
        return targetcurrencyid;
    }

    public void setTargetcurrencyid(Currency targetcurrencyid) {
        this.targetcurrencyid = targetcurrencyid;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    @Override
    public String toString() {
        return "ExchangeRate{" +
                "id=" + id +
                ", basecurrencyid=" + basecurrencyid +
                ", targetcurrencyid=" + targetcurrencyid +
                ", rate=" + rate +
                '}';
    }
}
