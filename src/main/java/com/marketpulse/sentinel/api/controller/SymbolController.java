package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;
import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.SymbolResponse;
import com.marketpulse.sentinel.service.SymbolService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.SYMBOLS)
public class SymbolController {

    private final SymbolService symbolService;

    public SymbolController(
            SymbolService symbolService
    ) {
        this.symbolService = symbolService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SymbolResponse>>>
            getSymbols() {

        List<SymbolResponse> symbols =
                symbolService.getSymbols();

        return ResponseEntity.ok(
                ApiResponse.success(symbols)
        );
    }
}