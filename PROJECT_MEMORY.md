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
- **2026-12-06 (v1.0.1 - Build 2):** Chuẩn hóa số liệu & tháo lắp cho CKC (5 bước), RPK (7 bước), Bọc phá, Mìn ĐH-10, 12,7mm và sửa lỗi nút Quay lại / history trên `web_3d.html`. Phát hành OTA `v1.0.1`.
- **2026-12-06 (v1.1.0 - Build 3):** Tích hợp trọn vẹn phân hệ **Sa Bàn Chiến Thuật Số** (`saban/*` + tab **Sa bàn** trên app kèm chế độ Toàn màn hình chiếu TV/máy chiếu, tải bản đồ địa hình/vệ tinh Offline `Z18`, chuẩn hóa tỷ lệ 2 điểm, đọc thuyết minh TTS tiếng Việt đồng bộ video, vuốt mượt 60fps, xóa giai đoạn) VÀ bổ sung trình xem web `/__saban` (`web_saban.html` + `/__saban_data.json` + `/__saban_map/`) để Chiến sĩ xem mô phỏng, nghe thuyết minh và thực hành kéo thả qua Wi-Fi nội bộ.
- **2026-12-06 (v1.1.1 - Build 4):** Sửa đồng bộ diễn biến giai đoạn (`prevPhase -> currentPhase` thay vì `currentPhase -> nextPhase`) trên cả `SaBanScreen.kt` lẫn `web_saban.html` để bố trí & chuyển động trên bản đồ khớp đúng 100% với lời đọc từng giai đoạn; thêm chống cache CDN (`?t=...`) vào `OtaUpdater.kt`.
- **2026-12-06 (v1.2.0 - Build 5):** Tích hợp trọn vẹn phân hệ **Chấm Điểm Bia Bắn & Chẩn Đoán Lỗi Xạ Thủ** (`chambia/*` + tab thứ 6 **Chấm bia**: 7 mẫu bia thật AK & K54, khóa mặt bia chỉ zoom, sửa/xóa chiến sĩ, chẩn đoán riêng cho K54 vs AK/CKC/RPK, biểu đồ tiến bộ, xuất CSV/PNG) VÀ bổ sung bảng điểm trực tuyến `/__chambia` (`web_chambia.html` + `/__chambia_data.json` + `/__chambia_img/`) qua Wi-Fi nội bộ.

- **2026-12-07 (v1.2.1 - Build 6):** Sửa `WeaponDetailScreen.kt` không hủy `WebView`/`Weapon3DTab` khi bật Toàn màn hình 3D (chỉ ẩn `NavigationBar` khi `isFullscreen == true`), giữ nguyên chế độ `.glb` thật hoặc mô hình ghép và mức tách mảnh đang xem; bổ sung thanh kéo `Tách rời chi tiết` + nút `Đặt lại` ngay trong chế độ Toàn màn hình.

- **2026-12-07 (v1.2.2 - Build 7):** Sửa `web_saban.html` (trình xem sa bàn phía người xem `/__saban`): bổ sung theo dõi đa điểm `activePointers` (Map theo `pointerId`) để thu phóng 2 ngón (Pinch-Zoom) neo đúng tâm ngón tay siêu mượt, thêm `clampPan()` khóa bản đồ không dịch chuyển ở mức 100% và giới hạn vùng vuốt trong khung bản đồ khi phóng to, giữ nguyên nút `−` / `100%` / `+`.

- **2026-12-07 (v1.2.3 - Build 8):** Bổ sung khối **Chia sẻ liên kết nội bộ các phân hệ** (nút Sao chép & Mã QR riêng cho `/`, `/__3d`, `/__saban`, `/__chambia`) vào `WifiQrScreen.kt` (`Tab Wi-Fi`) cùng `showSubUrlQr` trong `MainViewModel.kt`.

- **2026-12-08 (v1.2.4 - Build 9):** Thiết kế lại giao diện Web Portal (`HuanLuyenHttpServer.kt` trang `/`): phong cách **Obsidian Emerald Glass + Bento Grid** (3 thẻ phân hệ gọn đẹp có icon SVG riêng, Header kính mờ kèm nút đổi Sáng/Đêm lưu `localStorage`, thanh tìm kiếm không dấu + chip lọc nhanh `Tất cả / Thư mục / Video / Tài liệu` + bộ đếm mục).

- **2026-12-08 (v1.2.5 - Build 10):** Đồng bộ giao diện Web trên cả 4 trang (`/`, `/__3d`, `/__saban`, `/__chambia`): thêm route `/__logo.png` phục vụ logo BĐBP chính thức (`R.drawable.bdbp_logo`), nâng cấp thẻ Bento có gradient nổi bật, khai báo `color-scheme: dark` và nút `← Trang chủ` viền xanh ngọc độ tương phản cao chống lỗi trình duyệt tự đảo màu.
