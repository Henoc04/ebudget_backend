package com.expertise.ebudget.budget.entity.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {
    private String recipientUsername;
    private String title;
    private String message;
    private String type;     // INFO, WARNING, SUCCESS, ERROR
    private String category; // BUDGET, ORDER, WIRE_TRANSFER, RECIPE, SYSTEM
    private String link;
}
