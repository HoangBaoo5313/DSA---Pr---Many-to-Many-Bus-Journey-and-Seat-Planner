# legacy/ — code cũ chờ sửa theo model đã chốt

Các file ở đây được dời nguyên trạng từ `main` (commit e68b599) trong lần dọn cấu trúc 23/12/2026.
Chúng **không được biên dịch** (script chỉ biên dịch `src/`), để `main` luôn chạy được. Không file nào bị xoá.

| File | Chủ | Vì sao chưa biên dịch được | Đích khi sửa xong |
|---|---|---|---|
| `gui/*.java` | Role 4 | package `src.com...`; dùng `record`, switch expression (không có trong Java 11); `MapPanel`, `TimelinePanel` dùng `Journey`; `SeatPanel.java` đang rỗng | `src/main/java/com/busplanner/gui/` |
| `sim/Simulator.java` | Role 4 | dùng `Journey`, `BookingStatus` của model cũ | `src/main/java/com/busplanner/sim/` |
| `generator/NetworkGenerator.java`, `generator-root/NetworkGenerator.java` | Role 1 | hai bản trùng nhau, cùng dùng `Route`, `StopTime` | viết lại trong `src/main/java/com/busplanner/gen/` |

Sửa xong file nào thì `git mv` về đúng package, chạy `./scripts/run-tests.sh`, mở PR. Khi thư mục này rỗng thì xoá.
