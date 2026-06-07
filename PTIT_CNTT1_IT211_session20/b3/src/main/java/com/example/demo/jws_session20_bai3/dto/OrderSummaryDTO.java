package com.example.demo.jws_session20_bai3.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OrderSummaryDTO(
        @JsonProperty("total_spent") double totalSpent,
        @JsonProperty("purchased_items") List<String> purchasedItems
) {
}
