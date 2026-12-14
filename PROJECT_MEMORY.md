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

- **2026-12-08 (v1.2.6 - Build 11):** Nâng cấp lớn Sa bàn:
  1. `web_saban.html`: Mặc định `fitMode = 'cover'` lấp đầy khung trên mọi thiết bị (PC & Điện thoại) kèm nút chuyển `Toàn cảnh / Đầy khung`, thanh điều khiển đáy Obsidian Emerald tối đồng bộ.
  2. `SaBanModels.kt` + `SymbolRenderer.kt` + `SaBanScreen.kt` + `web_saban.html`: Bổ sung lên 19 ký hiệu quân sự chuẩn (Tiểu đội `a`, Trung đội `b`, Đại đội `c`, Công sự, Súng máy, Cối, B41/Chống tăng, Tàu tuần tra mũi nhọn, Tàu cá vi phạm, Địch a/b/chốt) phân chia theo 5 nhóm (`SymbolGroup`).
  3. Quỹ đạo di chuyển theo đường vẽ sẵn (`pathWaypoints` + `ToolMode.DRAW_PATH` + `interpolatePolyline`), tàu/lực lượng tự xoay hướng và bám chính xác đường vòng qua đảo/địa hình trên cả app lẫn web.
  4. `PhaseNarrationSpeaker.kt` + `web_saban.html`: Lọc chuẩn giọng Tiếng Việt offline, không đọc giọng tiếng Anh nếu thiếu gói giọng Việt, bổ sung nút `Giọng đọc / Tắt đọc` trên web.

- **2026-12-08 (v1.2.7 - Build 12):** Sửa `web_saban.html` cho phép thu nhỏ dưới 100% tới mức toàn cảnh (`getMinZoom()`); sửa `SandTableViewModel.setSymbolPathWaypoints` + `SaBanScreen.kt` + `web_saban.html` để vẽ đường đi 1 chiều chuẩn tới đích (GĐ 2+ tự cập nhật đích, GĐ 1 chạy mượt từ vị trí ban đầu tới cuối đường, không vòng ngược về chỗ cũ).

- **2026-12-08 (v1.2.8 - Build 13):** Tích hợp truy cập song song **IP gốc** và **tên miền nội bộ cố định `huanluyenso.local:8080`**:
  1. `MdnsAdvertiser.kt` + `CHANGE_WIFI_MULTICAST_STATE` trong `AndroidManifest.xml` + `HuanLuyenServerService.kt`: tự động quảng bá mDNS (`huanluyenso.local`) song song khi bật máy chủ HTTP, tự chọn đúng IPv4 cùng lớp mạng với máy truy cập.
  2. `HuanLuyenHttpServer.kt`: bổ sung route `/__manifest.json` và thẻ `<link rel="manifest">`, `apple-touch-icon`, `apple-mobile-web-app-*` hỗ trợ PWA ("Thêm vào Màn hình chính") trên Android & iPhone.
  3. `DashboardScreen.kt`, `WifiQrScreen.kt`, `MainViewModel.kt`, `MainActivity.kt`, `QrPreviewDialog.kt`: giữ nguyên IP gốc, hiển thị thêm tên miền cố định `huanluyenso.local` (nút Sao chép, tạo QR, chuyển nhanh `IP gốc` / `huanluyenso.local` cho từng phân hệ `/`, `/__3d`, `/__saban`, `/__chambia`), và bổ sung nút **Phóng to** toàn màn hình trong `QrPreviewDialog`.

- **2026-12-08 (v1.2.9 - Build 14):** Vá `MdnsAdvertiser.kt`: ép gửi mDNS qua đúng từng cổng mạng cục bộ (`ap0`, `swlan0`, `wlan0`, bỏ qua 4G `rmnet`), bổ sung quảng bá định kỳ 5 giây/lần, gửi cả unicast + multicast khi trả lời và có fallback cổng tạm nếu cổng 5353 bị hệ thống chiếm giữ.

