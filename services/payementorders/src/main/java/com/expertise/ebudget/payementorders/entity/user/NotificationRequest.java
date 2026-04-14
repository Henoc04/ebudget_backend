package com.expertise.ebudget.payementorders.entity.user;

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
    private String type;
    private String category;
    private String link;
}
