# MyItem 5.0 — một JAR cho Paper 1.21.x và 26.4

Dùng cùng tệp **MyItem-5.0.jar** trên cả hai dòng máy chủ. Bản phát hành đã kiểm tra nằm trong target/release/. Nếu tự build, dùng tệp target/MyItem-5.0.jar.

| Máy chủ | Java chạy máy chủ | Tệp trong plugins/ |
|---|---|---|
| Paper 1.21.x | Java 21 | MyItem-5.0.jar |
| Paper 26.4, 26.4.1 | Java 25 | MyItem-5.0.jar |

## Cài đặt và nâng cấp

1. Dừng máy chủ và sao lưu plugins/MyItem, gồm YAML và SQLite. Chuyển các JAR MyItem cũ ra khỏi plugins/, kể cả bản có hậu tố -paper26 hay -Obfuscated. Giữ thư mục dữ liệu.
2. Chép đúng một tệp MyItem-5.0.jar vào plugins/. Dùng phiên bản Vault, PlaceholderAPI, MMOCore, Fabled, MythicMobs và các plugin tích hợp phù hợp với máy chủ nếu có sử dụng.
3. Khởi động, kiểm tra log enable và chạy /mi validate. Thử /mi browse, /mi edit, /mi attribute, menu âm thanh nội tại, nguyên tố theo biome, cường hóa, trang sức và lưu/nạp lại vật phẩm. Kiểm tra thêm sau khi khởi động lại máy chủ.

## Build

Dùng JDK 21, giữ các thư viện trong libs/ và chạy lệnh sau tại thư mục chứa pom.xml:

~~~text
mvn clean package
~~~

Maven biên dịch theo API 1.21 với bytecode Java 21 và đóng gói BeanShell cùng exp4j. Tệp original-* là sản phẩm trung gian trước khi ghép thư viện. Không cần profile paper26. ProGuard chỉ được bật khi chọn profile obfuscate riêng trên JDK 21; kết quả kiểm tra bên dưới áp dụng cho bản mặc định.

## Kiểm tra tương thích nhị phân

Cùng một JAR đã qua 11 bộ kiểm tra ngoài máy chủ trên mỗi API: 1.21, 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.4 build 71 alpha và 26.4.1 build 91 beta. Dùng Java 21 cho các lượt kiểm tra 1.21.x và Java 25 cho 26.4.x. Chưa chạy máy chủ thật hoặc thử mọi bản vá 1.21.x.

Dùng JDK 25 cho công cụ kiểm tra bytecode riêng. Chạy lần lượt với classpath chứa đúng một Paper API và các thư viện phụ thuộc tương ứng:

~~~text
java -cp "<classpath Paper API và thư viện>" tools/CheckPaperLinks.java target/MyItem-5.0.jar
~~~

Công cụ đối chiếu tham chiếu lớp, trường, phương thức và cách gọi class/interface với API đích. Đây là kiểm tra tĩnh, không mô phỏng registry đang chạy hoặc plugin bên thứ ba.
