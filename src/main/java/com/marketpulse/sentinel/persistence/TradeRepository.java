package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import java.sql.SQLException;
import java.util.List;

public interface TradeRepository {

    boolean save(MarketEvent event)
            throws SQLException;

    int[] saveBatch(List<MarketEvent> events)
            throws SQLException;

    List<MarketEvent> findLatestBySymbol(
            String symbol,
            int limit
    ) throws SQLException;

    long count() throws SQLException;
}