package io.github.tuantha8203.service;

// Chỉ để chạy thử: quyết định lần gửi SMS kế tiếp có được không
public class SmsSimulator {

    private boolean broken = false;
    private int downRemaining = 0;

    public void setBroken(boolean broken) {
        this.broken = broken;
        this.downRemaining = 0;
    }

    // Vài lần gửi kế tiếp lỗi tạm thời, sau đó gửi được
    public void setDown(int times) {
        this.broken = false;
        this.downRemaining = times;
    }

    public boolean nextSucceeds() {
        if (downRemaining > 0) {
            downRemaining--;
            return false;
        }
        return !broken;
    }
}
