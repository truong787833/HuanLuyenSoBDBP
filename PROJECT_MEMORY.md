# PROJECT_MEMORY.md — Huấn Luyện Số BĐBP (Bản Gộp)

## 1. Mục tiêu dự án
Ứng dụng Android **Huấn Luyện Số BĐBP** (`vn.bdbp.huanluyenso`), là **bản gộp độc lập** kết hợp trọn vẹn 2 phân hệ:
1. **Máy chủ Học liệu Ngoại tuyến:** Phát video MP4 (Range Requests 206), đọc PDF/DOCX/văn bản, phát nhạc `.m4a`/`.mp3` trực tiếp trên trình duyệt, tạo mã QR bài học & QR Wi-Fi, tìm kiếm, thống kê thiết bị/lượt truy cập.
2. **Học Cụ Vũ Khí 3D (15 loại):** Mô hình 3D 360° tách lớp, điểm đánh số `1..N`, Đố vui 3D, Thông số kỹ chiến thuật, Thứ tự tháo lắp, Trắc nghiệm, nạp `.glb` thật từ thư mục tải về (không copy đúp, tự giải phóng RAM khi thoát).
- **Chia sẻ 3D & `.glb` thật qua Wi-Fi cho Chiến sĩ:** Máy chủ HTTP phát trực tiếp Phòng học 3D (`/ __3d`) và stream các tệp `.glb` mà Cán bộ đã gắn (`/__3d_linked/<id>.glb`) để Chiến sĩ xem ngay trên trình duyệt mà không cần cài app.

## 2. Cấu trúc & OTA
- **SDK:** `minSdk = 26`, `targetSdk = 34`, `compileSdk = 34`.
- **Phiên bản:** `1.0.0` (`Build 1`).
- **GitHub OTA:** `https://raw.githubusercontent.com/truong787833/HuanLuyenSoBDBP/main/version.json`.
- **2 app độc lập cũ (`HocLieuSoBDBP`, `HocCuVuKhi3DBDBP`) được giữ nguyên vẹn không chỉnh sửa.**

## 3. Nhật ký & Trạng thái
- **2026-12-06:** Khởi tạo dự án bản gộp `HuanLuyenSoBDBP` v1.0.0.
