package io.github.tuantha8203.service;

// Trạng thái của cả cửa hàng. Không lưu lại, khởi động lại thì hết bảo trì
public class ShopStatus {

    private boolean maintenance = false;

    public boolean isMaintenance() {
        return maintenance;
    }

    public void setMaintenance(boolean maintenance) {
        this.maintenance = maintenance;
    }
}
