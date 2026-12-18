package io.github.tuantha8203.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.CartService;
import io.github.tuantha8203.service.OrderService;
import io.github.tuantha8203.service.ProductService;
import io.github.tuantha8203.util.Json;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// REST API. Chỉ đổi request thành lời gọi service và đổi kết quả thành JSON, như ShopController làm với dòng lệnh
public class ApiController implements HttpHandler {

    private static final System.Logger LOG = System.getLogger(ApiController.class.getName());

    private record Response(int status, String body) {
    }

    // Request sai từ phía HTTP, chưa tới nghiệp vụ, nên không có trong ErrorCode
    private static class BadRequest extends RuntimeException {
    }

    private final ProductService productService;
    private final CartService cartService;
    private final OrderService orderService;
    private final Object lock;

    // lock: khóa dùng chung với dòng lệnh, mỗi lúc chỉ một lệnh chạy
    public ApiController(ProductService productService, CartService cartService, OrderService orderService, Object lock) {
        this.productService = productService;
        this.cartService = cartService;
        this.orderService = orderService;
        this.lock = lock;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        // Đọc và gửi nằm ngoài khóa, để client chậm không làm đứng người khác
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Response response;
        synchronized (lock) {
            response = respond(exchange, body);
        }
        byte[] bytes = response.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(response.status(), bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private Response respond(HttpExchange exchange, String body) {
        try {
            return route(exchange.getRequestMethod(), pathSegments(exchange), exchange.getRequestURI().getRawQuery(), body);
        } catch (ShopException e) {
            return error(statusFor(e.code()), e.code().name());
        } catch (BadRequest e) {
            return error(400, "BAD_REQUEST");
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Lỗi ngoài dự kiến khi gọi " + exchange.getRequestMethod() + " " + exchange.getRequestURI(), e);
            return error(500, "INTERNAL_ERROR");
        }
    }

    private Response route(String method, List<String> path, String rawQuery, String body) {
        if (path.size() == 2) {
            String id = path.get(1);
            switch (path.get(0)) {
                case "products":
                    return only("GET", method, () -> getProduct(id));
                case "carts":
                    return only("GET", method, () -> getCart(id, rawQuery));
                case "orders":
                    return only("GET", method, () -> getOrder(id));
            }
        }
        if (path.size() == 3 && path.get(0).equals("carts")) {
            String customer = path.get(1);
            switch (path.get(2)) {
                case "items":
                    return only("POST", method, () -> addToCart(customer, body));
                case "checkout":
                    return only("POST", method, () -> checkout(customer, body));
            }
        }
        return error(404, "NOT_FOUND");
    }

    private static Response only(String allowed, String method, Supplier<Response> endpoint) {
        return method.equals(allowed) ? endpoint.get() : error(405, "METHOD_NOT_ALLOWED");
    }

    // ===== ENDPOINT =====

    private Response getProduct(String sku) {
        Product product = productService.getProduct(sku);
        return new Response(200, "{\"sku\":" + Json.quote(product.getSku()) + ",\"name\":" + Json.quote(product.getName())
                + ",\"price\":" + product.getPrice().amount() + ",\"stock\":" + product.getStock() + "}");
    }

    private Response addToCart(String customer, String body) {
        Map<String, Object> request = parse(body);
        if (!(request.get("sku") instanceof String sku) || !(request.get("quantity") instanceof Long quantity) || quantity != quantity.intValue()) {
            throw new BadRequest();
        }
        cartService.addToCart(customer, sku, ShopInput.quantity(quantity.intValue()));
        return new Response(200, "{\"customer\":" + Json.quote(customer) + ",\"sku\":" + Json.quote(sku) + ",\"quantity\":" + quantity + "}");
    }

    private Response getCart(String customer, String rawQuery) {
        PriceBreakdown price = cartService.showCart(customer, couponsFromQuery(rawQuery));
        return new Response(200, "{\"subtotal\":" + price.subtotal().amount() + ",\"discount\":" + price.discount().amount()
                + ",\"shipping\":" + price.shipping().amount() + ",\"total\":" + price.total().amount() + "}");
    }

    private Response checkout(String customer, String body) {
        if (!(parse(body).getOrDefault("coupons", List.of()) instanceof List<?> coupons)) {
            throw new BadRequest();
        }
        Order order = orderService.checkout(customer, couponCodes(coupons.stream().map(String.class::cast).toList()));
        return new Response(201, "{\"orderId\":" + order.id() + ",\"total\":" + order.price().total().amount() + "}");
    }

    private Response getOrder(String idText) {
        long id;
        try {
            id = Long.parseLong(idText);
        } catch (NumberFormatException e) {
            throw new BadRequest();
        }
        Order order = orderService.getOrder(id);
        return new Response(200, "{\"id\":" + order.id() + ",\"customer\":" + Json.quote(order.customer())
                + ",\"status\":" + Json.quote(order.status().name()) + ",\"total\":" + order.price().total().amount() + "}");
    }

    // ===== LỖI =====

    // Không viết default: thêm ErrorCode mới thì chỗ này không biên dịch được cho tới khi chọn status cho nó
    private static int statusFor(ErrorCode code) {
        return switch (code) {
            case PAYMENT_FAILED -> 402;
            case CUSTOMER_BLOCKED -> 403;
            case PRODUCT_NOT_FOUND, COUPON_NOT_FOUND, SHIPPING_METHOD_NOT_FOUND, PAYMENT_GATEWAY_NOT_FOUND, ORDER_NOT_FOUND -> 404;
            case OUT_OF_STOCK, CART_EMPTY, COUPON_EXPIRED, COUPON_MIN_ORDER_NOT_MET, COUPON_ALREADY_USED, COUPON_USAGE_LIMIT_REACHED,
                 COUPON_COMBINATION_NOT_ALLOWED, COUPON_NOT_APPLICABLE, QUANTITY_LIMIT_EXCEEDED, FIRST_ORDER_LIMIT, INVALID_STATUS,
                 REFUND_NOT_SUPPORTED, REFUND_FAILED, INVALID_PRICE, INVALID_QUANTITY, INVALID_COUPON, INVALID_PERCENT, INVALID_TIME_RANGE,
                 NOTHING_TO_UNDO, NOTHING_TO_REDO -> 422;
            case SHOP_CLOSED -> 503;
        };
    }

    private static Response error(int status, String code) {
        return new Response(status, "{\"error\":" + Json.quote(code) + "}");
    }

    // ===== ĐỌC REQUEST =====

    private static Map<String, Object> parse(String body) {
        try {
            return Json.parseObject(body);
        } catch (IllegalArgumentException e) {
            throw new BadRequest();
        }
    }

    private static List<CouponCode> couponCodes(List<String> codes) {
        try {
            return ShopInput.couponCodes(codes);
        } catch (IllegalArgumentException e) {
            throw new BadRequest();
        }
    }

    // /carts/Nguyen%20Van%20A/items → [carts, Nguyen Van A, items]
    private static List<String> pathSegments(HttpExchange exchange) {
        return Arrays.stream(exchange.getRequestURI().getRawPath().split("/"))
                .filter(part -> !part.isEmpty())
                // URLDecoder hiểu "+" là dấu cách, còn trong đường dẫn "+" là chính nó
                .map(part -> decode(part.replace("+", "%2B")))
                .toList();
    }

    // coupons=SALE10,SHIP → [SALE10, SHIP]. Không có hoặc để trống thì là không dùng mã
    private static List<CouponCode> couponsFromQuery(String rawQuery) {
        if (rawQuery == null) {
            return List.of();
        }
        return couponCodes(Arrays.stream(rawQuery.split("&"))
                .filter(param -> param.startsWith("coupons="))
                .flatMap(param -> Arrays.stream(decode(param.substring("coupons=".length())).split(",")))
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .toList());
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }
}
