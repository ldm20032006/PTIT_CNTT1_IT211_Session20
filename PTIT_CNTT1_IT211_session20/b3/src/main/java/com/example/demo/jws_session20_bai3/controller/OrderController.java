package com.example.demo.jws_session20_bai3.controller;

import com.example.demo.jws_session20_bai3.dto.OrderSummaryDTO;
import com.example.demo.jws_session20_bai3.service.OrderSummaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/orders")
public class OrderController {

    private final OrderSummaryService orderSummaryService;

    public OrderController(OrderSummaryService orderSummaryService) {
        this.orderSummaryService = orderSummaryService;
    }

    @GetMapping("/my-summary")
    public OrderSummaryDTO mySummary() {
        return orderSummaryService.getMySummary();
    }
}
