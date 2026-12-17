package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.repository.OrderRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportService {

    private final OrderRepository orderRepository;

    public ReportService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public String revenue(LocalDate date) {
        long[] result = orderRepository.sumRevenueOn(date);
        return "revenue " + date + " orders=" + result[0] + " total=" + result[1];
    }

    public String topProducts(int limit) {
        List<String[]> rows = orderRepository.topProducts(limit);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(rows.get(i)[0]).append(" qty=").append(rows.get(i)[1]);
        }
        return sb.toString();
    }

    public String discounts() {
        List<String[]> rows = orderRepository.discountsByCoupon();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(rows.get(i)[0]).append(" uses=").append(rows.get(i)[1]).append(" discount=").append(rows.get(i)[2]);
        }
        return sb.toString();
    }

    // CR9: thêm cột status ở CUỐI để phần mềm đọc theo vị trí cột không bị lệch; escape tên khách
    public String exportCsv() {
        List<Order> orders = orderRepository.findAll();
        StringBuilder sb = new StringBuilder("order_id,date,customer,subtotal,discount,shipping,total,status");
        for (Order order : orders) {
            sb.append("\n").append(order.getId()).append(",").append(order.getCreatedOn()).append(",").append(csv(order.getCustomer())).append(",").append(order.getSubtotal()).append(",").append(order.getDiscount()).append(",").append(order.getShipping()).append(",").append(order.getTotal()).append(",").append(csv(order.getStatus()));
        }
        return sb.toString();
    }

    // CR9: mảng JSON một dòng, xuất cả đơn đã huỷ (lịch sử đầy đủ)
    public String exportJson() {
        // 3 truy vấn cho mọi đơn, không truy vấn riêng từng đơn
        List<Order> orders = orderRepository.findAll();

        Map<Long, List<OrderLine>> linesByOrder = new HashMap<>();
        for (OrderLine line : orderRepository.findAllLines()) {
            linesByOrder.computeIfAbsent(line.getOrderId(), id -> new ArrayList<>()).add(line);
        }

        Map<Long, List<String>> couponsByOrder = new HashMap<>();
        for (String[] row : orderRepository.findAllCouponCodes()) {
            couponsByOrder.computeIfAbsent(Long.parseLong(row[0]), id -> new ArrayList<>()).add(row[1]);
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < orders.size(); i++) {
            Order order = orders.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{").append("\"id\":").append(order.getId()).append(",\"date\":").append(json(String.valueOf(order.getCreatedOn()))).append(",\"customer\":").append(json(order.getCustomer())).append(",\"status\":").append(json(order.getStatus())).append(",\"subtotal\":").append(order.getSubtotal()).append(",\"discount\":").append(order.getDiscount()).append(",\"shipping\":").append(order.getShipping()).append(",\"shippingMethod\":").append(json(order.getShippingMethod())).append(",\"total\":").append(order.getTotal()).append(",\"paymentGateway\":").append(json(order.getPaymentGateway()));

            // mã đã dùng
            sb.append(",\"coupons\":[");
            List<String> coupons = couponsByOrder.getOrDefault(order.getId(), List.of());
            for (int j = 0; j < coupons.size(); j++) {
                if (j > 0) {
                    sb.append(",");
                }
                sb.append(json(coupons.get(j)));
            }
            sb.append("]");

            // dòng hàng
            sb.append(",\"lines\":[");
            List<OrderLine> lines = linesByOrder.getOrDefault(order.getId(), List.of());
            for (int j = 0; j < lines.size(); j++) {
                if (j > 0) {
                    sb.append(",");
                }
                OrderLine line = lines.get(j);
                sb.append("{\"sku\":").append(json(line.getSku())).append(",\"quantity\":").append(line.getQuantity()).append(",\"unitPrice\":").append(line.getUnitPrice()).append("}");
            }
            sb.append("]");

            sb.append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * CR9: chuỗi JSON đã escape, bọc trong "..."
     * Viết một chuỗi ra dạng chuỗi JSON: bọc trong {@code "..."}, escape {@code \} và {@code "}
     * để chuỗi không bị đóng sớm.
     *
     * <p>Ví dụ: khách tên {@code Shop "Hoa Mai"} → {@code "Shop \"Hoa Mai\""}.
     * Không escape thì JSON thành {@code "customer":"Shop "Hoa Mai""}: chuỗi bị đóng ngay sau chữ Shop.
     */
    private static String json(String value) {
        if (value == null) {
            return "null";
        }
        // escape \ trước, rồi mới tới "
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * CR9: ô CSV có , hoặc " thì bọc "..." và nhân đôi " bên trong
     * Viết một giá trị ra dạng ô CSV: có {@code ,} hoặc {@code "} thì bọc trong {@code "..."}
     * và nhân đôi {@code "}, để dấu phẩy không bị hiểu là ngăn cột.
     *
     * <p>Ví dụ: khách tên {@code Cong ty ABC, chi nhanh HCM} → {@code "Cong ty ABC, chi nhanh HCM"}.
     * Không bọc thì Excel tách thành 2 cột "Cong ty ABC" và "chi nhanh HCM", mọi cột phía sau lệch 1 ô.
     */
    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}