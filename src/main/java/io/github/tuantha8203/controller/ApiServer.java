package io.github.tuantha8203.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.service.CartService;
import io.github.tuantha8203.service.OrderService;
import io.github.tuantha8203.service.ProductService;
import io.github.tuantha8203.util.Json;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// CR12: REST API. Gọi thẳng service, dùng chung khoá với dòng lệnh.
public class ApiServer implements HttpHandler {

    private record Response(int status, String body) {
    }

    private final ProductService productService;
    private final CartService cartService;
    private final OrderService orderService;
    private final Object lock;

    public ApiServer(ProductService productService, CartService cartService, OrderService orderService, Object lock) {
        this.productService = productService;
        this.cartService = cartService;
        this.orderService = orderService;
        this.lock = lock;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        Response response;
        // khoá chung với dòng lệnh: mỗi lúc chỉ một lệnh chạy
        synchronized (lock) {
            try {
                response = route(exchange);
            } catch (RuntimeException e) {
                if (e.getCause() != null || e.getMessage() == null) {
                    // lỗi hệ thống (SQL, NullPointerException...): không lộ chi tiết ra ngoài
                    System.err.println("[API] lỗi hệ thống: " + e);
                    response = error(500, "INTERNAL_ERROR");
                } else {
                    // lỗi nghiệp vụ: message chính là mã lỗi
                    response = error(statusFor(e.getMessage()), e.getMessage());
                }
            }
        }
        send(exchange, response);
    }

    // ===== ĐỊNH TUYẾN =====

    private Response route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        List<String> path = pathSegments(exchange);

