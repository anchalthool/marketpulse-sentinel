package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;
import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.ListResponse;
import com.marketpulse.sentinel.api.dto.TradeResponse;
import com.marketpulse.sentinel.service.TradeService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

@RestController
@RequestMapping(ApiPaths.TRADES)
public class TradeController {

    private final TradeService tradeService;

    public TradeController(
            TradeService tradeService
    ) {
        this.tradeService = tradeService;
    }

    @GetMapping("/{symbol}")
    public ResponseEntity<
            ApiResponse<ListResponse<TradeResponse>>
            > getLatestTrades(

            @PathVariable("symbol")
            String symbol,

            @RequestParam(
                    name = "limit",
                    defaultValue = "" + TradeService.DEFAULT_LIMIT
            )
            int limit

    ) throws SQLException {

        ListResponse<TradeResponse> trades =
                tradeService.getLatestTrades(
                        symbol,
                        limit
                );

        return ResponseEntity.ok(
                ApiResponse.success(trades)
        );
    }
}