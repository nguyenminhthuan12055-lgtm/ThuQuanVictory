# Hệ thống quản lý thư quán - Trung tâm Victory

Đề tài: Xây dựng hệ thống quản lý thư quán cho trung tâm Victory (bán sách, quản lý kho, thu chi, báo cáo).

## Cấu trúc đồ án

```
thu-quan-victory/
├── database/
│   └── database.sql        # Toàn bộ CSDL SQL Server: tạo database, bảng, dữ liệu 116 sách, view, stored procedure
├── backend/                # Spring Boot 3 (Java 17): REST API, JPA, đăng nhập JWT, phân quyền 3 vai trò
│   └── src/main/java/com/victory/thuquan/
│       ├── domain/         # Entity (ánh xạ các bảng)
│       ├── repo/           # Spring Data JPA
│       ├── service/        # Nghiệp vụ: bán hàng, nhập kho, báo cáo, xuất Excel, số tiền bằng chữ
│       ├── security/       # JWT + phân quyền
│       └── web/            # Các REST controller (/api/...)
├── frontend/               # React 18 + Vite: giao diện kiểu MISA, trang in hóa đơn và báo cáo
│   └── src/ (pages, components, api.js, auth.jsx)
└── docker-compose.yml      # db + db-init + backend + frontend
```

## Cách 1: Chạy toàn bộ bằng Docker

```bash
docker compose up --build
```

Lần đầu mất vài phút. Khi các dịch vụ chạy xong, mở **http://localhost:8080**.

- Dịch vụ `db-init` chạy file `database/database.sql` rồi tự thoát (đây là bình thường).
- Backend có thể gọi trực tiếp ở http://localhost:8081/api (dùng khi kiểm thử bằng Postman).
- SQL Server: `localhost,1433`, tài khoản `sa`, mật khẩu `Victory@2026`.
- Xóa toàn bộ dữ liệu để chạy lại từ đầu: `docker compose down -v`

## Cách 2: Chạy từng phần (khi lập trình)

1. **CSDL**: mở `database/database.sql` bằng SQL Server Management Studio (SSMS), chọn Unicode (UTF-8), bấm Execute.
   File chạy lại nhiều lần được, không nhập trùng dữ liệu.
2. **Backend**: `cd backend && mvn spring-boot:run` (cần JDK 17 + Maven). Kết nối SQL Server qua biến môi trường
   `DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD` (mặc định localhost:1433, sa, Victory@2026).
3. **Frontend**: `cd frontend && npm install && npm run dev`, mở http://localhost:5173 (tự chuyển `/api` sang backend cổng 8080).

## Tài khoản mẫu (nên đổi mật khẩu trong mục Tài khoản)

| Tài khoản | Mật khẩu   | Vai trò                                                                                |
| --------- | ---------- | -------------------------------------------------------------------------------------- |
| admin     | admin123   | Admin: quản lý tài khoản, cấu hình + mọi chức năng                                     |
| thukho    | thukho123  | Quản lý / Thủ kho: sách, thể loại, nhà cung cấp, nhập kho, thống kê, báo cáo, bán hàng |
| banhang   | banhang123 | Nhân viên: bán hàng, xem và in hóa đơn                                                 |

## Cơ sở dữ liệu

| Bảng                        | Nội dung                                                                              |
| --------------------------- | ------------------------------------------------------------------------------------- |
| `books`                     | Sách: mã, tên, thể loại, nhà cung cấp, ĐVT, giá nhập, giá bán, tồn kho, tồn tối thiểu |
| `categories`, `suppliers`   | Thể loại sách, nhà cung cấp (kèm tiền tố mã sách)                                     |
| `invoices`, `invoice_lines` | Hóa đơn bán hàng và chi tiết                                                          |
| `receipts`, `receipt_lines` | Phiếu nhập kho và chi tiết                                                            |
| `stock_movements`           | Sổ kho (tồn đầu, nhập, bán): nguồn tính báo cáo và thống kê                           |
| `app_users`, `settings`     | Tài khoản (mật khẩu BCrypt), cấu hình hệ thống                                        |

Quan hệ chính: `books` N-1 `categories`, `books` N-1 `suppliers`, `invoice_lines` N-1 `invoices`,
`receipt_lines` N-1 `receipts`, `stock_movements` N-1 `books`.
View: `v_book_info`, `v_low_stock`. Stored procedure: `sp_BaoCaoThang`, `sp_ThongKeDoanhThu`, `sp_TopSachBanChay`
(ví dụ gọi nằm ở cuối file SQL).

## Phân quyền API

