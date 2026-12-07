package com.djam.leadsapi.market;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "markets")
public class Market {

    @Id
    @Column(name = "country_code", length = 2, nullable = false)
    private String countryCode;

    @Column(name = "country_name", length = 80, nullable = false)
    private String countryName;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "currency_minor_units", nullable = false)
    private short currencyMinorUnits;

    @Column(name = "dial_prefix", length = 6, nullable = false)
    private String dialPrefix;

    @Column(name = "timezone", length = 50, nullable = false)
    private String timezone;

    @Column(name = "active", nullable = false)
    private boolean active;

    protected Market() {
    }

    public Market(
            String countryCode,
            String countryName,
            String currency,
            short currencyMinorUnits,
            String dialPrefix,
            String timezone,
            boolean active) {
        this.countryCode = countryCode;
        this.countryName = countryName;
        this.currency = currency;
        this.currencyMinorUnits = currencyMinorUnits;
        this.dialPrefix = dialPrefix;
        this.timezone = timezone;
        this.active = active;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public String getCountryName() {
        return countryName;
    }

    public String getCurrency() {
        return currency;
    }

    public short getCurrencyMinorUnits() {
        return currencyMinorUnits;
    }

    public String getDialPrefix() {
        return dialPrefix;
    }

    public String getTimezone() {
        return timezone;
    }

    public boolean isActive() {
        return active;
    }
}
