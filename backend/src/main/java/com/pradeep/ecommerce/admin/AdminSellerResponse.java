package com.pradeep.ecommerce.admin;

import com.pradeep.ecommerce.seller.SellerProfile;
import com.pradeep.ecommerce.seller.SellerStatus;

public class AdminSellerResponse {
    private final Long userId;
    private final String email;
    private final String storeName;
    private final SellerStatus status;
    private final Boolean enabled;

    public AdminSellerResponse(SellerProfile profile) {
        userId = profile.getUser().getId();
        email = profile.getUser().getEmail();
        storeName = profile.getStoreName();
        status = profile.getStatus();
        enabled = Boolean.TRUE.equals(profile.getUser().getEnabled());
    }

    public Long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getStoreName() { return storeName; }
    public SellerStatus getStatus() { return status; }
    public Boolean getEnabled() { return enabled; }
}
