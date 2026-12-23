# Quy ước chung: Bus Journey & Seat Planner (A18)

Cập nhật 23/12/2026 theo bản chốt "class & thuật ngữ" của nhóm và cấu trúc của repo draft.

## 1. Thư mục và package

Mã nguồn ở `src/main/java`, test ở `src/test/java`. Dòng `package` phải khớp đường dẫn thư mục.
11 package nằm **ngang hàng** ngay dưới `com/busplanner/`:

```
src/main/java/com/busplanner/
  ds/       chung    LinkedQueue, ArrayStack, MinHeap, UnionFind, SegmentTree (tự cài)
  model/    chung    12 class đã chốt (Stop, Trip, Connection, Footpath, Request, Leg,
                     Itinerary, Booking, Reason, Network, CityMap, Time)
  gen/      Role 1   CityGenerator, WfcGenerator, RoadGraph, AStarWalker, ...
  io/       Role 1   Scenario, ScenarioIO
  check/    Role 1   Checker
  routing/  Role 2   CsaRouter, AlternativeFinder
  seats/    Role 3   SeatLedger, ArraySeatLedger, SegmentTreeSeatLedger, ReservationManager
  coord/    Role 3   Planner, FifoPlanner, HardestFirstPlanner, BranchAndBoundPlanner, PlanResult
  sim/      Role 4   Event, Simulator, ReplanReport
  gui/      Role 4   App, MainWindow, AppState, MapPanel, SeatPanel, TimelinePanel, Palette
  app/      Role 4   DemoMain, BenchmarkMain
src/test/java/com/busplanner/
  AllTests.java      chỉ gọi các file test bên dưới
  ModelTests.java, IoTests.java, RoutingTests.java, SeatTests.java, SimTests.java, ...
legacy/              code cũ chưa sửa theo model mới, KHÔNG được biên dịch
```

- Không viết `src.` trong `package` hay `import`. Ví dụ đúng: `package com.busplanner.routing;`.
- Mỗi role chỉ sửa package của mình và file test của mình.
- `model/` và `ds/` là vùng chung: muốn đổi phải báo cả nhóm, PR do trưởng nhóm duyệt.
- **Chiều phụ thuộc chỉ đi một hướng:** `gui`, `app` → `sim` → `coord` → `routing`, `seats` → `model`, `ds`.
  Không package lõi nào (`model`, `routing`, `seats`, `coord`, `check`) được `import` `gui` hay `sim`.
- `legacy/` chỉ là chỗ giữ code cũ. Sửa xong file nào theo model mới thì chuyển về đúng package trong `src/main/java`.

## 2. Model và thời gian

- Thời gian luôn là `int`, đơn vị **giây tính từ 00:00**. `Time.parse("08:05") == 29100`, `Time.fmt(29100) == "08:05"`.
  Không lưu giờ dạng `String`. Không dùng phút.
- id của trạm và chuyến = vị trí trong danh sách của `Network`, đánh số từ 0.
- Không có class `Route`, `StopTime`, `Journey`, `BookingStatus`. Tuyến là `Trip.line`; giờ tại từng trạm là `Trip.arr[]`, `Trip.dep[]`;
  hành trình là `Itinerary`; trạng thái booking là `Booking.itinerary` (phục vụ được) hoặc `Booking.reason` (không phục vụ được).

## 3. Java 11

Build bằng `javac --release 11`, nên **không dùng**: `record`, switch expression (`case X ->`), text block (`"""`),
`Stream.toList()`, `var` trong lambda. Máy cài JDK 17 hay 21 vẫn bị bắt lỗi nhờ `--release 11`.

## 4. Đặt tên (tiếng Anh)

| Loại | Kiểu | Ví dụ |
|---|---|---|
| Class, enum | PascalCase | `SeatPanel` |
| Method, biến, field | camelCase | `earliestDep`, `footpathsFrom` |
| Hằng số | UPPER_SNAKE_CASE | `NEVER` |
| Chỉ số | theo model đã chốt | `segIdx`, `boardIdx`, `alightIdx` |
| Danh sách | số nhiều | `stops`, `trips`, `legs` |

Chú thích bằng tiếng Việt, thuật ngữ tiếng Anh trong ngoặc khi cần.

## 5. Build và test

```bash
./scripts/run-tests.sh      # Mac / Linux / Git Bash
scripts\run-tests.bat       # Windows (cmd)
```

Dòng cuối phải là `KẾT QUẢ: N đạt, 0 lỗi`. Thêm test: viết hàm trong file test của role mình, đăng ký bằng
`AllTests.test("mô tả", TenFile::tenHam)`; file test mới thì thêm một dòng `TenFile.register();` trong `AllTests.main`.
Mỗi bug tìm được phải thành một test.

## 6. Git

- **Không push thẳng vào `main`.** `main` lúc nào cũng phải biên dịch được và test đạt.
- Mỗi việc một nhánh, tên không dấu: `role<N>/<việc>`, ví dụ `role2/csa-basic`, `role3/seat-ledger`. Việc chung: `chore/<việc>`.
- Xong việc: `git pull` main mới nhất về nhánh mình, chạy `./scripts/run-tests.sh`, rồi mở Pull Request vào `main`,
  dán dòng `KẾT QUẢ` vào mô tả PR. Ghi số việc trong bảng Trình tự vào tiêu đề, ví dụ `[Việc 7] CSA cơ bản`.
- Mỗi PR cần 1 người khác duyệt. PR đụng `model/`, `ds/` hoặc đổi chữ ký hàm giữa các role thì trưởng nhóm duyệt.

```bash
git checkout main && git pull
git checkout -b role2/csa-basic
# ... sửa code ...
./scripts/run-tests.sh
git add -A && git commit -m "CSA: quét connection, chưa chuyển tuyến"
git push -u origin role2/csa-basic      # rồi mở Pull Request trên GitHub
```