        // /products/{sku}
        if (path.size() == 2 && path.get(0).equals("products")) {
            if (!method.equals("GET")) {
                return error(405, "METHOD_NOT_ALLOWED");
            }
            return getProduct(path.get(1));
        }
        // /carts/{customer}/items
        if (path.size() == 3 && path.get(0).equals("carts") && path.get(2).equals("items")) {
            if (!method.equals("POST")) {
                return error(405, "METHOD_NOT_ALLOWED");
            }
            return addToCart(path.get(1), readBody(exchange));
        }
        // /carts/{customer}/checkout
        if (path.size() == 3 && path.get(0).equals("carts") && path.get(2).equals("checkout")) {
            if (!method.equals("POST")) {
                return error(405, "METHOD_NOT_ALLOWED");
            }
            return checkout(path.get(1), readBody(exchange));
        }
        // /carts/{customer}
        if (path.size() == 2 && path.get(0).equals("carts")) {
            if (!method.equals("GET")) {
                return error(405, "METHOD_NOT_ALLOWED");
            }
            return getCart(path.get(1), exchange.getRequestURI().getRawQuery());
        }
        // /orders/{id}
        if (path.size() == 2 && path.get(0).equals("orders")) {
            if (!method.equals("GET")) {
                return error(405, "METHOD_NOT_ALLOWED");
            }
            return getOrder(path.get(1));
        }
        return error(404, "NOT_FOUND");
    }

    // ===== ENDPOINT =====

    private Response getProduct(String sku) {
        Product product = productService.getProduct(sku);
        if (product == null) {
            return error(404, "PRODUCT_NOT_FOUND");
        }
        return new Response(200, "{\"sku\":" + Json.quote(product.getSku()) + ",\"name\":" + Json.quote(product.getName()) + ",\"price\":" + product.getPrice() + ",\"stock\":" + product.getStock() + "}");
    }

    private Response addToCart(String customer, String body) {
        if (!Json.isObject(body)) {
            throw new RuntimeException("BAD_REQUEST");
        }
        String sku = Json.readString(body, "sku");
        Long quantity = Json.readLong(body, "quantity");
        if (sku == null || quantity == null || quantity > Integer.MAX_VALUE || quantity < Integer.MIN_VALUE) {
            throw new RuntimeException("BAD_REQUEST");
        }
        cartService.addToCart(customer, sku, quantity.intValue());
        return new Response(200, "{\"customer\":" + Json.quote(customer) + ",\"sku\":" + Json.quote(sku) + ",\"quantity\":" + quantity + "}");
    }

    private Response getCart(String customer, String rawQuery) {
        long[] result = cartService.showCart(customer, couponsFromQuery(rawQuery));
        // vị trí trong long[]: 0 subtotal, 1 discount, 2 shipping, 3 total (xem CartService.showCart)
        return new Response(200, "{\"subtotal\":" + result[0] + ",\"discount\":" + result[1] + ",\"shipping\":" + result[2] + ",\"total\":" + result[3] + "}");
    }

    private Response checkout(String customer, String body) {
        if (!Json.isObject(body)) {
            throw new RuntimeException("BAD_REQUEST");
        }
        List<String> coupons = Json.readStringArray(body, "coupons");
        String[] couponCodes = coupons == null ? new String[0] : coupons.toArray(new String[0]);
        Order order = orderService.checkout(customer, couponCodes);
        return new Response(201, "{\"orderId\":" + order.getId() + ",\"total\":" + order.getTotal() + "}");
    }

    private Response getOrder(String idText) {
        long id;
        try {
            id = Long.parseLong(idText);
        } catch (NumberFormatException e) {
            return error(400, "BAD_REQUEST");
        }
        Order order = orderService.getOrder(id);
        if (order == null) {
            return error(404, "ORDER_NOT_FOUND");
        }
        return new Response(200, "{\"id\":" + order.getId() + ",\"customer\":" + Json.quote(order.getCustomer()) + ",\"status\":" + Json.quote(order.getStatus()) + ",\"total\":" + order.getTotal() + "}");
    }

    // ===== ÁNH XẠ LỖI =====

    // mã lỗi nghiệp vụ → HTTP status; mã lỗi mới cần status khác 422 thì phải sửa ở đây
    static int statusFor(String code) {
        if (code.equals("BAD_REQUEST")) {
            return 400;
        }
        if (code.equals("PAYMENT_FAILED")) {
            return 402;
        }
        if (code.equals("CUSTOMER_BLOCKED")) {
            return 403;
        }
        if (code.endsWith("_NOT_FOUND")) {
            return 404;
        }
        if (code.equals("SHOP_CLOSED")) {
            return 503;
        }
        return 422;
    }

    private static Response error(int status, String code) {
        return new Response(status, "{\"error\":" + Json.quote(code) + "}");
    }

    // ===== ĐỌC REQUEST, GỬI RESPONSE =====

    // /carts/Nguyen%20Van%20A/items → [carts, Nguyen Van A, items]
    private static List<String> pathSegments(HttpExchange exchange) {
        String rawPath = exchange.getRequestURI().getRawPath();
        List<String> segments = new ArrayList<>();
        for (String part : rawPath.split("/")) {
            if (!part.isEmpty()) {
                // URLDecoder hiểu "+" là dấu cách (quy ước của form); trong đường dẫn "+" là chữ "+"
                segments.add(URLDecoder.decode(part.replace("+", "%2B"), StandardCharsets.UTF_8));
            }
        }
        return segments;
    }

    // coupons=SALE10,SHIP → [SALE10, SHIP]; không có thì mảng rỗng
    private static String[] couponsFromQuery(String rawQuery) {
        if (rawQuery == null) {
            return new String[0];
        }
        for (String param : rawQuery.split("&")) {
            if (param.startsWith("coupons=")) {
                String value = URLDecoder.decode(param.substring("coupons=".length()), StandardCharsets.UTF_8);
                List<String> codes = new ArrayList<>();
                for (String code : value.split(",")) {
                    if (!code.isBlank()) {
                        codes.add(code.trim());
                    }
                }
                return codes.toArray(new String[0]);
            }
        }
        return new String[0];
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void send(HttpExchange exchange, Response response) throws IOException {
        byte[] bytes = response.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(response.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}