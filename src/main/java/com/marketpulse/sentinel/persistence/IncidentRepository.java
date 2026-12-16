package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.anomaly.AnomalyType;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IncidentRepository {

    boolean save(MarketIncident incident)
        throws SQLException;

    Optional<MarketIncident> findById(UUID incidentId)
        throws SQLException;

    List<MarketIncident> findLatest(int limit)
        throws SQLException;

    List<MarketIncident> findBySymbol(
        String symbol,
        int limit
    ) throws SQLException;

    List<MarketIncident> findByAnomalyType(
        AnomalyType type,
        int limit
    ) throws SQLException;

    long count() throws SQLException;
}