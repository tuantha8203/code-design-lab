# Learning — NT1. Lưới an toàn

> **Plan:** [../plans/01-NT1-luoi-an-toan.md](../plans/01-NT1-luoi-an-toan.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Refactor là đổi cấu trúc mà giữ nguyên hành vi; characterization test; golden master; loại bỏ phần không ổn định trước
khi so sánh; thử phá code để biết lưới an toàn bắt được gì và bỏ lọt gì.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** lưới an toàn là bộ test ghi lại hành vi **hiện tại** của chương trình, dù đúng hay sai, để biết ngay
  khi hành vi đó thay đổi. Characterization test chụp từng hành vi một (ví dụ `checkout` khi có mã PERCENT). Golden
  master chụp cả một kịch bản dài vào một file mẫu: chạy 96 lệnh qua `Main.handle`, so từng byte với
  `scenario.golden.txt`. Refactor là đổi cấu trúc code mà **không** đổi hành vi, nên lưới phải xanh trước và sau mỗi
  bước.
- **Nó làm loại thay đổi nào rẻ đi:** những thay đổi chỉ đụng cấu trúc: tách class, gom 2 bản sao luật mã của
  `cart show` và `checkout` về một chỗ, đổi `long` thành value object. Sửa một chút, chạy `mvn clean test`, xanh là biết
  hành vi không đổi, kể cả ở những chỗ mình chưa hiểu hết. Thay đổi hành vi có chủ đích cũng rẻ hơn: chạy với
  `-Dgolden.update=true`, đọc `git diff` của file mẫu là thấy chính xác những gì đã đổi.
- **Bẫy khi dùng quá đà:**
    - Golden master chụp cả **bug**. Xanh nghĩa là "giống hôm qua", không phải "đúng". `complete` đơn chưa ship vẫn
      nằm trong file mẫu.
    - Golden master chỉ báo "khác ở dòng nào", không báo luật nào vỡ. Đổi định dạng output là hàng trăm dòng đỏ một
      lúc, và dễ quen tay chạy `golden.update` mà không đọc diff. Lúc đó lưới không còn tác dụng.
    - Phải loại phần không ổn định (ngày hôm nay, `payment set random`) và phải build sạch. Nếu không, test sẽ đỏ ngẫu
      nhiên, hoặc xanh trên một bản không phải bản thật.
    - Nhiều test chưa chắc đã đủ. 31 test cũ trông có đủ ca biên nhưng để lọt 3/4 lần thử phá. Phải thử phá mới biết
      lưới bắt được gì.

## Trước và sau

| Chỉ số                                            | Trước NT1                     | Sau NT1                                        |
|---------------------------------------------------|-------------------------------|------------------------------------------------|
| Số test                                           | 31 test e2e                   | 31 test e2e + 1 golden master                  |
| Số lệnh trong kịch bản golden master              | 0                             | 96 (11 đơn hàng)                               |
| Số mã lỗi có trong golden master / tổng số mã lỗi | 0 / 11                        | 11 / 11                                        |
| Thời gian `mvn clean test`                        | `MainE2ETest` khoảng 4,2 giây | 7,7 giây cả bộ (`MainE2ETest` 4,2, golden 1,8) |
| Số lần thử phá mà golden master bắt được          | —                             | 4 / 4                                          |
| Số lần thử phá mà 31 test e2e cũ bắt được         | —                             | 1 / 4                                          |

## Thử phá

Mỗi lần sửa tạm đúng một chỗ trong `src/main`, chạy `mvn clean test`, rồi hoàn tác bằng `git checkout -- src/main`.

| #  | Sửa tạm                                                                                     | Golden master                                                                    | 31 test e2e cũ |
|----|---------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------|----------------|
| 1  | `CartService:67` (`cart show`): làm tròn xuống thành `Math.round`                           | Đỏ, dòng 62: `cart show an GIAM10` giảm `29999` thành `30000`                    | Xanh hết       |
| 2  | `OrderService:56` (`checkout`): đơn tối thiểu `<` thành `<=`                                | Đỏ, dòng 131: `checkout hoa-mai TOITHIEU` thành `ERROR COUPON_MIN_ORDER_NOT_MET` | Xanh hết       |
| 3  | `OrderService:72` (`checkout`): bỏ phần kẹp FIXED về tạm tính                               | Đỏ, dòng 106: `checkout dung BOT300K` ra `total=-60000`                          | Xanh hết       |
| 4  | `CartService:80` (`cart show`): phí ship `30000` thành `25000`                              | Đỏ, dòng 63: `cart show an GIAM10`                                               | 9 test đỏ      |
| 4b | `OrderService:78` (`checkout`): phí ship `30000` thành `25000` (sửa nhầm file, vẫn ghi lại) | Đỏ, dòng 67: `checkout an GIAM10`                                                | 8 test đỏ      |

## Hành vi lạ ghi lại, chưa sửa

- **`order complete` một đơn chưa `ship` vẫn `OK`.** Đơn 3 đi thẳng từ `PAID` sang `COMPLETED`. Đây là bug đã lộ ra ở
  CR7 trên nhánh `naive-cr`.
- **`cart show` không kiểm tra lượt dùng mã.** `cart show an GIAM10` hiện giảm 3.500 trong khi `checkout an GIAM10` báo
  `COUPON_ALREADY_USED`. `cart show chi MOTLUOT` hiện giảm 4.999 trong khi `checkout` báo `COUPON_USAGE_LIMIT_REACHED`.
  Khách thấy được giảm giá ở giỏ, bấm thanh toán thì bị từ chối. Đây là kiểu lệch của CR1.
- **`cart add` chỉ so với tồn kho hiện tại**, không tính hàng đang nằm trong giỏ của người khác. `hai` và `lan` cùng giữ
  chiếc đồng hồ cuối, `lan` chỉ biết hết hàng lúc checkout. Có thể là chủ ý, cần hỏi người làm nghiệp vụ.

## Điều học được (sau khi refactor)

- **Bộ 31 test cũ để lọt 3 trên 4 lần thử phá.** Lỗi duy nhất nó bắt được là đổi phí ship, vì gần như test nào cũng so
  `total`. Bộ test cũ mạnh ở đường đi chính, yếu ở ca biên: giá lẻ, đơn đúng bằng mức tối thiểu, FIXED lớn hơn tạm tính.
- **Code lặp làm độ phủ test bị ảo.** Bộ test cũ **có** test `minOrderExactlyMet` và `fixedCouponLargerThanSubtotal`
  (cả hai đỏ ở lần 4), nhưng chỉ kiểm tra qua `cart show`. Luật tương ứng trong `checkout` là một bản sao riêng, không
  test nào đụng tới. Nhìn danh sách test thì tưởng luật đã được kiểm tra, thật ra chỉ một trong hai bản được kiểm tra.
  Lần 3 cho thấy cái giá: một đơn có tổng tiền âm đi qua cả 31 test.
- **Golden master ghi lại mọi lệnh, không chỉ báo cáo.** Hai lỗi lệch giữa `cart show` và `checkout` (hành vi lạ thứ
  hai, và lần thử phá 2) chỉ thấy được vì kịch bản gọi cả hai lệnh với cùng mã.
- **Báo dòng khác đầu tiên, kèm lệnh, quan trọng hơn in nguyên hai chuỗi.** Ở lần 2, một đơn không được tạo làm id mọi
  đơn sau lệch theo, nên hàng trăm dòng phía sau đều khác. Chỉ dòng đầu tiên là có ý nghĩa. Dòng đầu tiên còn giúp phát
  hiện sửa nhầm file ở lần 4b: dòng 67 (`checkout`) đỏ trước dòng 63 (`cart show`) nghĩa là bản bị sửa nằm trong
  `OrderService`.
- **Lưới an toàn có thể xanh trên một bản không phải bản thật.** Sau khi đổi nhánh từ `naive-cr`, `target/` còn sót
  migration `V6`–`V10`. Flyway áp 10 migration thay vì 5, và cả 32 test vẫn xanh. Lần này kết quả không đổi, nhưng phải
  chạy `mvn clean test` mới chắc được điều đó.
- **Ngày tháng không ổn định ở cả hai chiều.** `LocalDate.now()` ảnh hưởng tới kết quả (`created_on`) và cả đầu vào (hạn
  mã). Kịch bản dùng `<TODAY>` / `<YESTERDAY>` cho đầu vào, test thay ngược lại trong kết quả, và lấy ngày một lần duy
  nhất ở đầu test.

## Câu hỏi còn mở

- Golden master báo "khác ở dòng nào", nhưng không báo luật nào bị vỡ. Có nên thêm test e2e có tên cho các ca biên của
  `checkout` (đơn đúng bằng tối thiểu, FIXED lớn hơn tạm tính, giá lẻ) để khi đỏ thì đọc tên test là biết luật nào?
- Khi một plan đổi định dạng output có chủ đích, file mẫu đổi hàng trăm dòng. Làm sao để diff vẫn đọc được và vẫn là
  "bản mô tả thay đổi hành vi"?
- Hành vi lạ nào sẽ được sửa, ở plan nào? `complete` đơn chưa `ship` hợp với P10 (State). `cart show` lệch `checkout`
  sẽ tự hết khi luật mã chỉ còn một bản (S1, F3). Còn chuyện giữ hàng trong giỏ thì cần hỏi nghiệp vụ.