| Nhóm API                                                                                            | ADMIN | MANAGER | STAFF |
| --------------------------------------------------------------------------------------------------- | ----- | ------- | ----- |
| `/api/books/search`, `/api/invoices/**`, `/api/dashboard`                                           | có    | có      | có    |
| `/api/books/**`, `/api/categories`, `/api/suppliers`, `/api/receipts`, `/api/stats`, `/api/reports` | có    | có      | không |
| `/api/admin/**` (tài khoản, cấu hình)                                                               | có    | không   | không |

## Khi in hóa đơn và báo cáo

Dùng Chrome hoặc Edge: khổ A4, Margins = Default, bỏ chọn "Headers and footers", bật "Background graphics".
Hóa đơn in A4 dọc theo mẫu PDF; báo cáo in A4 ngang, Times New Roman, đúng cột như file Excel.

## Nhật ký hoạt động và lưu lượng truy cập (chỉ Admin)

Đăng nhập bằng `admin`, bấm vào tên **Quản trị viên** ở góc trên bên phải để mở hai mục:

- **Nhật ký hoạt động**: ghi lại thao tác của mọi tài khoản (đăng nhập, đăng xuất, đăng nhập sai, lập hóa đơn, xem hoặc in hóa đơn,
  thêm sửa xóa sách kèm giá trị cũ và mới, lập phiếu nhập kho, sửa thể loại và nhà cung cấp, xem và xuất báo cáo,
  tạo hoặc sửa tài khoản, đổi cấu hình). Mỗi dòng có thời gian theo giờ Thành phố Hồ Chí Minh, người thực hiện, vai trò, nội dung chi tiết và IP.
  Có bộ lọc theo người dùng, thao tác, khoảng ngày và từ khóa.
- **Lưu lượng truy cập**: số tài khoản đang hoạt động (có thao tác hoặc đang mở trang trong 3 phút gần nhất), lượt đăng nhập hôm nay
  và thống kê 7 ngày gần nhất. Dữ liệu "đang hoạt động" nằm trong bộ nhớ, khởi động lại backend thì tính lại từ đầu.

Nhật ký lưu trong bảng `activity_logs` (backend tự tạo bảng nếu chưa có, file `database.sql` cũng có sẵn).

## Phân quyền (theo yêu cầu giáo viên)

| Chức năng                                                  | Nhân viên bán hàng (user) | Quản kho | Admin |
| ---------------------------------------------------------- | ------------------------- | -------- | ----- |
| Bán hàng, in hóa đơn của chính mình                        | có                        | có       | có    |
| Dashboard, danh sách hóa đơn, trả sách                     | không                     | có       | có    |
| Nhập dữ liệu: sách, thể loại, nhà cung cấp, nhập kho       | không                     | có       | có    |
| Thống kê, lập báo cáo, xuất Excel                          | không                     | có       | có    |
| Tài khoản, cấu hình, nhật ký hoạt động, lưu lượng truy cập | không                     | không    | có    |

## Các chức năng bổ sung

- **Dashboard** (quản kho và admin): tình trạng hôm nay, tháng này, năm nay kèm so sánh cùng kỳ; doanh thu và số lượng của một ngày
  tùy chọn (liệt kê sách đã bán); biểu đồ 12 tháng lọc theo năm và theo sách; thống kê 11 khung giờ bán nhiều sách nhất
  (Thứ 7 - CN: Ca 1 7h-8h30, Ca 2 8h30-11h, Ca 3 13h-15h, Ca 4 15h-17h; Ca tối 17h-20h của từng ngày Thứ 2 đến Chủ nhật).
  Khung giờ tính theo giờ lập hóa đơn, nên số liệu bán tháng 09/2026 nhập từ Excel (không có giờ) không nằm trong bảng này.
- **Trả sách**: chọn hóa đơn, nhập số lượng khách trả. Tồn kho được cộng lại, doanh thu và số lượng bán bị trừ tương ứng
  (sổ kho ghi loại `RETURN`, báo cáo tháng và thống kê đều tính). Mỗi dòng hóa đơn chỉ trả được tối đa số lượng còn lại.
- **Hóa đơn** có tên nhân viên bán hàng (cột `seller_name`), in ở mục "Nhân viên bán hàng" và dưới chữ "Người bán hàng".
- **Nhập kho**: hiện toàn bộ sách, có lọc theo nhà cung cấp, thể loại, từ khóa; chỉ cần gõ số lượng (Enter xuống dòng kế).
- **Bán hàng**: thêm sách vào giỏ vẫn giữ con trỏ ở ô tìm kiếm; dùng phím ↑ ↓ chọn dòng, Enter để thêm.
- **Nhật ký hoạt động**: bấm chọn từng tài khoản để xem tài khoản đó đã làm gì, kèm bảng tổng số lần theo từng loại thao tác.

CSDL đã có sẵn được nâng cấp tự động khi backend khởi động (thêm cột, bảng trả sách). Phần tương ứng cũng nằm trong `database/database.sql`.
