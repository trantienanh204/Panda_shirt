#  nói không với bug 🐞

## Chạy Panda Shirt

Ứng dụng dùng Java 17, Maven và SQL Server. Trong thư mục `Panda_Shirt`, chạy `mvn verify` để kiểm thử với H2 và tạo JAR. Chạy `mvn spring-boot:run` để khởi động ứng dụng, sau đó mở `/panda/trangchu`.

| Biến môi trường | Mục đích |
| --- | --- |
| `DB_USERNAME`, `DB_PASSWORD` | Tài khoản SQL Server của ứng dụng. Cấu hình mặc định kết nối cơ sở dữ liệu `Ban_Ao_DB` tại `localhost:1433`. Có thể đổi bằng `SPRING_DATASOURCE_URL`. |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Tài khoản SMTP và mật khẩu ứng dụng để gửi email xác thực. |
| `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` | Mã merchant và khóa ký do VNPAY cấp. |
| `VNPAY_RETURN_URL` | URL trình duyệt quay về, kết thúc bằng `/api/vnpay-payment`. Đăng ký URL IPN `/api/vnpay-ipn` trên máy chủ HTTPS mà VNPAY truy cập được để hệ thống xác nhận thanh toán. |

Tệp `BAN_AO_DB.sql` trong workspace có lệnh xóa bảng và dữ liệu. Hãy dùng cơ sở dữ liệu thử riêng nếu cần đối chiếu script này.
