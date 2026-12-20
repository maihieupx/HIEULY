# HIEULY — Ứng dụng cặp đôi (Liquid Glass + Cloudflare Stack)

Ứng dụng Android Native (Kotlin + Jetpack Compose) dành riêng cho **2 người** với giao diện **Liquid Glass AGSL Shader** kế thừa từ `KKOPhim`, backend không giới hạn băng thông (0đ egress) trên **Cloudflare Workers + D1 + R2 + Durable Objects**.

## Tính năng chính
- **Đăng nhập Google cá nhân (Credential Manager)**: 1 tài khoản Google = 1 hồ sơ duy nhất (`UNIQUE(google_sub)`).
- **Ghép đôi 2 người (Mã 6 ký tự)**: Tạo/nhập mã 6 chữ cái & số; đủ 2 người phòng tự khóa cứng nguyên tử (atomic lock).
- **Đếm ngày yêu**: Đếm tổng ngày yêu, tách năm/tháng/ngày, mốc kỷ niệm 100/365/1000 ngày.
- **Hũ tâm trạng**: 5 cảm xúc đáng yêu (`Tuyệt vời`, `Kiss`, `Bình thường`, `Mệt mỏi`, `Giận dữ`), tab *Hũ của mình / Hũ của người yêu*, chọn tháng, chia sẻ ảnh hũ tâm trạng.
- **Wishlist**: Tab *Thích / Chu trình*, tìm kiếm, thêm/sửa/xóa món đồ, nút *Gửi lời nhắc* realtime.
- **Box Chat kiểu Instagram DM**: Nhắn tin realtime WebSocket, double-tap thả tim, emoji reaction bar, reply, ghim, sửa, thu hồi, **Vanish Mode**, đổi chủ đề chat, và **vẽ trực tiếp trong chat (IG Draw)**.
- **Nhắc ngày đến tháng (thuật toán Flo)**: Vòng chu kỳ trực quan, lịch đánh dấu ngày hành kinh / dễ thụ thai / rụng trứng, ghi triệu chứng, nhắc tự động chăm sóc cho người yêu.
- **Vẽ lời nhắc lên màn hình đối phương (chuẩn Google Play)**: Widget màn hình chính & màn hình khóa (`Glance AppWidget`), thông báo ảnh lớn trên màn hình khóa, tùy chọn tự đặt nét vẽ làm hình nền màn khóa (`WallpaperManager.FLAG_LOCK`).
- **Tùy biến giao diện & Kính lỏng**: Sáng/Tối/Hệ thống, bảng màu (mặc định *Mây Tím HIEULY*), thanh trượt độ mờ/khúc xạ/tán sắc AGSL, chọn hình nền cá nhân & độ làm dịu nền.

## Cấu trúc thư mục
- `backend/` — Cloudflare Workers TypeScript (`Hono` + `D1` + `R2` + `Durable Objects` WebSocket Hibernation API)
- `android/` — Dự án Android Native (Jetpack Compose, Material 3, Glance AppWidget, Credential Manager, WorkManager, OkHttp)
