package com.papermarket.service.impl;

import com.papermarket.common.Errors;
import com.papermarket.dto.Views;
import com.papermarket.entity.Fill;
import com.papermarket.entity.Position;
import com.papermarket.entity.StrategyTag;
import com.papermarket.repository.FillRepository;
import com.papermarket.repository.PositionRepository;
import com.papermarket.repository.StrategyTagRepository;
import com.papermarket.repository.UserRepository;
import com.papermarket.service.MarketService;
import com.papermarket.service.TagsService;
import com.papermarket.util.TradingMath;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TagsServiceImpl implements TagsService {
    private final StrategyTagRepository tags;
    private final FillRepository fills;
    private final PositionRepository positions;
    private final MarketService market;
    private final UserRepository users;

    public TagsServiceImpl(StrategyTagRepository tags, FillRepository fills,
                       PositionRepository positions, MarketService market,
                       UserRepository users) {
        this.tags = tags;
        this.fills = fills;
        this.positions = positions;
        this.market = market;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<Views.StrategyTagView> list(UUID userId) {
        return tags.findByUser_IdOrderByCreatedAtAsc(userId).stream()
                .map(tag -> new Views.StrategyTagView(tag.id.toString(), tag.name, tag.color))
                .toList();
    }

    @Transactional
    public Views.StrategyTagView create(UUID userId, String name, String color) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            throw Errors.validation("Tag name is required");
        }
        StrategyTag tag = new StrategyTag();
        tag.user = users.getReferenceById(userId);
        tag.name = trimmed;
        tag.color = color == null || color.isBlank() ? "#f5b840" : color;
        try {
            StrategyTag saved = tags.saveAndFlush(tag);
            return new Views.StrategyTagView(saved.id.toString(), saved.name, saved.color);
        } catch (DataIntegrityViolationException e) {
            throw Errors.validation("A tag with that name already exists");
        }
    }

    @Transactional
    public void remove(UUID userId, UUID id) {
        StrategyTag tag = tags.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> Errors.notFound("Tag not found"));
        tags.delete(tag);
    }

    @Transactional(readOnly = true)
    public List<Views.TagStatsView> stats(UUID userId) {
        List<StrategyTag> userTags = tags.findByUser_IdOrderByCreatedAtAsc(userId);
        List<Fill> fillRows = fills.findForTagStats(userId);
        List<Position> positionRows = positions.findByUser_IdAndStatus(userId, "OPEN");

        List<Views.TagStatsView> result = new ArrayList<>(userTags.size());
        for (StrategyTag tag : userTags) {
            long trades = 0;
            long wins = 0;
            BigDecimal realized = BigDecimal.ZERO;
            for (Fill fill : fillRows) {
                if (fill.order == null || fill.order.strategyTag == null
                        || !fill.order.strategyTag.id.equals(tag.id)) {
                    continue;
                }
                trades++;
                BigDecimal pnl = fill.realizedPnl == null ? BigDecimal.ZERO : fill.realizedPnl;
                realized = realized.add(pnl);
                if (pnl.signum() > 0) {
                    wins++;
                }
            }

            BigDecimal unrealized = BigDecimal.ZERO;
            for (Position position : positionRows) {
                if (position.strategyTag == null || !position.strategyTag.id.equals(tag.id)) {
                    continue;
                }
                Views.Ticker ticker = market.getTicker(position.asset.symbol);
                if (ticker == null) {
                    continue;
                }
                unrealized = unrealized.add(TradingMath.unrealizedPnl(position.averageEntryPrice,
                        BigDecimal.valueOf(ticker.price()), position.quantity, position.direction));
            }

            result.add(new Views.TagStatsView(tag.id.toString(), tag.name, tag.color, trades, wins,
                    realized.doubleValue(), unrealized.doubleValue()));
        }
        return result;
    }
}
