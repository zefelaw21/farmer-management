package com.farmermanagement.marketprice.controller;

import com.farmermanagement.marketprice.dto.MarketDtos.*;
import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import com.farmermanagement.marketprice.service.MarketPriceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MarketPriceController {

    private final MarketPriceService marketPriceService;

    @PostMapping("/market-prices")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MarketPriceResponse> createPrice(@Valid @RequestBody CreateMarketPriceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(marketPriceService.createPrice(request));
    }

    @PutMapping("/market-prices/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MarketPriceResponse> updatePrice(@PathVariable UUID id,
                                                           @Valid @RequestBody UpdateMarketPriceRequest request) {
        return ResponseEntity.ok(marketPriceService.updatePrice(id, request));
    }

    @DeleteMapping("/market-prices/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> deleteCurrentPrice(@PathVariable UUID id) {
        marketPriceService.rejectDeleteCurrentPrice();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/market-prices/history/{historyId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> deletePriceHistory(@PathVariable UUID historyId) {
        marketPriceService.deletePriceHistory(historyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/market-prices")
    public ResponseEntity<List<MarketPriceResponse>> listPrices(@RequestParam(required = false) UUID regionId,
                                                                @RequestParam(required = false) UUID woredaId) {
        return ResponseEntity.ok(marketPriceService.listPrices(regionId, woredaId));
    }

    @GetMapping("/market-prices/{id}/history")
    public ResponseEntity<List<MarketPriceHistoryResponse>> listHistory(@PathVariable UUID id) {
        return ResponseEntity.ok(marketPriceService.listHistory(id));
    }

    @PostMapping("/price-suggestions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<PriceSuggestionResponse> submitSuggestion(
            @Valid @RequestBody CreatePriceSuggestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(marketPriceService.submitSuggestion(request));
    }

    @PatchMapping("/price-suggestions/{id}/review")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<PriceSuggestionResponse> reviewSuggestion(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewPriceSuggestionRequest request) {
        return ResponseEntity.ok(marketPriceService.reviewSuggestion(id, request));
    }

    @GetMapping("/price-suggestions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<List<PriceSuggestionResponse>> listSuggestions(
            @RequestParam(required = false) PriceSuggestionStatus status) {
        return ResponseEntity.ok(marketPriceService.listSuggestions(status));
    }

    @PostMapping("/market-prices/analyze")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<MarketAnalysisResponse> analyzePrice(@Valid @RequestBody AnalyzeMarketPriceRequest request) {
        return ResponseEntity.ok(marketPriceService.analyzePrice(request));
    }
}
