package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.dto.ListResponse;
import com.marketpulse.sentinel.api.dto.TradeResponse;
import com.marketpulse.sentinel.api.exception.InvalidRequestException;
import com.marketpulse.sentinel.api.mapper.TradeMapper;
import com.marketpulse.sentinel.persistence.TradeRepository;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

@Service
public class TradeService {

    public static final int DEFAULT_LIMIT = 100;

    public static final int MAX_LIMIT = 1000;

    private final SymbolService symbolService;

    private final ObjectProvider<TradeRepository>
            repositoryProvider;

    public TradeService(
            SymbolService symbolService,
            ObjectProvider<TradeRepository> repositoryProvider
    ) {

        this.symbolService = symbolService;

        this.repositoryProvider = repositoryProvider;
    }

    public ListResponse<TradeResponse> getLatestTrades(
            String symbol,
            int limit
    ) throws SQLException {

        String normalizedSymbol =
                symbolService.requireSupported(symbol);

        validateLimit(limit);

        TradeRepository repository =
                repositoryProvider.getObject();

        List<TradeResponse> trades =
                repository.findLatestBySymbol(
                                normalizedSymbol,
                                limit
                        )
                        .stream()
                        .map(TradeMapper::toResponse)
                        .toList();

        return ListResponse.of(trades, limit);
    }

    private void validateLimit(int limit) {

        if (limit < 1 || limit > MAX_LIMIT) {

            throw new InvalidRequestException(
                    "Trade limit must be between 1 and "
                            + MAX_LIMIT
            );
        }
    }
}