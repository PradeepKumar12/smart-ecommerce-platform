package com.pradeep.ecommerce.seller;

import java.time.LocalDateTime;

public class SellerProfileResponse {
    private final Long id;
    private final Long userId;
    private final String storeName;
    private final SellerStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public SellerProfileResponse(SellerProfile profile) {
        id = profile.getId();
        userId = profile.getUser().getId();
        storeName = profile.getStoreName();
        status = profile.getStatus();
        createdAt = profile.getCreatedAt();
        updatedAt = profile.getUpdatedAt();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getStoreName() { return storeName; }
    public SellerStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
