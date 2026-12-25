package com.farmermanagement.marketprice.service;

import com.farmermanagement.audit.service.AuditService;
import com.farmermanagement.auth.entity.RoleName;
import com.farmermanagement.common.exception.BusinessRuleException;
import com.farmermanagement.common.exception.ResourceNotFoundException;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.location.entity.Region;
import com.farmermanagement.location.entity.Woreda;
import com.farmermanagement.location.entity.Zone;
import com.farmermanagement.location.repository.KebeleRepository;
import com.farmermanagement.location.repository.RegionRepository;
import com.farmermanagement.location.repository.WoredaRepository;
import com.farmermanagement.location.repository.ZoneRepository;
import com.farmermanagement.marketprice.dto.MarketDtos.*;
import com.farmermanagement.marketprice.entity.MarketPrice;
import com.farmermanagement.marketprice.entity.MarketPriceHistory;
import com.farmermanagement.marketprice.entity.PriceSuggestion;
import com.farmermanagement.marketprice.entity.PriceSuggestionStatus;
import com.farmermanagement.marketprice.repository.MarketPriceHistoryRepository;
import com.farmermanagement.marketprice.repository.MarketPriceRepository;
import com.farmermanagement.marketprice.repository.PriceSuggestionRepository;
import com.farmermanagement.security.AccessScopeService;
import com.farmermanagement.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MarketPriceService {

    private final MarketPriceRepository priceRepository;
    private final MarketPriceHistoryRepository historyRepository;
    private final PriceSuggestionRepository suggestionRepository;
    private final RegionRepository regionRepository;
    private final ZoneRepository zoneRepository;
    private final WoredaRepository woredaRepository;
    private final KebeleRepository kebeleRepository;
    private final AccessScopeService scopeService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public MarketPriceResponse createPrice(CreateMarketPriceRequest req) {
        Region region = req.regionId() != null
                ? regionRepository.findById(req.regionId())
                .orElseThrow(() -> new ResourceNotFoundException("Region not found: " + req.regionId()))
                : null;
        Woreda woreda = req.woredaId() != null
                ? woredaRepository.findById(req.woredaId())
                .orElseThrow(() -> new ResourceNotFoundException("Woreda not found: " + req.woredaId()))
                : null;

        String currency = (req.currency() != null && !req.currency().isBlank()) ? req.currency() : "ETB";
        MarketPrice saved = priceRepository.save(MarketPrice.builder()
                .itemName(req.itemName())
                .category(req.category())
                .unit(req.unit())
                .price(req.price())
                .currency(currency)
                .region(region)
                .woreda(woreda)
                .updatedBy(securityUtils.currentUser())
                .build());

        auditService.log("CREATE", "market_prices", saved.getId(), null,
                Map.of("itemName", saved.getItemName(), "price", saved.getPrice(), "currency", saved.getCurrency()));
        return toPriceResponse(saved);
    }

    @Transactional
    public MarketPriceResponse updatePrice(UUID id, UpdateMarketPriceRequest req) {
        MarketPrice price = priceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Market price not found: " + id));
        BigDecimal oldPrice = price.getPrice();
        price.setPrice(req.newPrice());
        price.setUpdatedBy(securityUtils.currentUser());
        MarketPrice saved = priceRepository.save(price);

        historyRepository.save(MarketPriceHistory.builder()
                .marketPrice(saved)
                .oldPrice(oldPrice)
                .newPrice(req.newPrice())
                .changedBy(securityUtils.currentUser())
                .changedAt(LocalDateTime.now())
                .reason(req.reason())
                .build());

        auditService.log("UPDATE_PRICE", "market_prices", id,
                Map.of("price", oldPrice), Map.of("price", req.newPrice()));
        return toPriceResponse(saved);
    }

    public void rejectDeleteCurrentPrice() {
        throw new BusinessRuleException("Current market prices can be updated but cannot be deleted");
    }

    @Transactional
    public void deletePriceHistory(UUID historyId) {
        MarketPriceHistory history = historyRepository.findById(historyId)
                .orElseThrow(() -> new ResourceNotFoundException("Market price history not found: " + historyId));
        auditService.log("DELETE_PRICE_HISTORY", "market_price_history", historyId,
                Map.of("newPrice", history.getNewPrice()), null);
        historyRepository.delete(history);
    }

    @Transactional(readOnly = true)
    public List<MarketPriceResponse> listPrices(UUID regionId, UUID woredaId) {
        List<MarketPrice> rows;
        if (woredaId != null) {
            rows = priceRepository.findByWoredaId(woredaId);
            if (regionId != null) {
                rows = rows.stream()
                        .filter(p -> p.getRegion() != null && regionId.equals(p.getRegion().getId()))
                        .toList();
            }
        } else if (regionId != null) {
            rows = priceRepository.findByRegionId(regionId);
        } else {
            rows = priceRepository.findAll();
        }
        return rows.stream().map(this::toPriceResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MarketPriceHistoryResponse> listHistory(UUID priceId) {
        return historyRepository.findByMarketPriceIdOrderByChangedAtDesc(priceId).stream()
                .map(h -> new MarketPriceHistoryResponse(
                        h.getId(), priceId, h.getOldPrice(), h.getNewPrice(),
                        h.getChangedBy() != null ? h.getChangedBy().getId() : null,
                        h.getChangedAt(), h.getReason()))
                .toList();
    }

    @Transactional
    public PriceSuggestionResponse submitSuggestion(CreatePriceSuggestionRequest req) {
        UUID effectiveKebeleId = req.kebeleId();
        if (!securityUtils.hasRole(RoleName.SUPER_ADMIN) && securityUtils.hasRole(RoleName.DA)) {
            if (effectiveKebeleId != null) {
                scopeService.assertCanManageKebele(effectiveKebeleId);
            } else {
                effectiveKebeleId = scopeService.requireAssignedKebeleForCurrentDa();
            }
        }
        Kebele kebele = effectiveKebeleId != null
                ? kebeleRepository.findById(effectiveKebeleId)
                .orElseThrow(() -> new ResourceNotFoundException("Kebele not found: " + req.kebeleId()))
                : null;
        PriceSuggestion saved = suggestionRepository.save(PriceSuggestion.builder()
                .itemName(req.itemName())
                .category(req.category())
                .unit(req.unit())
                .suggestedPrice(req.suggestedPrice())
                .suggestedBy(securityUtils.currentUser())
                .kebele(kebele)
                .status(PriceSuggestionStatus.PENDING)
                .build());
        return toSuggestionResponse(saved);
    }

    @Transactional
    public PriceSuggestionResponse reviewSuggestion(UUID suggestionId, ReviewPriceSuggestionRequest req) {
        if (req.status() == PriceSuggestionStatus.PENDING) {
            throw new BusinessRuleException("Review status must be APPROVED or REJECTED");
        }
        PriceSuggestion suggestion = suggestionRepository.findById(suggestionId)
                .orElseThrow(() -> new ResourceNotFoundException("Price suggestion not found: " + suggestionId));
        if (suggestion.getStatus() != PriceSuggestionStatus.PENDING) {
            throw new BusinessRuleException("Price suggestion has already been reviewed");
        }
        suggestion.setStatus(req.status());
        suggestion.setAdminComment(req.adminComment());
        suggestion.setReviewedBy(securityUtils.currentUser());
        suggestion.setReviewedAt(LocalDateTime.now());
        PriceSuggestion saved = suggestionRepository.save(suggestion);
        auditService.log("REVIEW_PRICE_SUGGESTION", "price_suggestions", suggestionId,
                Map.of("status", "PENDING"), Map.of("status", req.status().name()));
        return toSuggestionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PriceSuggestionResponse> listSuggestions(PriceSuggestionStatus status) {
        List<PriceSuggestion> rows = status != null ? suggestionRepository.findByStatus(status) : suggestionRepository.findAll();
        return rows.stream().map(this::toSuggestionResponse).toList();
    }

    @Transactional(readOnly = true)
    public MarketAnalysisResponse analyzePrice(AnalyzeMarketPriceRequest req) {
        MarketPrice existing = req.marketPriceId() != null
                ? priceRepository.findById(req.marketPriceId()).orElse(null)
                : null;

        Woreda woreda = req.woredaId() != null
                ? woredaRepository.findById(req.woredaId()).orElse(null)
                : (existing != null ? existing.getWoreda() : null);
        Zone zone = req.zoneId() != null
                ? zoneRepository.findById(req.zoneId()).orElse(null)
                : (woreda != null ? woreda.getZone() : null);
        Region region = req.regionId() != null
                ? regionRepository.findById(req.regionId()).orElse(null)
                : (zone != null ? zone.getRegion() : (existing != null ? existing.getRegion() : null));

        String itemKey = req.itemName().trim().toLowerCase(Locale.ROOT);
        String catKey = req.category() != null ? req.category().trim().toUpperCase(Locale.ROOT) : "";
        String unitKey = req.unit().trim().toLowerCase(Locale.ROOT);

        List<String> factors = new ArrayList<>();
        double weightedSum = 0.0;
        double weightTotal = 0.0;
        int officialMatches = 0;

        String targetCurrency = (existing != null && existing.getCurrency() != null && !existing.getCurrency().isBlank())
                ? existing.getCurrency().trim().toUpperCase(Locale.ROOT)
                : "ETB";

        for (MarketPrice p : priceRepository.findAll()) {
            if (p.getPrice() == null || p.getItemName() == null) {
                continue;
            }
            String pCurrency = (p.getCurrency() == null || p.getCurrency().isBlank())
                    ? "ETB"
                    : p.getCurrency().trim().toUpperCase(Locale.ROOT);
            if (!pCurrency.equals(targetCurrency)) {
                continue;
            }
            String pItem = p.getItemName().trim().toLowerCase(Locale.ROOT);
            boolean exactItem = pItem.equals(itemKey);
            boolean fuzzyItem = !exactItem && (pItem.contains(itemKey) || itemKey.contains(pItem));
            if (!exactItem && !fuzzyItem) {
                continue;
            }
            double unitFactor = unitConversionFactor(p.getUnit(), unitKey);
            if (unitFactor <= 0) {
                continue;
            }
            double converted = p.getPrice().doubleValue() * unitFactor;
            double weight = exactItem ? 2.0 : 1.0;
            if (woreda != null && p.getWoreda() != null && p.getWoreda().getId().equals(woreda.getId())) {
                weight += 3.0;
            } else if (zone != null && p.getWoreda() != null && p.getWoreda().getZone() != null
                    && p.getWoreda().getZone().getId().equals(zone.getId())) {
                weight += 2.0;
            } else if (region != null && p.getRegion() != null && p.getRegion().getId().equals(region.getId())) {
                weight += 1.2;
            }
            weightedSum += converted * weight;
            weightTotal += weight;
            officialMatches++;
        }

        if (officialMatches > 0) {
            factors.add("Matched " + officialMatches + " official Ethiopian market record(s) normalized to " + req.unit() + ".");
        }

        int suggestionMatches = 0;
        for (PriceSuggestion s : suggestionRepository.findAll()) {
            if (s.getSuggestedPrice() == null || s.getItemName() == null || s.getStatus() == PriceSuggestionStatus.REJECTED) {
                continue;
            }
            String sItem = s.getItemName().trim().toLowerCase(Locale.ROOT);
            if (!sItem.equals(itemKey) && !sItem.contains(itemKey) && !itemKey.contains(sItem)) {
                continue;
            }
            double unitFactor = unitConversionFactor(s.getUnit(), unitKey);
            if (unitFactor <= 0) {
                continue;
            }
            double converted = s.getSuggestedPrice().doubleValue() * unitFactor;
            double weight = s.getStatus() == PriceSuggestionStatus.APPROVED ? 1.5 : 0.8;
            if (woreda != null && s.getKebele() != null && s.getKebele().getWoreda() != null
                    && s.getKebele().getWoreda().getId().equals(woreda.getId())) {
                weight += 1.5;
            }
            weightedSum += converted * weight;
            weightTotal += weight;
            suggestionMatches++;
        }
        if (suggestionMatches > 0) {
            factors.add("Included " + suggestionMatches + " local DA price report(s).");
        }

        double basePrice;
        String confidence;
        if (weightTotal > 0) {
            basePrice = weightedSum / weightTotal;
            confidence = officialMatches >= 2 || (officialMatches >= 1 && suggestionMatches >= 1) ? "HIGH" : "MEDIUM";
        } else if (req.currentPrice() != null && req.currentPrice().doubleValue() > 0) {
            basePrice = req.currentPrice().doubleValue();
            confidence = "MEDIUM";
            factors.add("Used current item price (" + req.currentPrice() + " ETB) as baseline.");
        } else {
            basePrice = ethiopianBaselinePrice(itemKey, catKey, unitKey);
            confidence = "BASELINE";
            factors.add("Derived from Ethiopian agricultural commodity baseline for " + req.itemName() + " (" + req.unit() + ").");
        }

        double trendRate = 0.0;
        if (existing != null) {
            List<MarketPriceHistory> hist = historyRepository.findByMarketPriceIdOrderByChangedAtDesc(existing.getId());
            if (!hist.isEmpty()) {
                double sumPct = 0.0;
                int count = 0;
                for (int i = 0; i < Math.min(3, hist.size()); i++) {
                    MarketPriceHistory h = hist.get(i);
                    if (h.getOldPrice() != null && h.getNewPrice() != null && h.getOldPrice().doubleValue() > 0) {
                        double pct = (h.getNewPrice().doubleValue() - h.getOldPrice().doubleValue()) / h.getOldPrice().doubleValue();
                        sumPct += pct;
                        count++;
                    }
                }
                if (count > 0) {
                    trendRate = Math.max(-0.10, Math.min(0.12, (sumPct / count) * 0.5));
                    factors.add(String.format(Locale.ROOT, "Recent price history trend adjustment: %+.1f%%.", trendRate * 100));
                }
            }
        }

        double locationAdj = 0.0;
        String locationDesc = buildLocationLabel(region, zone, woreda);
        if (region != null) {
            String rName = region.getName().toLowerCase(Locale.ROOT);
            if (rName.contains("addis") || rName.contains("dire")) {
                locationAdj = 0.05;
            } else if (rName.contains("afar") || rName.contains("somali") || rName.contains("gambela")) {
                locationAdj = 0.03;
            } else if (rName.contains("oromia") || rName.contains("amhara")) {
                locationAdj = (woreda != null ? -0.01 : 0.01);
            }
        }
        if (locationDesc != null) {
            factors.add(String.format(Locale.ROOT, "Location scope (%s): %+.1f%% market differential.", locationDesc, locationAdj * 100));
        } else {
            factors.add("Location scope: National Ethiopian market average.");
        }

        int month = LocalDate.now().getMonthValue();
        double seasonalAdj = (month == 11 || month == 12 || month == 1) ? -0.02
                : (month >= 5 && month <= 8) ? 0.04
                : 0.015;
        String seasonLabel = (month == 11 || month == 12 || month == 1) ? "Meher Harvest (-2.0%)"
                : (month >= 5 && month <= 8) ? "Kiremt/Lean Season (+4.0%)"
                : "Post-Harvest / Belg (+1.5%)";
        factors.add("Ethiopian seasonal factor (" + seasonLabel + ").");

        double rawSuggested = Math.max(1.0, basePrice * (1.0 + trendRate + locationAdj + seasonalAdj));
        BigDecimal suggested = roundSmart(rawSuggested);
        BigDecimal minEstimate = roundSmart(rawSuggested * 0.94);
        BigDecimal maxEstimate = roundSmart(rawSuggested * 1.06);

        String summary = String.format(Locale.ROOT,
                "Recommended %s ETB per %s%s (range %s – %s ETB).",
                suggested.toPlainString(),
                req.unit(),
                locationDesc != null ? " for " + locationDesc : "",
                minEstimate.toPlainString(),
                maxEstimate.toPlainString());

        return new MarketAnalysisResponse(suggested, minEstimate, maxEstimate, "ETB", confidence, summary, factors);
    }

    private String buildLocationLabel(Region region, Zone zone, Woreda woreda) {
        List<String> parts = new ArrayList<>();
        if (region != null) parts.add(region.getName());
        if (zone != null) parts.add(zone.getName());
        if (woreda != null) parts.add(woreda.getName());
        return parts.isEmpty() ? null : String.join(" / ", parts);
    }

    private double unitConversionFactor(String fromUnit, String toUnit) {
        if (fromUnit == null || toUnit == null) return 1.0;
        String f = fromUnit.trim().toLowerCase(Locale.ROOT);
        String t = toUnit.trim().toLowerCase(Locale.ROOT);
        if (f.equals(t)) return 1.0;
        if (f.equals("quintal") && t.equals("kg")) return 0.01;
        if (f.equals("kg") && t.equals("quintal")) return 100.0;
        if (f.equals("ton") && t.equals("kg")) return 0.001;
        if (f.equals("kg") && t.equals("ton")) return 1000.0;
        if (f.equals("ton") && t.equals("quintal")) return 10.0;
        if (f.equals("quintal") && t.equals("ton")) return 0.1;
        return -1.0;
    }

    private double ethiopianBaselinePrice(String itemKey, String catKey, String unitKey) {
        double perKgOrUnit;
        if (itemKey.contains("teff") && itemKey.contains("white")) {
            perKgOrUnit = 105.0;
        } else if (itemKey.contains("teff")) {
            perKgOrUnit = 88.0;
        } else if (itemKey.contains("coffee")) {
            perKgOrUnit = 620.0;
        } else if (itemKey.contains("sesame")) {
            perKgOrUnit = 145.0;
        } else if (itemKey.contains("honey")) {
            perKgOrUnit = 720.0;
        } else if (itemKey.contains("wheat")) {
            perKgOrUnit = 62.0;
        } else if (itemKey.contains("maize") || itemKey.contains("corn")) {
            perKgOrUnit = 46.0;
        } else if (itemKey.contains("sorghum")) {
            perKgOrUnit = 48.0;
        } else if (itemKey.contains("barley")) {
            perKgOrUnit = 58.0;
        } else if (itemKey.contains("onion")) {
            perKgOrUnit = 95.0;
        } else if (itemKey.contains("tomato")) {
            perKgOrUnit = 75.0;
        } else if (itemKey.contains("potato")) {
            perKgOrUnit = 52.0;
        } else if (itemKey.contains("ox") || itemKey.contains("bull")) {
            return 65000.0;
        } else if (itemKey.contains("cow")) {
            return 52000.0;
        } else if (itemKey.contains("goat") || itemKey.contains("sheep")) {
            return 9500.0;
        } else if (itemKey.contains("chicken") || itemKey.contains("poultry")) {
            return 850.0;
        } else if (itemKey.contains("milk")) {
            return 85.0;
        } else if (itemKey.contains("butter")) {
            perKgOrUnit = 950.0;
        } else if (catKey.contains("LIVESTOCK")) {
            return 35000.0;
        } else if (catKey.contains("BEEKEEP")) {
            perKgOrUnit = unitKey.contains("hive") ? 3500.0 : 700.0;
        } else if (catKey.contains("CASH")) {
            perKgOrUnit = 450.0;
        } else {
            perKgOrUnit = 75.0;
        }
        if (unitKey.equals("quintal")) return perKgOrUnit * 100.0;
        if (unitKey.equals("ton")) return perKgOrUnit * 1000.0;
        return perKgOrUnit;
    }

    private BigDecimal roundSmart(double val) {
        if (val >= 500.0) {
            long rounded = Math.round(val / 5.0) * 5L;
            return BigDecimal.valueOf(rounded).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP);
    }

    private MarketPriceResponse toPriceResponse(MarketPrice p) {
        return new MarketPriceResponse(
                p.getId(), p.getItemName(), p.getCategory(), p.getUnit(), p.getPrice(), p.getCurrency(),
                p.getRegion() != null ? p.getRegion().getId() : null,
                p.getWoreda() != null ? p.getWoreda().getId() : null,
                p.getUpdatedBy() != null ? p.getUpdatedBy().getId() : null,
                p.getUpdatedAt()
        );
    }

    private PriceSuggestionResponse toSuggestionResponse(PriceSuggestion s) {
        return new PriceSuggestionResponse(
                s.getId(), s.getItemName(), s.getCategory(), s.getUnit(), s.getSuggestedPrice(),
                s.getSuggestedBy() != null ? s.getSuggestedBy().getId() : null,
                s.getKebele() != null ? s.getKebele().getId() : null,
                s.getStatus(), s.getAdminComment(),
                s.getReviewedBy() != null ? s.getReviewedBy().getId() : null,
                s.getCreatedAt(), s.getReviewedAt()
        );
    }
}
