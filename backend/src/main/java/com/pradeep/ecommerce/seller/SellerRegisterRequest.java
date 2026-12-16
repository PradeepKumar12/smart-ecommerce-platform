package com.pradeep.ecommerce.seller;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import com.pradeep.ecommerce.user.RegisterUserRequest;

public class SellerRegisterRequest extends RegisterUserRequest {

    @NotBlank(message = "Store name is required")
    @Size(min = 2, max = 150, message = "Store name must contain between 2 and 150 characters")
    private String storeName;

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }
}
