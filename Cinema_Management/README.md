# 🎬 Cinema Management (CineFlow) : https://roads-disposition-hazardous-patrol.trycloudflare.com/

Hệ thống quản lý chuỗi rạp chiếu phim đa chi nhánh, được tách sang làm bản độc lập trong repository **Học linh tinh** và tối ưu dung lượng (PostgreSQL 16 Alpine + Docker Compose) để dễ dàng tự triển khai (deploy).

> **Phiên bản gốc của nhóm:** Nếu bạn muốn tham khảo bản gốc được phát triển cùng các thành viên trong đồ án SWP391 (sử dụng SQL Server), vui lòng xem tại [macune/SWP391_Project-Group](https://github.com/macune/SWP391_Project-Group).

## ✨ Chức năng chính

- **Khách hàng (Customer):** Xem danh sách & chi tiết phim, chọn ghế theo suất chiếu, đặt kèm bắp nước (FnB), thanh toán trực tuyến (VNPay Sandbox), nhận vé điện tử kèm mã QR, quản lý lịch sử đặt vé và khuyến mãi.
- **Nhân viên (Staff):** Tra cứu lịch chiếu trong ngày, hỗ trợ đặt vé/FnB tại quầy và soát vé check-in.
- **Quản lý chi nhánh (Manager):** Quản lý phòng chiếu, sơ đồ ghế, lịch chiếu, nhân viên, tồn kho FnB và xem báo cáo doanh thu / hiệu suất suất chiếu.
- **Quản trị viên (Admin):** Quản lý chi nhánh, phim, tài khoản, sản phẩm FnB, khuyến mãi, thông báo và thống kê doanh thu toàn hệ thống.

## 🛠️ Công nghệ sử dụng

- **Backend:** Java 21, Spring Boot, Spring Web MVC, Spring Security (JWT), Spring Data JPA, Lombok, MapStruct
- **Frontend:** Thymeleaf, HTML/CSS/JS, Bootstrap 5, FontAwesome, Flatpickr
- **Database:** PostgreSQL 16 (`postgres:16-alpine`, script khởi tạo & dữ liệu mẫu tại [database/CinemaManagementDB_postgres.sql](./database/CinemaManagementDB_postgres.sql))
- **Tiện ích tích hợp:** VNPay Sandbox, Gmail SMTP, ZXing (tạo mã QR cho vé điện tử)
- **Build & Deploy:** Maven Wrapper (`mvnw`), Docker ([Dockerfile](./Dockerfile)), Docker Compose ([docker-compose.yml](./docker-compose.yml))

## 🚀 Chạy nhanh bằng Docker Compose

1. Tạo file `.env` từ mẫu [.env.example](./.env.example) và điền ít nhất `POSTGRES_PASSWORD` cùng `JWT_SECRET_KEY`.
2. Khởi chạy trọn bộ App (`cuong-cinema-app`) + PostgreSQL 16 Alpine (`cuong-cinema-db`) + Cloudflare Quick Tunnel (`cuong-cinema-tunnel`):
   - **Trên VPS (kéo image build sẵn từ GHCR — khuyên dùng, siêu nhẹ):**
     ```bash
     docker compose pull && docker compose up -d
     ```
   - **Trên máy cá nhân (tự build local):**
     ```bash
     docker compose up -d --build
     ```
3. Lấy link truy cập public từ Quick Tunnel:
   ```bash
   docker compose logs tunnel
   ```
   *(Lần khởi chạy đầu sẽ tự nạp sẵn dữ liệu mẫu phim, rạp, ghế, suất chiếu và 4 tài khoản `admin` / `manager` / `staff` / `customer`, mật khẩu `123456`.)*
