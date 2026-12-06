package vn.bdbp.huanluyenso.data

object WeaponCatalogExtra {

    fun getExtraWeapons(): List<WeaponInfo> = listOf(
        ckc(),
        rpk(),
        k57(),
        coi60(),
        bocPha(),
        minChongTang(),
        bomPha(),
        pk127(),
        t54(),
        su30()
    )

    private fun ckc() = WeaponInfo(
        id = "ckc",
        name = "Súng trường CKC (SKS)",
        subtitle = "Cỡ nòng 7,62 mm (Bán tự động)",
        category = "Vũ khí bộ binh",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/ckc.glb",
        parts = listOf(
            WeaponPart("ckc_barrel", "Nòng súng & Lê gập", "Định hướng đầu đạn chính xác; lê gắn liền dưới nòng dùng khi đánh giáp lá cà hoặc nghi lễ.", "Thông nòng sạch sau khi bắn; kiểm tra khớp khóa lê luôn chắc chắn."),
            WeaponPart("ckc_stock", "Thân gỗ & Báng súng", "Liên kết các cụm chi tiết, giúp xạ thủ tì vai ngắm bắn ổn định.", "Lau khô nếu dính ẩm; tránh va đập mạnh làm nứt thân gỗ."),
            WeaponPart("ckc_receiver", "Hộp khóa nòng", "Chứa khóa nòng, bệ khóa nòng và cơ cấu nạp đạn từ kẹp 10 viên.", "Giữ sạch rãnh trượt và cửa nạp đạn."),
            WeaponPart("ckc_bolt", "Khóa nòng & Bệ khóa nòng", "Đóng mở khóa nòng, đẩy đạn vào buồng đạn và hất vỏ đạn tự động.", "Bôi lớp dầu mỏng lên mặt trượt; giữ sạch kim hỏa."),
            WeaponPart("ckc_magazine", "Hộp tiếp đạn liền (10 viên)", "Chứa 10 viên đạn 7,62×39 mm gắn cố định dưới thân súng.", "Mở nắp đáy hộp tiếp đạn để tháo đạn và vệ sinh lò xo nâng đạn.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "7,62 mm (đạn 7,62×39 mm)"),
            WeaponSpec("Trọng lượng", "3,85 kg"),
            WeaponSpec("Tầm bắn ghi trên thước ngắm", "1.000 m"),
            WeaponSpec("Tầm bắn hiệu quả", "400 m"),
            WeaponSpec("Sơ tốc đầu đạn", "735 m/s"),
            WeaponSpec("Tốc độ bắn chiến đấu", "35 – 40 phát/phút (bán tự động)"),
            WeaponSpec("Sức chứa hộp tiếp đạn", "10 viên (nạp bằng kẹp đạn)")
        ),
        disassemblySteps = listOf(
            "1. Mở nắp đáy hộp tiếp đạn tháo hết đạn, kéo bệ khóa nòng kiểm tra buồng đạn (khám súng).",
            "2. Tháo ống phụ tùng trong báng súng; mở lê một góc khoảng 45° rồi rút thông nòng.",
            "3. Xoay chốt giữ nắp hộp khóa nòng lên 90°, rút chốt, tháo nắp hộp khóa nòng và bộ phận đẩy về.",
            "4. Tháo bệ khóa nòng và tách khóa nòng khỏi bệ khóa nòng.",
            "5. Xoay chốt giữ ống dẫn thoi lên 45°, tháo ống dẫn thoi, ốp lót tay trên và lấy thoi đẩy ra ngoài."
        ),
        assemblySteps = listOf(
            "Lắp ngược lại từ bước 5 về bước 2, kéo bệ khóa nòng kiểm tra hoạt động, bóp cò, khóa an toàn rồi lắp thông nòng và ống phụ tùng."
        ),
        safetyNotes = listOf(
            "CKC chỉ bắn phát một (bán tự động), sau mỗi phát bắn súng tự lên đạn sẵn sàng cho phát tiếp theo.",
            "Khi kiểm tra súng phải mở nắp đáy hộp tiếp đạn và kéo bệ khóa nòng về sau."
        ),
        quizQuestions = listOf(
            QuizQuestion("Súng trường CKC bắn theo chế độ nào?", listOf("Liên thanh", "Bán tự động (phát một)", "Điểm xạ 3 viên", "Phát một lên đạn tay"), 1, "CKC là súng trường bán tự động, chỉ bắn từng phát một."),
            QuizQuestion("Hộp tiếp đạn của súng trường CKC chứa được bao nhiêu viên?", listOf("5 viên", "8 viên", "10 viên", "30 viên"), 2, "Hộp tiếp đạn liền của CKC chứa 10 viên 7,62×39 mm."),
            QuizQuestion("Tầm bắn hiệu quả của súng trường CKC là bao nhiêu mét?", listOf("200 m", "400 m", "800 m", "1.000 m"), 1, "Tầm bắn hiệu quả của CKC là 400 m."),
            QuizQuestion("Sơ tốc đầu đạn của súng trường CKC đạt bao nhiêu m/s?", listOf("420 m/s", "645 m/s", "710 m/s", "735 m/s"), 3, "Nòng dài giúp CKC đạt sơ tốc đầu đạn 735 m/s."),
            QuizQuestion("Khi kiểm tra an toàn súng CKC cần thực hiện thao tác nào?", listOf("Mở nắp đáy hộp tiếp đạn và kéo bệ khóa nòng kiểm tra buồng đạn", "Tháo báng súng", "Gập lê", "Tháo thước ngắm"), 0, "Phải tháo đạn qua nắp đáy hộp tiếp đạn và kiểm tra buồng đạn trống.")
        )
    )

    private fun rpk() = WeaponInfo(
        id = "rpk",
        name = "Trung liên RPK",
        subtitle = "Cỡ nòng 7,62 mm (Hỏa lực tiểu đội)",
        category = "Vũ khí bộ binh",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/rpk.glb",
        parts = listOf(
            WeaponPart("rpk_barrel", "Nòng súng dài & Khối trích khí", "Nòng dài và dày hơn AK giúp tăng tầm bắn và chịu nhiệt khi bắn liên thanh.", "Thông nòng kỹ sau khi bắn; không làm mát đột ngột bằng nước lạnh khi nòng đang đỏ."),
            WeaponPart("rpk_bipod", "Chân súng hai càng", "Giữ súng ổn định khi nằm bắn hoặc tì trên công sự.", "Gập gọn và gài chốt chắc chắn khi hành quân."),
            WeaponPart("rpk_receiver", "Hộp khóa nòng & Tay nắm", "Gia cố dày dặn chịu áp lực bắn liên thanh liên tục.", "Giữ sạch bụi cát trong rãnh trượt."),
            WeaponPart("rpk_cover", "Nắp hộp khóa nòng & Thước ngắm", "Che chắn cơ cấu bên trong; thước ngắm có cơ cấu chỉnh gió ngang.", "Lắp khớp chốt giữ nắp hộp khóa nòng."),
            WeaponPart("rpk_stock", "Báng súng lớn", "Thiết kế phù hợp tì vai khi bắn liên thanh với chân súng hai càng.", "Kiểm tra ốc giữ báng và hộp phụ tùng."),
            WeaponPart("rpk_magazine", "Hộp tiếp đạn 40 viên / Trống 75 viên", "Cung cấp lượng đạn lớn cho hỏa lực tiểu đội.", "Không nén lò xo trống đạn quá lâu khi bảo quản.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "7,62 mm (đạn 7,62×39 mm)"),
            WeaponSpec("Trọng lượng (không đạn)", "4,8 kg"),
            WeaponSpec("Tầm bắn ghi trên thước ngắm", "1.000 m"),
            WeaponSpec("Tầm bắn hiệu quả", "800 m"),
            WeaponSpec("Sơ tốc đầu đạn", "745 m/s"),
            WeaponSpec("Tốc độ bắn chiến đấu", "50 phát/phút (phát một) • 150 phát/phút (liên thanh)"),
            WeaponSpec("Sức chứa hộp tiếp đạn", "40 viên (hộp cong) • 75 viên (hộp trống)")
        ),
        disassemblySteps = listOf(
            "1. Mở chân súng hai càng đặt vững chắc; tháo hộp tiếp đạn và kiểm tra buồng đạn (khám súng).",
            "2. Tháo ống phụ tùng trong báng súng.",
            "3. Tháo thông nòng.",
            "4. Tháo nắp hộp khóa nòng.",
            "5. Tháo bộ phận đẩy về.",
            "6. Tháo bệ khóa nòng và tách khóa nòng khỏi bệ khóa nòng.",
            "7. Tháo ống dẫn thoi và ốp lót tay trên."
        ),
        assemblySteps = listOf(
            "Thực hiện ngược lại từ bước 6 về bước 1.",
            "Kiểm tra chuyển động bệ khóa nòng, gạt cần định cách bắn về khóa an toàn rồi mới lắp hộp tiếp đạn."
        ),
        safetyNotes = listOf(
            "Nòng trung liên RPK nóng rất nhanh khi bắn liên thanh, không chạm tay trực tiếp vào nòng súng.",
            "Luôn kiểm tra buồng đạn trống trước khi tháo lắp."
        ),
        quizQuestions = listOf(
            QuizQuestion("Tầm bắn hiệu quả của trung liên RPK là bao nhiêu mét?", listOf("400 m", "600 m", "800 m", "1.200 m"), 2, "Nhờ nòng dài và chân hai càng, tầm bắn hiệu quả của RPK đạt 800 m."),
            QuizQuestion("Trung liên RPK sử dụng loại hộp tiếp đạn tiêu chuẩn nào?", listOf("10 viên", "20 viên", "40 viên (hoặc trống 75 viên)", "100 viên"), 2, "RPK dùng hộp tiếp đạn cong 40 viên hoặc hộp trống 75 viên."),
            QuizQuestion("Sơ tốc đầu đạn của trung liên RPK là bao nhiêu?", listOf("645 m/s", "710 m/s", "745 m/s", "820 m/s"), 2, "Sơ tốc đầu đạn RPK đạt 745 m/s."),
            QuizQuestion("Tốc độ bắn chiến đấu liên thanh của RPK đạt khoảng bao nhiêu phát/phút?", listOf("40 phát/phút", "100 phát/phút", "150 phát/phút", "300 phát/phút"), 2, "Tốc độ bắn chiến đấu liên thanh của RPK khoảng 150 phát/phút."),
            QuizQuestion("Bộ phận nào giúp RPK giữ ổn định khi bắn ở tư thế nằm?", listOf("Lê gập", "Chân súng hai càng", "Loa phụt", "Tay cầm trước"), 1, "Chân súng hai càng gắn ở đầu nòng giúp RPK bắn ổn định ở cự ly xa.")
        )
    )

    private fun k57() = WeaponInfo(
        id = "k57",
        name = "Đại liên K57 (SG-43)",
        subtitle = "Cỡ nòng 7,62×54 mm",
        category = "Vũ khí bộ binh",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/k57.glb",
        parts = listOf(
            WeaponPart("k57_barrel", "Nòng súng có cánh tản nhiệt", "Nòng dày có thể tháo thay nhanh khi quá nhiệt trong chiến đấu.", "Lau sạch buồng đạn và bôi dầu bảo quản sau khi bắn."),
            WeaponPart("k57_receiver", "Hộp khóa nòng & Tay nắm sau", "Chứa bệ khóa nòng, cò bấm bằng ngón cái và cơ cấu kéo dây băng đạn.", "Kiểm tra chốt giữ nòng và lò xo đẩy về."),
            WeaponPart("k57_shield", "Lá chắn thép bảo vệ", "Che chắn xạ thủ khỏi mảnh đạn và đạn bộ binh bắn thẳng.", "Kiểm tra chốt hãm lá chắn khi lắp trên giá."),
            WeaponPart("k57_carriage", "Giá súng có bánh xe & Càng súng", "Giúp cơ động nhanh trên địa hình và giữ vững khi bắn liên thanh.", "Bôi mỡ trục bánh xe và kiểm tra khóa tầm hướng."),
            WeaponPart("k57_ammo", "Hộp dây băng đạn (250 viên)", "Chứa dây băng kim loại 250 viên đạn 7,62×54 mmR.", "Sắp xếp dây băng thẳng, không bị xoắn gập trước khi nạp.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "7,62 mm (đạn 7,62×54 mmR)"),
            WeaponSpec("Trọng lượng toàn bộ (có giá bánh xe)", "41 kg (thân súng: 13,8 kg)"),
            WeaponSpec("Tầm bắn hiệu quả", "1.000 m (thước ngắm: 2.300 m)"),
            WeaponSpec("Sơ tốc đầu đạn", "855 m/s"),
            WeaponSpec("Tốc độ bắn lý thuyết", "600 – 700 phát/phút"),
            WeaponSpec("Cấp đạn", "Dây băng 250 viên")
        ),
        disassemblySteps = listOf(
            "1. Mở nắp hộp khóa nòng, nhấc dây băng đạn ra và kiểm tra buồng đạn.",
            "2. Tháo chốt giữ thân súng khỏi giá bánh xe.",
            "3. Tháo tay nắm sau và lò xo đẩy về.",
            "4. Kéo và tháo bệ khóa nòng, khóa nòng.",
            "5. Mở chốt hãm rút nòng súng về phía trước."
        ),
        assemblySteps = listOf(
            "Lắp ngược lại từ bước 5 về bước 1.",
            "Kiểm tra khe hở đầu nòng và hoạt động kéo dây băng."
        ),
        safetyNotes = listOf(
            "Khi bắn liên tục 300–500 phát phải thay nòng dự phòng hoặc cho nòng nguội.",
            "Luôn kiểm tra buồng đạn trước khi tháo nòng."
        ),
        quizQuestions = listOf(
            QuizQuestion("Đại liên K57 (SG-43) sử dụng loại đạn nào?", listOf("7,62×39 mm", "7,62×54 mmR", "12,7×108 mm", "5,56×45 mm"), 1, "Đại liên K57 sử dụng đạn 7,62×54 mmR có gờ."),
            QuizQuestion("Tầm bắn hiệu quả của đại liên K57 là bao nhiêu?", listOf("400 m", "600 m", "1.000 m", "2.000 m"), 2, "Tầm bắn hiệu quả của K57 đạt 1.000 m."),
            QuizQuestion("Hộp tiếp đạn của đại liên K57 dùng cơ chế nào?", listOf("Hộp 30 viên", "Dây băng 250 viên", "Băng tròn 75 viên", "Kẹp 10 viên"), 1, "K57 cấp đạn bằng dây băng kim loại 250 viên."),
            QuizQuestion("Bộ phận nào giúp đại liên K57 di chuyển cơ động và bảo vệ xạ thủ?", listOf("Chân hai càng", "Giá bánh xe & Lá chắn thép", "Ốp gỗ", "Báng gập"), 1, "K57 đặt trên giá có bánh xe và có lá chắn thép phía trước."),
            QuizQuestion("Sơ tốc đầu đạn của đại liên K57 là bao nhiêu?", listOf("420 m/s", "710 m/s", "855 m/s", "1.000 m/s"), 2, "Sơ tốc đầu đạn K57 đạt 855 m/s.")
        )
    )

    private fun coi60() = WeaponInfo(
        id = "coi60",
        name = "Súng cối 60 mm",
        subtitle = "Hỏa lực cầu vồng đi cùng",
        category = "Hỏa lực & Cối",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/coi60.glb",
        parts = listOf(
            WeaponPart("coi60_tube", "Nòng súng cối 60mm & Đuôi nòng", "Nòng trơn dẫn hướng đạn; đáy nòng gắn kim hỏa cố định.", "Thông lau sạch lòng nòng trước và sau khi bắn; kiểm tra kim hỏa."),
            WeaponPart("coi60_baseplate", "Bàn đế chịu lực", "Truyền lực giật khi bắn xuống mặt đất, giữ cối không bị lún lệch.", "Đào hố đặt bàn đế chắc chắn, tiếp xúc đều mặt đất."),
            WeaponPart("coi60_bipod", "Giá hai chân & Cơ cấu tầm hướng", "Điều chỉnh góc tầm (45°–85°) và góc hướng chính xác.", "Bôi mỡ trục vít cơ cấu tầm hướng; kiểm tra ống thăng bằng."),
            WeaponPart("coi60_sight", "Kính ngắm quang học MP-41", "Lấy phần tử bắn theo cự ly và hướng mục tiêu.", "Cất vào hộp bảo vệ khi hành quân; giữ sạch mặt kính."),
            WeaponPart("coi60_ammo", "Đạn cối 60mm", "Đạn nổ phá mảnh có cánh đuôi ổn định và liều phóng phụ.", "Giữ khô ráo, tháo chốt an toàn đầu đạn đúng quy trình trước khi thả.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "60 mm"),
            WeaponSpec("Trọng lượng chiến đấu", "18 – 20 kg"),
            WeaponSpec("Tầm bắn tối thiểu", "100 m"),
            WeaponSpec("Tầm bắn tối đa", "1.800 m (tùy loại đạn & liều phóng)"),
            WeaponSpec("Góc tầm", "45° – 85°"),
            WeaponSpec("Tốc độ bắn", "15 – 20 phát/phút")
        ),
        disassemblySteps = listOf(
            "1. Kiểm tra lòng nòng trống đạn.",
            "2. Tháo kính ngắm quang học khỏi giá cối.",
            "3. Tháo vòng kẹp tách nòng súng khỏi giá hai chân.",
            "4. Xoay tách đuôi nòng khỏi bàn đế."
        ),
        assemblySteps = listOf(
            "Đặt bàn đế vững trên mặt đất, lắp đuôi nòng vào ổ khớp bàn đế.",
            "Lắp giá hai chân, kẹp chặt nòng súng và gắn kính ngắm, lấy thăng bằng."
        ),
        safetyNotes = listOf(
            "Tuyệt đối KHÔNG thả hai quả đạn liên tiếp khi quả trước chưa nổ (bắn đúp).",
            "Nếu đạn câm không nổ, phải chờ đúng thời gian quy định rồi mới xử lý theo quy tắc an toàn."
        ),
        quizQuestions = listOf(
            QuizQuestion("Súng cối 60 mm bắn theo quỹ đạo nào?", listOf("Bắn thẳng", "Bắn cầu vồng (góc tầm 45°–85°)", "Bắn dưới nước", "Bắn góc âm"), 1, "Cối 60 mm bắn cầu vồng với góc tầm từ 45° đến 85° để tiêu diệt mục tiêu sau vật che khuất."),
            QuizQuestion("Tầm bắn tối đa của súng cối 60 mm khoảng bao nhiêu mét?", listOf("400 m", "800 m", "1.800 m", "5.000 m"), 2, "Cối 60 mm có tầm bắn tối đa khoảng 1.800 m."),
            QuizQuestion("Bộ phận nào của súng cối 60 mm tiếp xúc trực tiếp mặt đất để chịu lực giật?", listOf("Kính ngắm", "Bàn đế", "Đầu nòng", "Tay quay hướng"), 1, "Bàn đế chịu toàn bộ lực giật truyền xuống nền đất."),
            QuizQuestion("Tốc độ bắn chiến đấu của súng cối 60 mm là bao nhiêu?", listOf("2 phát/phút", "15 – 20 phát/phút", "100 phát/phút", "600 phát/phút"), 1, "Cối 60 mm đạt tốc độ bắn 15 – 20 phát/phút."),
            QuizQuestion("Khi gặp trường hợp đạn câm trong nòng cối, tuyệt đối không làm gì?", listOf("Thả ngay quả đạn thứ hai vào nòng", "Chờ thời gian quy định", "Báo cáo chỉ huy", "Giữ nguyên vị trí an toàn"), 0, "Tuyệt đối cấm thả đạn tiếp khi đạn trước chưa thoát khỏi nòng.")
        )
    )

    private fun bocPha() = WeaponInfo(
        id = "bocpha",
        name = "Bọc phá (Khối & Ống)",
        subtitle = "Lượng nổ phá vật cản, lô cốt",
        category = "Công binh & Vật nổ",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/bocpha.glb",
        parts = listOf(
            WeaponPart("bp_charge", "Khối thuốc nổ TNT / C4 bọc ngoài", "Tạo sức công phá tập trung để đánh sập lô cốt, ụ súng hoặc cửa mở.", "Bảo quản nơi khô ráo, tránh ánh nắng trực tiếp và nguồn nhiệt."),
            WeaponPart("bp_tube", "Ống bọc phá dài", "Nhồi thuốc nổ trong ống dài để luồn dưới hàng rào dây thép gai mở cửa mở.", "Kiểm tra khớp nối các đoạn ống chắc chắn trước khi đẩy vào hàng rào."),
            WeaponPart("bp_detonator", "Kíp nổ số 8", "Kích nổ khối thuốc nổ chính khi nhận tia lửa từ dây cháy chậm.", "Để riêng kíp nổ và thuốc nổ khi vận chuyển; chỉ lắp khi thực hành đánh."),
            WeaponPart("bp_fuse", "Dây cháy chậm & Nụ xùy", "Tạo thời gian an toàn (thường 1 cm cháy ~1 giây) để chiến sĩ cơ động ẩn nấp.", "Cắt đầu dây cháy chậm phẳng và kiểm tra tốc độ cháy trước khi dùng.")
        ),
        specs = listOf(
            WeaponSpec("Thuốc nổ sử dụng", "TNT (bánh 200 g / 400 g) hoặc C4"),
            WeaponSpec("Khối lượng lượng nổ khối", "1 – 10 kg (tùy mục tiêu phá)"),
            WeaponSpec("Chiều dài ống bọc phá", "1,5 – 2 m mỗi đoạn (nối nhiều đoạn)"),
            WeaponSpec("Tốc độ cháy dây cháy chậm", "Khoảng 1 cm/giây (~60 giây/60 cm)"),
            WeaponSpec("Phương pháp gây nổ", "Nụ xùy + Dây cháy chậm + Kíp số 8 (hoặc gây nổ điện)")
        ),
        disassemblySteps = listOf(
            "LƯU Ý: Chỉ thực hành ghép nối trên mô hình học cụ không thuốc nổ.",
            "1. Kiểm tra ống/khối bọc phá và lỗ tra kíp.",
            "2. Đo cắt dây cháy chậm đủ thời gian rút lui an toàn (đầu tra kíp cắt phẳng vuông góc, đầu lắp nụ xùy cắt vát).",
            "3. Lắp nụ xùy vào đầu cắt vát; luồn đầu cắt phẳng vào kíp số 8 và bóp nhẹ miệng kíp bằng kìm chuyên dụng.",
            "4. Cắm kíp đã lắp hoàn chỉnh vào lỗ tra kíp và buộc cố định chắc chắn."
        ),
        assemblySteps = listOf(
            "Đảm bảo dây cháy chậm và nụ xùy khô ráo, không bị gập gãy.",
            "Chỉ lắp kíp vào khối thuốc nổ ngay tại vị trí chuẩn bị đánh."
        ),
        safetyNotes = listOf(
            "Tuyệt đối KHÔNG dùng răng cắn miệng kíp nổ; chỉ dùng kìm bóp kíp chuyên dụng.",
            "Sau khi giật nụ xùy, phải nhanh chóng cơ động vào vị trí ẩn nấp an toàn."
        ),
        quizQuestions = listOf(
            QuizQuestion("Bọc phá dài (ống bọc phá) thường dùng để thực hiện nhiệm vụ gì?", listOf("Bắn máy bay", "Phá hàng rào dây thép gai, mìn mở cửa mở", "Phá xe tăng từ xa 1 km", "Chiếu sáng ban đêm"), 1, "Bọc phá dài dùng để luồn dưới hàng rào kẽm gai, phá bãi mìn mở cửa mở cho bộ binh."),
            QuizQuestion("Tốc độ cháy trung bình của dây cháy chậm thông thường là khoảng bao nhiêu?", listOf("10 cm/giây", "1 cm/giây", "1 m/giây", "1 cm/phút"), 1, "Dây cháy chậm chuẩn cháy khoảng 1 cm mỗi giây."),
            QuizQuestion("Khi liên kết dây cháy chậm với kíp nổ số 8, dùng dụng cụ nào để bóp miệng kíp?", listOf("Răng", "Kìm bóp kíp chuyên dụng", "Búa sắt", "Dao găm"), 1, "Tuyệt đối chỉ dùng kìm bóp kíp chuyên dụng, không dùng răng hay vật cứng gõ."),
            QuizQuestion("Trong vận chuyển trước khi chiến đấu, kíp nổ phải để như thế nào so với khối thuốc nổ?", listOf("Cắm sẵn vào thuốc nổ", "Để riêng biệt, an toàn", "Buộc chung vào nụ xùy", "Ngâm trong dầu"), 1, "Kíp nổ và thuốc nổ phải bảo quản, vận chuyển tách riêng tuyệt đối."),
            QuizQuestion("Thuốc nổ TNT bánh chuẩn quân đội thường có khối lượng mỗi bánh là bao nhiêu?", listOf("50 g / 100 g", "200 g / 400 g", "1 kg / 2 kg", "5 kg"), 1, "Bánh thuốc nổ TNT tiêu chuẩn thường là 200 g hoặc 400 g.")
        )
    )

    private fun minChongTang() = WeaponInfo(
        id = "min_chongtang",
        name = "Mìn chống tăng & Mìn ĐH",
        subtitle = "TM-46 & Mìn định hướng (ĐH-10)",
        category = "Công binh & Vật nổ",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/min_chongtang.glb",
        parts = listOf(
            WeaponPart("min_body", "Vỏ kim loại / Nhựa mìn chống tăng", "Chứa thuốc nổ và bảo vệ khỏi ẩm ướt khi chôn dưới đất.", "Giữ kín gioăng chống ẩm nắp vặn ngòi nổ."),
            WeaponPart("min_charge", "Thuốc nổ chính (TNT 5,7 kg)", "Sức công phá lớn làm đứt xích, phá hủy gầm xe tăng, thiết giáp.", "Không va đập mạnh, không để gần lửa."),
            WeaponPart("min_fuze", "Ngòi nổ đè nổ MV-5", "Chỉ kích nổ khi có trọng lượng lớn (120–400 kg) đè lên nắp áp lực.", "Chỉ lắp ngòi nổ khi đã đặt mìn vào hố ngụy trang."),
            WeaponPart("min_claymore", "Mìn định hướng (ĐH-10) kèm chân gập", "Phóng hàng trăm viên bi thép theo một hướng cố định (góc quạt 60°).", "Hướng mặt lồi có chữ 'FRONT / HƯỚNG ĐỊCH' về phía mục tiêu.")
        ),
        specs = listOf(
            WeaponSpec("Khối lượng mìn TM-46", "8,6 kg (thuốc nổ TNT: 5,7 kg)"),
            WeaponSpec("Lực đè kích nổ TM-46", "120 – 400 kg (bộ binh dẫm không nổ)"),
            WeaponSpec("Tầm sát thương mìn định hướng ĐH-10", "80 – 100 m (góc quạt 60°, nguy hiểm tới 200 m)"),
            WeaponSpec("Cách gây nổ mìn ĐH", "Điều khiển điện từ xa hoặc vướng nổ")
        ),
        disassemblySteps = listOf(
            "LƯU Ý: Chỉ thực hành trên mìn huấn luyện không thuốc nổ.",
            "1. Kiểm tra khóa an toàn và nắp ổ ngòi nổ.",
            "2. Vặn mở nắp bảo vệ ổ ngòi trên mìn TM-46.",
            "3. Quan sát ngòi đè nổ MV-5 và lỗ kíp mồi."
        ),
        assemblySteps = listOf(
            "Đặt thân mìn vào hố, lắp ngòi nổ và đậy nắp ngụy trang nhẹ nhàng.",
            "Với mìn MDH: dựng chân gập hướng mặt lồi về phía địch rồi mới đấu dây gây nổ."
        ),
        safetyNotes = listOf(
            "Khi bố trí bãi mìn BẮT BUỘC phải lập sơ đồ đánh dấu tọa độ chính xác để thu hồi sau chiến đấu.",
            "Không tự ý tháo gỡ mìn lạ hoặc mìn đã gài chốt nổ."
        ),
        quizQuestions = listOf(
            QuizQuestion("Mìn chống tăng TM-46 cần lực đè tối thiểu khoảng bao nhiêu mới kích nổ?", listOf("5 – 10 kg", "20 – 30 kg", "120 – 400 kg", "2.000 kg"), 2, "Ngòi MV-5 cần lực đè 120–400 kg (xe cơ giới cán qua) mới kích nổ."),
            QuizQuestion("Khi đặt mìn định hướng (MDH), mặt lồi của mìn phải hướng về đâu?", listOf("Hướng về phía ta", "Hướng về phía địch (mục tiêu)", "Hướng thẳng lên trời", "Chôn úp xuống đất"), 1, "Mặt lồi chứa các viên bi thép phải hướng về phía mục tiêu."),
            QuizQuestion("Lượng thuốc nổ TNT bên trong quả mìn chống tăng TM-46 là bao nhiêu?", listOf("60 g", "400 g", "5,7 kg", "20 kg"), 2, "TM-46 chứa khoảng 5,7 kg thuốc nổ TNT."),
            QuizQuestion("Sau khi bố trí bãi mìn, đơn vị công binh bắt buộc phải làm gì?", listOf("Bỏ đi ngay", "Lập sơ đồ bãi mìn chính xác", "Đốt cỏ xung quanh", "Không cần ghi chép"), 1, "Bắt buộc lập sơ đồ bãi mìn để đảm bảo an toàn cho bộ đội ta và thu hồi về sau."),
            QuizQuestion("Phạm vi sát thương hiệu quả của mìn định hướng ĐH-10 là bao nhiêu mét?", listOf("15 m", "30 m", "80 – 100 m", "500 m"), 2, "Mìn ĐH-10 sát thương hiệu quả trong cự ly 80 – 100 m với góc quạt 60° (nguy hiểm tới 200 m).")
        )
    )

    private fun bomPha() = WeaponInfo(
        id = "bom_pha",
        name = "Bom phá FAB-250",
        subtitle = "Bom hàng không 250 kg",
        category = "Công binh & Vật nổ",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/bom_pha.glb",
        parts = listOf(
            WeaponPart("bom_body", "Thân bom thép & Thuốc nổ", "Vỏ thép dày chịu lực xuyên và chứa khối lượng lớn thuốc nổ phá hủy công trình.", "Bảo quản trên giá kê khô ráo, kiểm tra lớp sơn chống rỉ."),
            WeaponPart("bom_fuze", "Ngòi nổ đầu & Ngòi nổ đuôi", "Chỉ mở bảo hiểm khi cánh quạt nhỏ ở đầu ngòi quay đủ vòng sau khi thả khỏi máy bay.", "Tuyệt đối giữ nguyên chốt hãm cánh quạt an toàn khi chưa lắp lên máy bay."),
            WeaponPart("bom_fins", "Cụm cánh đuôi ổn định", "Giữ cho bom rơi ổn định, không bị lộn vòng để đầu bom chạm mục tiêu.", "Không làm cong vênh cánh đuôi khi cẩu lắp."),
            WeaponPart("bom_lugs", "Móc treo bom lên máy bay", "Gắn chặt quả bom vào giá treo BD3-USK trên cánh/thân máy bay.", "Kiểm tra ren vặn và độ chắc chắn của móc treo.")
        ),
        specs = listOf(
            WeaponSpec("Tổng khối lượng danh định", "250 kg (thực tế ~227–268 kg)"),
            WeaponSpec("Khối lượng thuốc nổ", "97 – 100 kg TNT/TG"),
            WeaponSpec("Chiều dài toàn bộ", "1,92 m"),
            WeaponSpec("Đường kính thân", "300 mm"),
            WeaponSpec("Bán kính sát thương / phá hủy", "Phá hủy công trình trong 15–30 m; mảnh văng xa tới 1.000 m")
        ),
        disassemblySteps = listOf(
            "LƯU Ý: Chỉ quan sát trên mô hình huấn luyện cắt bổ.",
            "1. Tháo chốt kiểm tra ngòi nổ đầu và đuôi.",
            "2. Tháo vòng hãm cụm cánh đuôi ổn định.",
            "3. Quan sát khoang thuốc nổ và móc treo bom."
        ),
        assemblySteps = listOf(
            "Lắp cụm cánh đuôi và siết chặt vòng hãm.",
            "Lắp ngòi nổ và cài chặt dây/chốt bảo hiểm an toàn."
        ),
        safetyNotes = listOf(
            "Khi phát hiện bom chưa nổ (UXO) ngoài thực địa, tuyệt đối KHÔNG chạm vào, khoanh vùng cảnh báo bán kính tối thiểu 300–500 m và báo ngay cho lực lượng Công binh xử lý."
        ),
        quizQuestions = listOf(
            QuizQuestion("Con số 250 trong tên bom FAB-250 chỉ thông số nào?", listOf("Tốc độ rơi 250 m/s", "Khối lượng danh định 250 kg", "Chiều dài 250 cm", "Độ cao thả 250 m"), 1, "FAB-250 là bom phá có khối lượng danh định 250 kg."),
            QuizQuestion("Lượng thuốc nổ chứa trong bom FAB-250 khoảng bao nhiêu kg?", listOf("10 kg", "30 kg", "100 kg", "240 kg"), 2, "Bom FAB-250 chứa khoảng 97–100 kg thuốc nổ mạnh."),
            QuizQuestion("Cụm cánh đuôi trên bom có tác dụng chính là gì?", listOf("Tăng lực nổ", "Giữ ổn định quỹ đạo rơi cho bom", "Gắn vào xe tăng", "Chứa thuốc nổ phụ"), 1, "Cánh đuôi giữ ổn định khí động để bom rơi đúng tư thế chúi đầu."),
            QuizQuestion("Khi phát hiện bom chưa nổ ngoài địa bàn biên giới, xử trí đúng nhất là gì?", listOf("Tự đào lên kiểm tra", "Khoanh vùng cách ly an toàn và báo Công binh chuyên trách", "Đốt lửa gần đó", "Lăn ra chỗ khác"), 1, "Tuyệt đối giữ nguyên hiện trường, khoanh vùng an toàn và báo lực lượng Công binh."),
            QuizQuestion("Ngòi nổ bom thường mở bảo hiểm bằng cơ cấu nào sau khi rời máy bay?", listOf("Cánh quạt gió quay khi rơi", "Nước mưa", "Pin đồng hồ", "Nhiệt độ đất"), 0, "Luồng gió khi rơi làm quay cánh quạt nhỏ ở ngòi nổ để mở khóa bảo hiểm.")
        )
    )

    private fun pk127() = WeaponInfo(
        id = "pk127",
        name = "Súng máy phòng không 12,7 mm",
        subtitle = "Cỡ nòng 12,7×108 mm (Bắn máy bay thấp & mặt đất)",
        category = "Phòng không",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/pk127.glb",
        parts = listOf(
            WeaponPart("pk127_barrel", "Nòng súng 12,7mm & Loa giảm giật", "Nòng dày có rãnh tản nhiệt; đầu nòng gắn loa giảm giật cỡ lớn.", "Thông nòng và vệ sinh loa giảm giật sau khi bắn."),
            WeaponPart("pk127_receiver", "Hộp khóa nòng & Tay nắm kép", "Chứa bệ khóa nòng cỡ lớn, cò bấm hai tay phía sau.", "Kiểm tra chốt giữ nòng và bôi dầu rãnh trượt."),
            WeaponPart("pk127_sight", "Kính ngắm phòng không vòng tròn", "Giúp xạ thủ tính lượng đón khi bắn mục tiêu bay thấp (trực thăng, UAV).", "Giữ thẳng khung kính ngắm, không làm cong vòng ngắm."),
            WeaponPart("pk127_tripod", "Giá ba chân phòng không / bắn mặt đất", "Có thể nâng cao để bắn mục tiêu trên không hoặc hạ thấp bắn mục tiêu mặt đất.", "Kiểm tra chốt khóa 3 chân vững chắc trước khi bắn."),
            WeaponPart("pk127_ammo", "Hộp đạn 12,7×108 mm (50 viên)", "Chứa dây băng 50 viên đạn xuyên cháy B-32 / BZT.", "Kiểm tra dây băng thẳng, không bị rỉ sét.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "12,7 mm (đạn 12,7×108 mm)"),
            WeaponSpec("Trọng lượng", "Thân súng ~34 kg • Có giá ba chân: ~90 – 95 kg (12,7mm cải tiến NSV: ~42 kg) • Giá bánh xe DShK: 157 kg"),
            WeaponSpec("Tầm bắn mục tiêu trên không", "1.500 m"),
            WeaponSpec("Tầm bắn mục tiêu mặt đất", "2.000 m"),
            WeaponSpec("Sơ tốc đầu đạn", "840 – 850 m/s"),
            WeaponSpec("Tốc độ bắn lý thuyết", "600 phát/phút")
        ),
        disassemblySteps = listOf(
            "1. Mở nắp hộp tiếp đạn, nhấc dây băng đạn ra, kéo bệ khóa nòng kiểm tra buồng đạn.",
            "2. Tháo chốt tách thân súng khỏi giá ba chân.",
            "3. Tháo tay nắm sau và bộ phận đẩy về.",
            "4. Tháo bệ khóa nòng, khóa nòng và chốt giữ nòng."
        ),
        assemblySteps = listOf(
            "Lắp ngược lại từ bước 4 về bước 1.",
            "Kiểm tra hoạt động lên đạn, khóa an toàn và độ chắc của giá ba chân."
        ),
        safetyNotes = listOf(
            "Khi bắn mục tiêu trên không phải lắp chắc chắn chốt hãm giá ba chân.",
            "Không đứng phía trước và hai bên loa giảm giật miệng nòng khi bắn (luồng khí thuốc phụt rất mạnh)."
        ),
        quizQuestions = listOf(
            QuizQuestion("Súng máy phòng không 12,7 mm bắn hiệu quả mục tiêu trên không ở độ cao/cự ly tới bao nhiêu?", listOf("400 m", "800 m", "1.500 m", "5.000 m"), 2, "Tầm bắn hiệu quả trên không của 12,7 mm đạt 1.500 m."),
            QuizQuestion("Kính ngắm vòng tròn trên súng 12,7 mm dùng để làm gì?", listOf("Ngắm ban đêm", "Tính lượng đón mục tiêu bay (máy bay, trực thăng, UAV)", "Đo gió", "Chỉnh tầm bắn cối"), 1, "Vòng tròn đồng tâm giúp xạ thủ ước lượng nhanh lượng đón mục tiêu bay."),
            QuizQuestion("Cỡ đạn của súng máy phòng không 12,7 mm là loại nào?", listOf("12,7×108 mm", "7,62×54 mm", "14,5×114 mm", "23×152 mm"), 0, "Súng 12,7 mm dùng đạn 12,7×108 mm."),
            QuizQuestion("Sơ tốc đầu đạn của súng máy 12,7 mm là khoảng bao nhiêu?", listOf("420 m/s", "710 m/s", "840 – 850 m/s", "1.200 m/s"), 2, "Sơ tốc đầu đạn đạt 840–850 m/s."),
            QuizQuestion("Hộp tiếp đạn chuẩn của súng máy 12,7 mm chứa dây băng bao nhiêu viên?", listOf("30 viên", "50 viên", "100 viên", "250 viên"), 1, "Mỗi hộp tiếp đạn chuẩn của 12,7 mm chứa 50 viên.")
        )
    )

    private fun t54() = WeaponInfo(
        id = "t54",
        name = "Xe tăng T-54 / T-55",
        subtitle = "Xe tăng chiến đấu chủ lực (Pháo 100 mm)",
        category = "Xe tăng - Thiết giáp",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/t54.glb",
        parts = listOf(
            WeaponPart("t54_hull", "Thân xe bọc thép", "Giáp trước nghiêng dày 100 mm bảo vệ kíp xe 4 người.", "Kiểm tra kín nước các cửa nắp khi lội nước."),
            WeaponPart("t54_tracks", "Hệ thống xích & Bánh chịu tải", "5 cặp bánh chịu tải mỗi bên giúp xe vượt hào, leo dốc 30°.", "Kiểm tra độ căng xích và chốt mắt xích sau hành quân."),
            WeaponPart("t54_turret", "Tháp pháo đúc bán cầu", "Giáp mặt trước dày tới 200 mm, quay 360° bằng điện hoặc tay.", "Kiểm tra vành bi tháp pháo luôn sạch sẽ."),
            WeaponPart("t54_gun", "Pháo chính 100 mm (D-10T2S)", "Bắn đạn xuyên giáp, đạn nổ phá mảnh và đạn lõm.", "Thông nòng định kỳ; giữ sạch bầu hút khói trên nòng pháo."),
            WeaponPart("t54_mg", "Súng máy phòng không 12,7 mm", "Gắn trên nóc cửa nạp đạn để bắn máy bay thấp và bộ binh.", "Che bạt chống bụi khi không tác chiến."),
            WeaponPart("t54_engine", "Khoang động cơ Diesel V-55", "Động cơ V12 công suất 520–580 mã lực cho tốc độ tối đa 50 km/h.", "Kiểm tra mức dầu, nước làm mát và lọc gió trước khi nổ máy.")
        ),
        specs = listOf(
            WeaponSpec("Kíp xe", "4 người (Trưởng xe, Pháo thủ, Nạp đạn, Lái xe)"),
            WeaponSpec("Trọng lượng chiến đấu", "36 tấn"),
            WeaponSpec("Vũ khí chính", "Pháo nòng xoắn 100 mm (34–43 viên đạn)"),
            WeaponSpec("Vũ khí phụ", "1 súng máy song trục 7,62 mm • 1 súng 12,7 mm trên nóc"),
            WeaponSpec("Động cơ", "Diesel V-55 (580 mã lực)"),
            WeaponSpec("Tốc độ tối đa trên đường", "50 km/h (Tầm hoạt động: 500 km)")
        ),
        disassemblySteps = listOf(
            "QUY TRÌNH KIỂM TRA TRƯỚC KHI XUẤT KÍCH:",
            "1. Kiểm tra mức dầu bôi trơn, nước làm mát động cơ V-55.",
            "2. Kiểm tra độ căng xích và các bu-lông bánh chịu tải.",
            "3. Kiểm tra cơ cấu ổn định pháo 100 mm và kính ngắm.",
            "4. Kiểm tra thông tin liên lạc nội bộ (mũ công tác) và đài vô tuyến."
        ),
        assemblySteps = listOf(
            "Đóng kín các cửa nắp chiến đấu, bật công tắc hệ thống chữa cháy tự động.",
            "Khởi động động cơ kiểm tra áp suất dầu và hệ thống lái."
        ),
        safetyNotes = listOf(
            "Không đứng trong phạm vi quét của tháp pháo hoặc phía sau khóa nòng pháo 100 mm khi giật lùi.",
            "Luôn kiểm tra không có người dưới gầm hoặc cạnh xích trước khi nổ máy di chuyển."
        ),
        quizQuestions = listOf(
            QuizQuestion("Kíp xe tiêu chuẩn của xe tăng T-54 / T-55 gồm bao nhiêu người?", listOf("3 người", "4 người", "5 người", "6 người"), 1, "Kíp xe T-54/T-55 gồm 4 người: Trưởng xe, Pháo thủ, Nạp đạn và Lái xe."),
            QuizQuestion("Pháo chính của xe tăng T-54 / T-55 có cỡ nòng bao nhiêu mm?", listOf("76 mm", "85 mm", "100 mm", "125 mm"), 2, "T-54/T-55 trang bị pháo chính cỡ nòng 100 mm (D-10T2S)."),
            QuizQuestion("Trọng lượng chiến đấu của xe tăng T-54 / T-55 khoảng bao nhiêu tấn?", listOf("18 tấn", "36 tấn", "55 tấn", "68 tấn"), 1, "T-54/T-55 nặng khoảng 36 tấn, rất cơ động trên địa hình Việt Nam."),
            QuizQuestion("Động cơ của xe tăng T-55 có công suất bao nhiêu mã lực?", listOf("300 mã lực", "580 mã lực", "900 mã lực", "1.200 mã lực"), 1, "Động cơ diesel V-55 có công suất 580 mã lực."),
            QuizQuestion("Khi pháo 100 mm khai hỏa, vị trí nào bên trong tháp pháo tuyệt đối không được đứng chắn?", listOf("Phía sau khóa nòng (vùng giật lùi của pháo)", "Ghế lái xe", "Cửa trưởng xe", "Khoang động cơ"), 0, "Pháo 100 mm giật lùi rất mạnh vào trong tháp pháo khi bắn.")
        )
    )

    private fun su30() = WeaponInfo(
        id = "su30",
        name = "Máy bay tiêm kích Su-30MK2",
        subtitle = "Tiêm kích đa năng 2 chỗ ngồi",
        category = "Không quân",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/su30.glb",
        parts = listOf(
            WeaponPart("su30_fuselage", "Thân máy bay & Mũi radar", "Chứa radar mảng pha N001VEP phát hiện mục tiêu trên không và trên biển.", "Che bạt bảo vệ mũi radar và cửa hút gió khi đậu sân bay."),
            WeaponPart("su30_canopy", "Buồng lái 2 phi công", "Bố trí 2 ghế phóng thoát hiểm K-36DM (Phi công lái & Sĩ quan vũ khí).", "Lau kính buồng lái bằng dung dịch chuyên dụng tránh xước."),
            WeaponPart("su30_wings", "Cánh chính & Giá treo vũ khí", "Tổng cộng 12 điểm treo tên lửa không đối không, không đối hạm và bom.", "Kiểm tra chốt khóa giá treo và dây tiếp đất tĩnh điện."),
            WeaponPart("su30_tail", "Cụm đuôi đứng kép & Cánh lái", "Tạo khả năng cơ động siêu việt ở góc tấn lớn.", "Kiểm tra độ rơ bề mặt lái trước mỗi ban bay."),
            WeaponPart("su30_engines", "2 Động cơ phản lực AL-31FP", "Công suất đẩy lớn có vòi phụt chỉnh hướng giúp đạt tốc độ Mach 2.", "Lắp nắp che cửa hút khí và ống xả sau khi tắt máy.")
        ),
        specs = listOf(
            WeaponSpec("Tổ bay", "2 phi công"),
            WeaponSpec("Tốc độ tối đa", "Mach 2,0 (~2.120 km/h trên cao)"),
            WeaponSpec("Trần bay thực tế", "17.300 m"),
            WeaponSpec("Tầm bay tối đa", "3.000 km (không tiếp dầu)"),
            WeaponSpec("Tải trọng vũ khí tối đa", "8.000 kg (12 giá treo)"),
            WeaponSpec("Vũ khí cố định", "1 pháo hàng không GSh-30-1 cỡ 30 mm (150 viên)")
        ),
        disassemblySteps = listOf(
            "QUY TRÌNH KIỂM TRA KỸ THUẬT TRƯỚC BAN BAY:",
            "1. Tháo nắp che cửa hút khí động cơ và ống không tốc.",
            "2. Kiểm tra hệ thống càng hạ cánh, áp suất lốp và phanh.",
            "3. Kiểm tra bề mặt điều khiển cánh chính, cánh đuôi.",
            "4. Kiểm tra chốt an toàn giá treo vũ khí và ghế phóng K-36DM."
        ),
        assemblySteps = listOf(
            "Đóng nắp buồng lái kiểm tra kín khít, rút cầu thang và chèn bánh trước khi lăn ra đường băng."
        ),
        safetyNotes = listOf(
            "Tuyệt đối giữ khoảng cách an toàn phía trước cửa hút khí (lực hút rất mạnh) và phía sau vòi phụt động cơ phản lực."
        ),
        quizQuestions = listOf(
            QuizQuestion("Tổ bay của máy bay tiêm kích đa năng Su-30MK2 gồm bao nhiêu người?", listOf("1 phi công", "2 phi công", "3 người", "4 người"), 1, "Su-30MK2 có buồng lái 2 chỗ ngồi: 1 phi công điều khiển và 1 sĩ quan điều khiển vũ khí."),
            QuizQuestion("Su-30MK2 có tổng cộng bao nhiêu điểm treo vũ khí dưới cánh và thân?", listOf("4 điểm", "6 điểm", "12 điểm", "20 điểm"), 2, "Su-30MK2 có 12 giá treo mang tối đa 8.000 kg vũ khí."),
            QuizQuestion("Tốc độ tối đa của Su-30MK2 đạt khoảng bao nhiêu?", listOf("Mach 0,8", "Mach 1,2", "Mach 2,0 (~2.120 km/h)", "Mach 3,5"), 2, "Su-30MK2 đạt tốc độ tối đa khoảng Mach 2,0 trên độ cao lớn."),
            QuizQuestion("Pháo hàng không gắn cố định trên Su-30MK2 có cỡ nòng bao nhiêu mm?", listOf("12,7 mm", "20 mm", "30 mm (GSh-30-1)", "40 mm"), 2, "Máy bay trang bị 1 pháo GSh-30-1 cỡ 30 mm."),
            QuizQuestion("Tầm bay tối đa không tiếp dầu của Su-30MK2 đạt khoảng bao nhiêu km?", listOf("800 km", "1.500 km", "3.000 km", "6.000 km"), 2, "Tầm bay đạt 3.000 km phù hợp tuần tra bảo vệ vùng trời và biển đảo.")
        )
    )
}

