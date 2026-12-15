# 👋 Hello

Project web tĩnh đơn giản (HTML, CSS, JavaScript thuần) để thử chạy local và tự deploy lên Internet.

## ✨ Tính năng nhỏ

- Tự động chào theo thời gian trong ngày (buổi sáng / chiều / tối) và kết hợp với tên người dùng nhập vào
- Đồng hồ căn giữa hiển thị giờ thời gian thực kèm thứ, ngày tháng năm
- Bộ đếm số lần bấm thử
- Chuyển chế độ Sáng / Tối (tự lưu bằng `localStorage`)

## ▶️ Chạy thử trên máy

Mở trực tiếp file `index.html` bằng trình duyệt, hoặc dùng extension **Live Server** trong VS Code.

## 🚀 Cách tự deploy nhanh

### Cách 1: Vercel (khuyên dùng, dễ nhất)
1. Push thư mục `hello/` lên GitHub.
2. Đăng nhập [vercel.com](https://vercel.com) bằng GitHub → **Add New Project**.
3. Chọn repo `Nghich-linh-tinh`.
4. Ở mục **Root Directory**, nhấn **Edit** và chọn thư mục `hello`.
5. Nhấn **Deploy** → xong!

### Cách 2: Netlify / Cloudflare Pages
- Kết nối repo GitHub và đặt **Base directory / Root directory** là `hello`, để trống lệnh build (**Build command**), và thư mục publish là `.` (hoặc `hello`).
