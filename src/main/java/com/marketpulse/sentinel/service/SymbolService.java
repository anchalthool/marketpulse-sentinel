package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.dto.SymbolResponse;
import com.marketpulse.sentinel.api.exception.InvalidRequestException;
import com.marketpulse.sentinel.api.exception.UnsupportedSymbolException;
import com.marketpulse.sentinel.config.MarketPulseProperties;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class SymbolService {

    private final Set<String> symbols;

    public SymbolService(MarketPulseProperties properties) {

        this.symbols = Set.copyOf(
                Objects.requireNonNull(properties).symbols()
        );
    }

    public List<SymbolResponse> getSymbols() {

        return symbols.stream()
                .sorted()
                .map(SymbolResponse::new)
                .toList();
    }

    public String normalize(String symbol) {

        if (symbol == null || symbol.isBlank()) {

            throw new InvalidRequestException(
                    "Symbol is required"
            );
        }

        return symbol.trim()
                .toUpperCase(Locale.ROOT);
    }

    public boolean isSupported(String symbol) {

        return symbols.contains(normalize(symbol));
    }

    public String requireSupported(String symbol) {

        String normalizedSymbol = normalize(symbol);

        if (!symbols.contains(normalizedSymbol)) {

            throw new UnsupportedSymbolException();
        }

        return normalizedSymbol;
    }
}