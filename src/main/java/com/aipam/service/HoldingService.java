package com.aipam.service;

import com.aipam.dto.HoldingRequest;
import com.aipam.entity.Holding;
import com.aipam.entity.Market;
import com.aipam.repository.HoldingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HoldingService {

    private final HoldingRepository holdingRepository;
    private final MarketDataService marketDataService;

    public List<Holding> getAllHoldings() {
        return holdingRepository.findAll();
    }

    public Holding getHolding(Long id) {
        return holdingRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("持仓不存在: " + id));
    }

    @Transactional
    public Holding createHolding(HoldingRequest request) {
        Market market = Market.valueOf(request.getMarket().toUpperCase());

        Holding holding = new Holding();
        holding.setSymbol(request.getSymbol().trim());
        holding.setName(request.getName().trim());
        holding.setMarket(market);
        holding.setQuantity(request.getQuantity());
        holding.setCostPrice(request.getCostPrice());
        holding.setBuyDate(request.getBuyDate());

        Holding saved = holdingRepository.save(holding);

        // 回补近 30 天历史行情（异步，不阻塞创建请求）
        try {
            marketDataService.backfillHistory(saved.getSymbol(), 30);
        } catch (Exception e) {
            log.warn("回补历史数据失败 {}: {}", saved.getSymbol(), e.getMessage());
        }

        return saved;
    }

    @Transactional
    public Holding updateHolding(Long id, HoldingRequest request) {
        Holding holding = getHolding(id);
        holding.setSymbol(request.getSymbol().trim());
        holding.setName(request.getName().trim());
        holding.setMarket(Market.valueOf(request.getMarket().toUpperCase()));
        holding.setQuantity(request.getQuantity());
        holding.setCostPrice(request.getCostPrice());
        holding.setBuyDate(request.getBuyDate());
        return holdingRepository.save(holding);
    }

    @Transactional
    public void deleteHolding(Long id) {
        if (!holdingRepository.existsById(id)) {
            throw new RuntimeException("持仓不存在: " + id);
        }
        holdingRepository.deleteById(id);
    }
}
