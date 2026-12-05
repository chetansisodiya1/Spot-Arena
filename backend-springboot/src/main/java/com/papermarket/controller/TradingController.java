package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.ConvertRequest;
import com.papermarket.dto.CreateOrderRequest;
import com.papermarket.common.Errors;
import com.papermarket.common.Page;
import com.papermarket.common.Pagination;
import com.papermarket.service.TradingService;
import com.papermarket.dto.Views;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TradingController {
    private final TradingService trading;

    public TradingController(TradingService trading) {
        this.trading = trading;
    }

    /** Live conversion quote: market rate, 0.5% fee capped at $3. */
    @GetMapping("/convert/quote")
    public Views.ConvertQuote convertQuote(@RequestParam String from,
                                           @RequestParam String to,
                                           @RequestParam BigDecimal amount) {
        validateSymbol(from);
        validateSymbol(to);
        return trading.quoteConvert(from, to, amount);
    }

    @PostMapping("/convert")
    public Views.ConvertReceipt convert(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                        @Valid @RequestBody ConvertRequest dto) {
        return trading.convert(UUID.fromString(user.id()), dto.getFrom(), dto.getTo(), dto.getAmount());
    }

    @PostMapping("/orders")
    public Views.FillReceipt placeOrder(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                        @Valid @RequestBody CreateOrderRequest dto) {
        return trading.placeOrder(UUID.fromString(user.id()), dto);
    }

    @GetMapping("/orders")
    public Views.PagedView<Views.FillView> history(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                                   @RequestParam Map<String, String> query) {
        Pagination pagination = Page.parsePagination(query);
        List<Views.FillView> rows = trading.getHistory(UUID.fromString(user.id()),
                pagination.limit(), pagination.offset());
        return paged(rows, pagination);
    }

    @GetMapping("/orders/open")
    public List<Views.OpenOrderView> openOrders(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return trading.getOpenOrders(UUID.fromString(user.id()));
    }

    @DeleteMapping("/orders/{id}")
    public Map<String, Object> cancelOrder(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                           @PathVariable String id) {
        return trading.cancelOrder(UUID.fromString(user.id()), UUID.fromString(id));
    }

    /** Portfolio, recent fills and open orders in one call (the dashboard's background refresh). */
    @GetMapping("/account")
    public Views.AccountView account(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        UUID userId = UUID.fromString(user.id());
        Pagination pagination = Page.parsePagination(Map.of());
        Views.PortfolioView portfolio = trading.getPortfolio(userId);
        List<Views.FillView> rows = trading.getHistory(userId, pagination.limit(), pagination.offset());
        List<Views.OpenOrderView> openOrders = trading.getOpenOrders(userId);
        return new Views.AccountView(portfolio, paged(rows, pagination), openOrders);
    }

    @GetMapping("/portfolio")
    public Views.PortfolioView portfolio(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return trading.getPortfolio(UUID.fromString(user.id()));
    }

    @PostMapping("/reset")
    public Map<String, Object> reset(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        trading.reset(UUID.fromString(user.id()));
        return Map.of("ok", true);
    }

    private static void validateSymbol(String value) {
        if (value == null || !value.matches("[A-Za-z0-9]{1,20}")) {
            throw Errors.validation("from and to must be 1-20 alphanumeric characters");
        }
    }

    private static <T> Views.PagedView<T> paged(List<T> rows, Pagination pagination) {
        boolean hasMore = rows.size() > pagination.limit();
        List<T> items = hasMore ? rows.subList(0, pagination.limit()) : rows;
        return new Views.PagedView<>(items, pagination.limit(), pagination.offset(), hasMore);
    }
}
