# Quy ước chung: Bus Journey & Seat Planner (A18)

## 1. Thư mục và package

`src/` là source root. Dòng `package` phải khớp đường dẫn thư mục.

```
src/com/busplanner/
├── model/       com.busplanner.model       Stop, Route, Trip, Journey, Booking...
├── generator/   com.busplanner.generator   Sinh mạng lưới
├── sim/         com.busplanner.sim         Sự kiện, mô phỏng
└── gui/         com.busplanner.gui         Giao diện Swing
```

- Không viết `src.` trong `package` hay `import`.
- Tên package và thư mục viết thường (`gui`, không phải `GUI`).
- Chức năng mới (ví dụ tìm đường A*) để ở package riêng, như `com.busplanner.planner`.
- Kết quả build để ở `out/`, không commit.

## 2. Đặt tên (tiếng Anh)

| Loại | Kiểu | Ví dụ |
|---|---|---|
| Class, enum, record | PascalCase | `SeatPanel` |
| Method, biến, field | camelCase | `getStopId()`, `stopTimes` |
| Hằng số | UPPER_SNAKE_CASE | `MAX_CAPACITY` |
| Viết tắt trong tên | chỉ viết hoa chữ đầu | `tripId` (không `TripID`) |
| Chỉ số | `Index` | `boardIndex` (không `boardIDx`) |
| Danh sách | số nhiều | `stopIds`, `stopTimes` |

Thời gian tính bằng phút thì thêm hậu tố `Min`, tính bằng giây thì `Sec`. Cả nhóm cần chốt một đơn vị, vì hiện model dùng phút còn `Event` dùng giây cho độ trễ.

## 3. Git

- Không code thẳng trên `main`. Mỗi việc một nhánh: `feature/...`, `fix/...`.
- Build được trên máy mình rồi mới mở pull request, có 1 người khác xem rồi mới merge.
- Đổi tên class hoặc method dùng chung thì báo cả nhóm trước.

Lệnh build (chạy ở thư mục gốc, dùng Git Bash):

    javac -encoding UTF-8 -d out $(find src -name '*.java')
