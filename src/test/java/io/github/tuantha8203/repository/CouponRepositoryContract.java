package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static io.github.tuantha8203.builder.CouponBuilder.aCoupon;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Lời hứa của CouponRepository, chạy cho cả bản thật lẫn bản in-memory (S3)
public abstract class CouponRepositoryContract {

    private static final CouponCode SALE10 = new CouponCode("SALE10");

    // Kho rỗng, chưa có mã nào
    protected abstract CouponRepository emptyRepository();

    @Test
    @DisplayName("Không có mã thì trả về Optional rỗng")
    void unknownCodeIsEmpty() {
        assertEquals(Optional.empty(), emptyRepository().findByCode(SALE10));
    }

    @Test
    @DisplayName("Lưu rồi đọc lại thì giữ nguyên mọi thông tin")
    void findsWhatWasInserted() {
        CouponRepository coupons = emptyRepository();
        Coupon saved = aCoupon().code("SALE10").percent(15).maxDiscount(50000)
                .expiringOn(LocalDate.of(2030, 1, 31)).minOrder(200000).maxUses(7).build();
        coupons.insert(saved);
        coupons.insert(aCoupon().code("KHAC").fixed(1000).build());

        Coupon found = coupons.findByCode(SALE10).orElseThrow();

        assertEquals(saved.getCode(), found.getCode());
        assertEquals(saved.getType(), found.getType());
        assertEquals(saved.getValue(), found.getValue());
        assertEquals(saved.getMaxDiscount(), found.getMaxDiscount());
        assertEquals(saved.getExpiresOn(), found.getExpiresOn());
        assertEquals(saved.getMinOrder(), found.getMinOrder());
        assertEquals(saved.getMaxUses(), found.getMaxUses());
    }

    @Test
    @DisplayName("Thêm trùng mã thì ném RepositoryException và giữ nguyên mã cũ")
    void duplicateCodeIsRejected() {
        CouponRepository coupons = emptyRepository();
        coupons.insert(aCoupon().code("SALE10").percent(10).build());

        assertThrows(RepositoryException.class, () -> coupons.insert(aCoupon().code("SALE10").percent(90).build()));

        assertEquals(10, coupons.findByCode(SALE10).orElseThrow().getValue());
    }
}
