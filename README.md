# Many-to-Many Bus Journey and Seat Planner (đề A18)

Đồ án môn Data Structures and Algorithms (Java), International University – VNU-HCMC.
Nhiều hành khách đi giữa các cặp trạm khác nhau trên mạng xe buýt có lịch chạy; hệ thống tìm hành trình hợp lệ
(chuyển tuyến, đi bộ), giữ ghế theo từng đoạn với sức chứa giới hạn, xử lý sự kiện động (trễ chuyến, đóng trạm,
yêu cầu mới) và chỉ replan booking bị ảnh hưởng. GUI viết bằng Java Swing. Thành phố sinh theo lưới ô vuông
(tuyến ngang, dọc, chéo và vành đai), kiểm tra liên thông bằng BFS và Union-Find. Thời gian đi bộ giữa hai trạm gần nhau
tính theo khoảng cách đường thẳng.

## Chạy

Yêu cầu: JDK 11 trở lên. Không cần thư viện ngoài.

```bash
./scripts/run-tests.sh      # Mac / Linux / Git Bash
scripts\run-tests.bat       # Windows
```

## Cấu trúc

Mã nguồn ở `src/main/java/com/busplanner/`, chia 11 package ngang hàng theo role; test ở `src/test/java`.
Quy ước thư mục, đặt tên, Java 11 và git: xem [docs/CONVENTIONS.md](docs/CONVENTIONS.md).