- **2026-12-08 (v1.3.0 - Build 15):** Nâng cấp toàn diện giao diện trang chủ Web `/` (`HuanLuyenHttpServer.kt`):
  - **Tactical Dark (`#090E0C` / `#111916`) & Light (`#F4F6F5` / `#FFFFFF`)** với lưới chấm kỹ thuật siêu mờ, thay 100% emoji bằng inline SVG nét mảnh đồng bộ (chuẩn offline).
  - **Mobile (`< 768px`):** Header kính mờ 56px 1 hàng kèm chấm xanh + nút Sáng/Tối icon, 3 thẻ phân hệ lướt ngang `scroll-snap` (82% width), thanh Tìm kiếm & Lọc sticky dưới header (1 hàng), Bottom Navigation Bar 4 mục (`Học liệu`, `Vũ khí 3D`, `Sa bàn`, `Chấm bia`) hỗ trợ `safe-area-inset-bottom`, tactile touch (`scale(0.97)`).
  - **Desktop (`>= 768px`):** Khung rộng `1200px`, 3 thẻ phân hệ 3 cột đều có watermark SVG mờ + hover nổi `translateY(-4px)` + dòng `Truy cập →`, nút chuyển chế độ xem **Danh sách / Lưới**.
  - **Kho học liệu:** Sắp xếp tự nhiên (`naturalCompare` 1, 2, 3... 10), tách phần đuôi mở rộng thành badge màu cạnh dung lượng, tiêu đề sạch gọn, và thanh đường dẫn **Breadcrumb** bấm quay lại từng cấp.

- **2026-12-08 (v1.3.1 - Build 16):**
  1. Đồng bộ toàn bộ giao diện **Tactical Dark/Light**, Header kính mờ 56px kèm nút đổi Sáng/Tối (đồng bộ `bdbp_web_theme`), nền lưới chấm, `max-width: 1200px` và **Bottom Navigation Bar** trên Mobile sang tất cả các trang bên trong: `web_3d.html`, `web_saban.html`, `web_chambia.html`, `servePdfViewerHtml`, `buildTextDocumentHtml`, `serveMediaPlayerHtml`.
  2. Bổ sung route `/__thumb?path=...` trích xuất khung hình Video (`MediaMetadataRetriever`) và thu nhỏ Ảnh (`BitmapFactory`), cache đĩa tại `cacheDir/thumbs/`, hiển thị ảnh xem trước dạng **album 16:9** (Lưới) và **64×44px** (Danh sách) ngay trong Kho học liệu.

- **2026-12-08 (v1.3.2 - Build 17):** Bổ sung `WeaponEngine.renderThumbnail()` trong `weapon_engine.js` và khung ảnh 3D `.wthumb-box` (16:9, badge góc trên, chữ tách biệt rõ bên dưới, lưu cache `localStorage`) vào `web_3d.html` để mỗi ô vũ khí hiển thị đúng hình mô hình 3D thật (kể cả `.glb` đã gắn).

- **2026-12-08 (v1.3.3 - Build 18):** Bổ sung `WeaponThumbGenerator.kt` (`rememberWeaponThumbnails`) và cập nhật `HomeScreen.kt` (`WeaponGridCard`) để tab **Vũ khí 3D** ngay trên ứng dụng Android cũng hiển thị ảnh xem trước 3D thật (kể cả `.glb` đã gắn) và lưu cache đĩa tại `cacheDir/weapon_thumbs/`, đồng bộ đẹp như giao diện Web.

- **2026-12-08 (v1.3.4 - Build 19):** Nâng cấp phân hệ **Chấm bia** (`TargetModels.kt`, `ShootingAnalyzer.kt`, `ShootingRepository.kt`, `ShootingViewModel.kt`, `ChamBiaScreen.kt`, `TargetRenderer.kt`, `HuanLuyenHttpServer.kt`, `web_chambia.html`):
  1. Hỗ trợ **bài bắn nhiều bia** (`targetEntries: List<TargetRoundRecord>`): thêm nhiều bia (`+ Thêm bia`: Bia số 6, 7b, 8c...) và chuyển qua lại từng bia trong cùng 1 lượt lưu.
  2. Hỗ trợ 2 chế độ xếp loại (`ScoringMode`): **Theo tổng điểm** và **Theo điểm chạm (trúng bia)** tính chung toàn bài bắn.
  3. Xóa sạch vòng tròn tâm màu vàng và chấm vàng trên tất cả các bia trong `TargetRenderer.kt`.
  4. Đồng bộ tab chuyển từng bia lên trang web `/__chambia`.

