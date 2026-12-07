package com.djam.leadsapi.market;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketRepository extends JpaRepository<Market, String> {

    List<Market> findByActiveTrueOrderByCountryCodeAsc();

    Optional<Market> findByCountryCodeAndActiveTrue(String countryCode);
}
