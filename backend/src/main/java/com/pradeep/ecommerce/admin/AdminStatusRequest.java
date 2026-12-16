package com.pradeep.ecommerce.admin;

import javax.validation.constraints.NotNull;

public class AdminStatusRequest {

    @NotNull(message = "Enabled is required")
    private Boolean enabled;

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