- **2026-12-08 (v1.3.5 - Build 20):**
  1. `TargetModels.kt` + `ShootingAnalyzer.kt`: các bia hình người (`BIA_6`, `BIA_7B`, `BIA_7C`, `BIA_8_DAU`, `BIA_8C`, `BIA_10`) tính theo điểm chạm `isHitInSilhouette` (trúng hình người = 1 / Trúng, ra nền trắng ngoài = 0 / Trượt); `BIA_K54` giữ tính điểm vòng 1..10.
  2. `ShootingViewModel.kt` (`setTargetType`): khi bia hiện tại đã có vết đạn mà chọn bia khác trong dropdown `Bia`, tự động giữ nguyên bia trước + vết đạn và chuyển sang/tạo tab bia mới (không ghi đè vết đạn cũ sang bia mới), cho phép quay lại sửa bất cứ lúc nào.
  3. `ChamBiaScreen.kt` + `web_chambia.html`: hiển thị `Trúng`/`Trượt` cho bia hình người và tổng điểm chạm toàn bài.

- **2026-12-08 (v1.3.6 - Build 21):** Nâng cấp `ShootingAnalyzer.registerTargetBitmap` + `ShootingViewModel.init`: tạo mặt nạ điểm ảnh `64×64` bằng flood-fill trực tiếp từ ảnh thật của 6 bia hình người (`BIA_6`, `BIA_7B`, `BIA_7C`, `BIA_8_DAU`, `BIA_8C`, `BIA_10`) để nhận diện chuẩn 100% đường viền mũ/vai/thân người, loại bỏ hoàn toàn các góc trắng quanh viền bia.

- **2026-12-08 (v1.4.0 - Build 22):** Tích hợp **Web Online (4G - không cần Wi-Fi)** chạy song song với Offline:
  1. `docs/` (`index.html`, `3d.html`, `saban.html`, `chambia.html`, `js/supabase_client.js`, `assets/`): Web tĩnh trên GitHub Pages đọc dữ liệu từ Supabase kèm màn hình khóa **Mã lớp học (SHA-256)** do Admin đặt.
  2. `supabase_setup.sql`: script tạo bảng `huanluyen_sync_state` và bucket `huanluyen-assets`.
  3. `OnlineSyncManager.kt` + `MainViewModel.kt` + `DashboardScreen.kt` + `MainActivity.kt`: cấu hình Supabase URL/Key/Mã lớp học, nút **Đồng bộ dữ liệu lên Web Online**, nút **Copy Link 4G** & **Mã QR 4G**.

