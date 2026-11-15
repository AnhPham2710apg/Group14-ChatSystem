# Kết quả và kiểm chứng công việc Anh — tổng hợp 14/11/2026

Tài liệu này là **tóm tắt có dẫn nguồn**, không phải nguyên văn phản hồi AI hoặc toàn bộ terminal log. Không gọi kiểm tra do Codex chạy là việc Anh tự chạy. Prompt gốc được trích chọn ở [lượt chưa xác định ngày](conversation-prompts-undated.md) và [14/11](session-2026-11-14-prompts.md).

## Phần AI thực hiện / sản phẩm kiểm tra được

| Công việc | Sản phẩm, nguồn | Kết quả và giới hạn |
|---|---|---|
| Checkpoint A, JavaFX | [PR #37](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/37), [nhật ký 05/11](2026-11-05-independent-v1.md), [rà bố cục](../../v1/anh-layout-review.md) | Gallery 14 trang A, form dùng lại, cấu hình Maven/SDK và 22 ảnh A. Kết quả từng mốc giữ trong log gốc; snapshot tự động không phải ảnh thao tác tay |
| Miền A | [PR #53](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/53), head ad8ca5a | Contract/DDL/check riêng; PR còn Draft, chưa ghép DDL chính. Minh báo chạy PG16.15 đạt ở comment #53; không nhận kết quả của Minh là Anh tự chạy |
| UI chung | [PR #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/60), head 7e1f94b | Shared CSS/dialog/shell; sửa trùng hội thoại, self-chat fixture và compact panel. Minh approve sau test Windows DPI125/150; không gán test native đó cho Anh |
| Công cụ đóng gói | [PR #58](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/58), [PR #56](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/56) head f100206 | Mang lib tracked, giữ ảnh commit một chỗ, chuẩn hóa ZIP entry `/`. Ngày 14/11 Codex re-test fixture TEST ONLY: DryRun/ZIP/giải nén/SDK CompileOnly 23 source/Maven JDK21 offline verify đạt; 206 entry, không backslash/ảnh lặp; thiếu report/evidence dừng exit1. Không phải ZIP nộp thật |
| Phối hợp/hồ sơ | [PR #59](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/59), [PR #62](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/62) | Cập nhật source/ảnh C04 và dữ kiện Anh; #62 có ma trận 31 ID, checklist V1, bản đồ tích hợp DB và câu hỏi chờ #50. #62 chưa merge |
| Review tài liệu Minh | [PR #61](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/61), head f22fa0a | Đọc diff, kiểm tra link mới và đối chiếu phản hồi GitHub; approve tài liệu. Không xác minh transcript riêng/Google Docs hoặc trải nghiệm cá nhân thay Minh |

## Kiểm chứng trực tiếp sau merge ngày 14/11

Theo người dùng đồng ý, Codex merge đúng head được review/CI xanh của #59/#60/#56/#61 → dev. Dev đạt `41fe4ddfe52d771e9a420b0d8a8a6348876150df`; main giữ `ed975bf`. Không merge #53/#62.

- Checkout local verify-current-dev sạch sang đúng dev trên; Maven JDK21 offline `clean verify`: **BUILD SUCCESS**, 27 source. Maven không có test suite nghiệp vụ, không gọi Maven xanh là kiểm chứng chức năng toàn hệ thống.
- Chạy `scripts/verify-shared-ui.ps1` với SDK Windows JavaFX21.0.2 đầy đủ: **AnhPreviewCheck 574 assertion**, **SharedUiCheck 38 check**, **AdminStatsReviewCheck PASS**, capture C01–C08 và 22 ảnh A hoàn tất.
- [CI dev](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/43561023330): success trên 41fe4dd.
- #62 retarget về dev, rebase và giữ các mục log ngày 11/12/14 khi giải quyết conflict. Nhánh tài liệu được kiểm tra đủ 31 ID duy nhất và link source/ảnh tồn tại; không gọi đây là đủ ba xác nhận ma trận.

Lệnh tái hiện build/UI (sau khi có JDK21, SDK phù hợp và dependency Maven):

```powershell
mvn clean verify
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-shared-ui.ps1 -JavaFxSdk '<JavaFX Windows SDK 21.0.2 đầy đủ>'
```

## Những việc người dùng đã thể hiện trong hội thoại

- Chọn JavaFX và yêu cầu tương thích code Minh, yêu cầu form/cửa sổ gọn hơn, chỉ ra vị trí mật khẩu/xác nhận chưa hợp lý và đưa ảnh tham chiếu.
- Yêu cầu mở UI tự test; sau đó nhắn “OK đã được”. Câu này xác nhận phản hồi về bản đã mở, **không đủ để suy ra** đã test mọi route, DPI hoặc mọi phiên bản sau đó.
- Nhấn mạnh ranh giới V1/V2, muốn có subtask rõ cho ba người và có review trước khi ghép.
- Ngày 14/11 đặt điều kiện hỏi trước merge, sau đó đồng ý riêng bốn PR nêu trên; xác nhận evidence văn bản được chấp nhận và chọn tổ chức giống Minh.

## Còn thiếu / không xác nhận thay

- Không có lịch sử gốc Gemini #001/#002 trong ngữ cảnh hiện tại. Các timestamp/model/prompt/tự thực hiện của hai mục cũ cần Anh đối chiếu; hai file ảnh dự kiến chưa tồn tại. Bản prompt V1 này không thay thế lịch sử Gemini thiếu.
- Các lượt prompt cũ được trích không có timestamp; không dùng ngày commit hoặc ngày tạo file để gán ngày giờ cho chúng.
- Chưa tự xác nhận kiến thức học được, tỷ lệ đóng góp hay trải nghiệm cá nhân của Anh; Anh cần đọc và ghi đúng thực tế.
- Chưa chạy lại OS keyboard/Tab/DPI thủ công trên dev tích hợp; chưa có DDL/seed/ERD tích hợp cuối, báo cáo PDF/DOCX hoàn chỉnh, ảnh commit Anh/Khoa hoặc ZIP nộp thật.
- File văn bản evidence AI và **ảnh lịch sử commit bắt buộc của #28** là hai loại tài liệu riêng; việc chấp nhận văn bản AI không loại bỏ ảnh commit V1.