- **2026-12-08 (v1.4.1 - Build 23):** Tạo xong project Supabase `HuanLuyenSoBDBP` (`sxwehlskiviuafkptaea`), chạy `supabase_setup.sql`, và gắn sẵn `DEFAULT_SB_URL` + `DEFAULT_SB_KEY` vào cả `docs/js/supabase_client.js` lẫn `OnlineSyncManager.kt` để đồng bộ 1 chạm.
- **2026-12-08 (v1.4.2 - Build 24):** Nâng cấp đồng bộ Web Online trong `OnlineSyncManager.kt` và `DashboardScreen.kt`: hỗ trợ upload dạng stream lên Supabase tối đa 48 MB (không tràn RAM) và tích hợp Hugging Face Dataset Hub (Git-LFS + NDJSON Commit API) để tải `.glb` và video/tài liệu dung lượng lớn tới 500 MB (khi cấu hình `hfRepoId` + `hfToken`).
- **2026-12-08 (v1.4.3 - Build 25):** Chuyển hướng 100% toàn bộ file thư viện & `.glb` sang Hugging Face khi đã cấu hình `hfRepoId` + `hfToken` (giảm tải Storage cho Supabase để Supabase chỉ lưu metadata web), đồng thời URL-encode tên file tiếng Việt/dấu cách trong `uploadToHuggingFaceLfs`.
- **2026-12-08 (Keep-Alive Workflow):** Đã tạo và kích hoạt thành công `.github/workflows/keep-supabase-alive.yml` trên GitHub Actions (cron 3 ngày/lần gọi `/rest/v1/huanluyen_sync_state?select=id&limit=1`) để giữ Supabase Free không bị tạm ngủ (Paused) sau 7 ngày không hoạt động.
- **2026-12-08 (v1.5.0 - Build 26):** Tách hệ thống thành 2 bản cài song song qua Gradle `productFlavors` (`admin` App Chủ `vn.bdbp.huanluyenso` và `unit` App Đơn Vị `vn.bdbp.huanluyenso.unit`): bổ sung bảng `training_units` trong `supabase_setup.sql`, `UnitAuthManager.kt` (hash `SHA-256(salt:password)` để Admin không xem/đăng nhập được sau khi đơn vị đổi mật khẩu nhưng vẫn đặt lại được), `UnitManagementSection.kt` (cấp/khóa/reset tài khoản cho App Chủ; đăng nhập/đổi mật khẩu cho App Đơn Vị), đồng bộ tách phòng `unit_<unit_id>` trên Supabase + `docs/js/supabase_client.js` (`?unit=`), và `version_unit.json`.
- **2026-12-08 (v1.5.1 - Build 27):** Ẩn toàn bộ 4 ô cấu hình kỹ thuật (Supabase URL, Anon Key, Hugging Face Repo & Token) trên giao diện App Đơn Vị (`DashboardScreen.kt`), chỉ giữ lại Mã lớp học + nút Đồng bộ; đồng thời tự khôi phục `DEFAULT_SB_URL`/`DEFAULT_SB_KEY` trong `OnlineSyncManager.saveConfig` nếu bị xóa trắng.
- **2026-12-08 (v1.5.2 - Build 28):** Web Online (`docs/js/supabase_client.js`) tự động kế thừa bộ mô hình `.glb` thật từ `default` (App Chủ) cho mọi đơn vị (`?unit=...`); bổ sung `OnlineSyncManager.downloadMaster3DModelsForOffline` + `WeaponRepository.linkLocalGlbFile` và nút "Tải bộ 3D chuẩn về máy (dùng Offline)" trên `UnitAccountCard` để App Đơn Vị có sẵn `.glb` thật khi chạy Offline / phát Wi-Fi nội bộ.
- **2026-12-08 (v1.5.3 - Build 29):** Đổi nhãn nút chọn trong `DashboardScreen.kt` từ `"Kèm file .glb"` sang `"Mô hình 3D thật"` để các đơn vị dễ hiểu khi thao tác.
- **2026-12-08 (v1.5.4 - Build 30):** Gỡ bỏ tab `Wi-Fi` (`WifiQrScreen`) khỏi thanh điều hướng dưới cùng trong `MainActivity.kt` theo yêu cầu người dùng; giữ gọn 5 tab: `Điều khiển`, `Học liệu`, `Vũ khí 3D`, `Sa bàn`, `Chấm bia`.
- **2026-12-08 (v1.5.5 - Build 31):** Xóa vòng tròn vàng đứt nét trên mọi mặt bia trong `TargetRenderer.kt` và `docs/chambia.html`, giữ nguyên 100% logic tính điểm chạm, xếp loại, kích thước chùm đạn (cm) và điểm chạm trung bình (MPI).
- **2026-12-13 (Web 3D Thumb Fix):** Sửa `renderThumbnail` trong `docs/js/weapon_engine.js` (bọc `try/catch` trong `snapshot`/`onLoad`, thêm timeout 10s fallback sang mô hình dựng sẵn để các file `.glb` nặng 60–70 MB trên mạng 4G chậm không làm treo hàng đợi, xuất ảnh JPEG 0.82 nhẹ hơn ~10x) và chạy 2 luồng song song với key `bdbp_3d_thumb_v2_` trong `docs/3d.html`.
- **2026-12-13 (Web Sa Bàn UI Upgrade):** Nâng cấp danh sách phương án trong `docs/saban.html` từ danh sách chữ đơn giản thành lưới thẻ trực quan (1 cột mobile / 2–3 cột màn lớn) kèm khung `<canvas>` xem trước trực tiếp bản đồ & đội hình giai đoạn 1 của từng sa bàn.
- **2026-12-13 (v1.5.6 - Build 32):** Bổ sung `OnlineSyncManager.syncQuickSection` (PATCH nhẹ chỉ `chambia_json` / `saban_json`, fallback UPSERT nếu chưa có dòng) và tự động kích hoạt ngầm trong `ShootingViewModel` (khi Lưu/Xóa lượt bắn) và `SandTableViewModel` (debounce 800ms khi tạo/sửa/xóa sa bàn) để Web Online cập nhật tức thì mà không cần bấm Đồng bộ lại.
- **2026-12-13 (Web Smooth UX & Speed Upgrade):** Thêm `docs/css/web_ux.css` (Cross-document `@view-transition`, giữ cố định `header`/`bottom-nav` khi chuyển tab, `touch-action: manipulation`, momentum scroll & phản hồi chạm mượt), nâng cấp `docs/js/supabase_client.js` với cache tức thì `sessionStorage` + làm mới nền và prefetch các trang điều hướng khi chạm, gắn vào cả 4 trang `index.html`, `3d.html`, `saban.html`, `chambia.html`.
- **2026-12-13 (Web 3D Real GLB Clean UI):** Khi bật chế độ xem mô hình `.glb` thật trên `docs/3d.html`, tự động ẩn các chấm số (`setShowLabels(false)`), ẩn thẻ `partCard` (`mesh_0`) và ẩn thanh kéo `Tách rời chi tiết (Exploded View)`, chỉ hiển thị lại khi quay về mô hình tách lớp.
- **2026-12-13 (Web 3D GLB IndexedDB Cache):** Nâng cấp `WeaponEngine.loadWeapon` trong `docs/js/weapon_engine.js` với cache 2 tầng (`glbMemCache` trên RAM + `IndexedDB` `bdbp_glb_cache_v1` lưu bền trên thiết bị) và hiển thị `%` + dung lượng MB tải thực tế trong `docs/3d.html` — tải 1 lần đầu, các lần sau mở mô hình thật gần như tức thì (0 KB 4G).
- **2026-12-13 (Web 3D Studio Lighting & Theme):** Sáng hóa nền phòng xem 3D trong `docs/js/weapon_engine.js` (`#E3EAE5` ở chế độ Sáng, `#2C3832` ở chế độ Tối) + tăng cường ánh sáng studio 3 điểm & `toneMappingExposure = 1.38` giúp các vũ khí màu đen (STV-215, AK, PK 12,7 mm) nổi khối rõ nét, đồng bộ nút đổi nền trong `docs/3d.html`.
- **2026-12-13 (GLB Compression 15 Models):** Nén tối ưu toàn bộ 15 file `.glb` trên Hugging Face (`truong787833/huanluyenso-assets`, commit `0675271ac94a36f553e63ba29fa2d512cb8f20a6`) bằng `gltf-transform` (`simplify` + `resize 1024`, giữ nguyên định dạng chuẩn không Draco để tương thích 100% Web & App Offline): tổng dung lượng giảm từ ~635,7 MB xuống còn ~54,4 MB (1,3–7,07 MB/file).
- **2026-12-13 (Fix 3D Blank Screen & Sa Ban TTS):** Sửa lỗi trắng màn hình 3D trên một số máy Android trong `docs/js/weapon_engine.js` (thêm `ResizeObserver` + `resizeViewer()` khi mở viewer, giải phóng `_bdbpThumbEnv` để chỉ giữ 1 WebGL context, giới hạn `pixelRatio <= 1.5`, xử lý `webglcontextlost`/`restored` và fallback `antialias: false`); đồng thời sửa `speakText` trong `docs/saban.html` để vẫn đọc `vi-VN` ngay cả khi `getVoices()` trên điện thoại trả về rỗng.
- **2026-12-13 (Instant 3D Gallery Thumbnails):** Ngừng tự động tải toàn bộ 15 file `.glb` (54 MB) ở danh sách thẻ `docs/3d.html`; chuyển sang dựng ảnh xem trước 3D cục bộ (0 KB mạng, hiện đủ 30 thẻ trong < 0,3 giây) và chỉ tải `.glb` khi người dùng bấm vào xem mô hình thật.
- **2026-12-13 (v1.5.7 - Build 33):** Bổ sung vũ khí mới `Súng chế áp UAV (Chống Flycam)` (`id = "uav_jammer"`) vào `WeaponRepository.kt` (đầy đủ 6 bộ phận, thông số, tháo lắp, an toàn, trắc nghiệm) và mô hình 3D tách lớp `buildUavJammer()` vào cả `docs/js/weapon_engine.js` lẫn `app/src/main/assets/js/weapon_engine.js`; sẵn sàng gắn file `.glb` thật.
- **2026-12-14 (v1.5.8 - Build 34 - Phân hệ ATGT):** Tích hợp hoàn chỉnh phân hệ **Huấn luyện & Kiểm tra ATGT** trên cả Web Online (`docs/atgt.html`, `docs/js/atgt_app.js`, `docs/data/atgt_questions.json`) và Web Offline LAN trong App (`HuanLuyenHttpServer.kt` route `/atgt`, `app/src/main/assets/web_atgt.html`) với 4 tab (Thi thử 25/40 câu + bộ sinh `.ttkd`; Sa hình SVG số 8 A1 & 4 bài Ô tô + đồng hồ 5:00; Sổ quản lý quân nhân + Phụ lục V 11 cột + CSV UTF-8 BOM + In A4 ngang Đồn BP Cồn Cỏ; Thư viện văn bản + Trình chiếu Fullscreen), gắn thẻ truy cập trên Trang chủ & thanh điều hướng đáy.
- **2026-12-14 (ATGT Tab 2 Auto-Filter):** Khi chọn quân nhân ở Tab 2 (`docs/js/atgt_app.js`), tự động lọc danh sách bài kiểm tra theo đúng `vehicleType` của quân nhân đó (`Xe mô tô` hoặc `Xe ô tô`) và đồng bộ hiển thị sơ đồ sa hình tương ứng.
- **2026-12-14 (ATGT UX/UI Overhaul):** Nâng cấp toàn diện giao diện & trải nghiệm `/atgt` (`docs/atgt.html`, `docs/js/atgt_app.js` + đồng bộ sang `app/src/main/assets/`): thêm thanh KPI tổng quan 4 chỉ số, chế độ Ôn tập từng câu hiện giải thích ngay + bảng nhảy nhanh số câu hỏi `1..40`, bố cục 2 cột trên PC cho Tab 2, thẻ quân nhân trực quan trên Mobile kèm nút `Chấm sân ngay`, nút xóa dòng kết quả ở bảng Phụ lục V, và chế độ Trình chiếu hội trường từng slide (`1/6`..`6/6`).
- **2026-12-13 (Web Online UI):** Tối ưu trang chủ Web Online (`docs/index.html`): (1) xóa dòng chữ `Cập nhật: ...`, căn thẳng 1 hàng đẹp mắt tiêu đề `Phân hệ thực hành` cùng đồng hồ thời gian thực chuẩn giờ & ngày tháng năm theo múi giờ Việt Nam (`Asia/Ho_Chi_Minh`, cập nhật từng giây); (2) chuyển 3 mục `Vũ khí 3D`, `Sa bàn số`, `Chấm bia` trên Mobile từ dạng cuộn ngang to choán màn hình sang lưới 3 cột gọn cân đối, nhìn trọn vẹn cả 3 mục ngay 1 màn hình không cần vuốt ngang.
