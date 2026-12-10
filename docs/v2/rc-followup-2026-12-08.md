# Kiểm tra bàn giao và đồng bộ UI — 08/12/2026

Base kiểm: PR #207, `1f0b14fb050416537c90ce76b65efae6cf578cbf`. Thay đổi giao diện: [PR #208](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/208), production `7f2ed747f64045c9b448a228008dd7051342d7cb` (tiếp nối `e5f735b`). Không merge dev/main, không tự approve và không nhận full V2 đã xong.

## Minh/Khoa đã bàn giao gì?

Đã fetch remote, kiểm head PR và comment của 12 task còn phụ thuộc. Snapshot JSON lưu thời điểm kiểm và SHA cụ thể, không suy ra mức hoàn thành từ board.

| Phần | Bằng chứng mới nhất thấy trên GitHub | Kết luận tích hợp |
|---|---|---|
| Minh R01 #163 | `1b0bad3`, commit tối 07/12; thêm 8 dòng containment/chép launcher | 7 câu lệnh thực thi đều đã có trong #187/#207; không cherry-pick trùng hoặc ghi đè helper secret mới |
| Minh search/CLEAR #191/#192 | Chưa có comment/head bàn giao mới; nguồn #159 `34ebec7`, #158 `6a95b5f` | Không nhận đã sửa global hit ngoài danh sách hoặc CLEAR khi đang AROUND/trang cũ |
| Minh device/envelope/encrypted backend/fault #196/#197/#201 | Chưa có bản bàn giao mới trong phạm vi đã kiểm | Chưa đủ để nối runtime mã hóa |
| Khoa crypto #173/#195 | #173 vẫn `472a9bc`, draft từ 03/12 | Primitive/store/envelope có source riêng, chưa chứng minh runtime hai client đã ghép |
| Khoa crypto UI/rotation/G06 #198–#200 | Chưa thấy head/comment bàn giao mới | Không ghép WIP cục bộ hoặc bỏ fail-closed để làm RC |
| DB/package/bundle #203/#204/#206 | Các task còn mở, chưa có bàn giao RC hoàn chỉnh | Preflight regular chat không thay thế nghiệm thu code cuối có E2EE |

“Chưa thấy bàn giao” không có nghĩa thành viên chưa làm trên máy cá nhân. Source hiện tại vẫn chặn encrypted create/send; UI CLEAR lấy `rows.lastKey()`, global hit vẫn tìm conversation trong danh sách đang tải. Không có bằng chứng code mới để phủ nhận các khoảng thiếu này.

Đã trả lời dứt khoát [câu hỏi của Minh ở #188](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/188#issuecomment-7506389009): dùng nhánh tích hợp, không merge chồng chuỗi C01–C06/#163 rồi rebase lại. Giữ PR gốc mở làm lịch sử tác giả/review tới khi #202 đạt. Minh có thể bắt đầu từ #207/1f0b14f; PR #208 không sửa LiveDirectPane đang giao Minh.

## Giao diện đã sửa thực tế

Giữ token V1: teal `#176b67`, rail `#0f4f4c`, nền `#f3f6f5`, panel trắng, màu chọn `#e6f1ef`, Segoe UI. Không tạo nhận diện mới hoặc đưa dữ liệu preview vào màn live.

- Social: thay dropdown bằng dải tab Bạn bè/Lời mời/Tìm người/Đã chặn; header trắng, tên và trạng thái tách rõ, avatar và action row theo V1. Tab tiếp tục dùng cùng enum, query, revision/debounce và service thật.
- Nhóm: bỏ zebra/selection xám mặc định, dùng card trắng và màu chọn V1; role hiển thị tiếng Việt ở cell, giữ giá trị protocol/luật quyền. Pane tự nạp stylesheet để dùng riêng cũng đúng theme.
- Admin: menu cuộn trong rail để logout vẫn nhìn thấy ở cửa sổ thấp; giữ toàn bộ route/handler. Biểu đồ có tiêu đề/nhãn trục, card chung và không chụp trạng thái animation dang dở. Thông báo bảng rỗng dùng tiếng Việt.
- Chat/auth/profile/password và dialog dùng chung giữ thiết kế đã có; regression kiểm lại hành vi, không tuyên bố viết lại toàn bộ các màn này. UI E2EE mới còn chưa được bàn giao nên chưa thể nghiệm thu thiết kế phần đó.

## Kiểm thử và giới hạn

| Lượt | Actual và phạm vi |
|---|---|
| Baseline #207 | 7 bộ UI, 253 checks PASS; PG16/TLS/JavaFX thật |
| Sau sửa Social/Nhóm/menu | 7 bộ UI, 253 checks PASS: Account54, Direct37, GroupSend26, M2 22, Workspace34, Completion40, DirectFailure40 |
| Sau bổ sung nhãn/chart | M2Ui23 + M2Workspace34 PASS; các quyền nhóm/roster/rename/remove/spam/biểu đồ vẫn dùng server thật |
| Sau sửa cuối thông báo rỗng | CodeAUi61 PASS: online/search → nhóm commit thật, peer thấy nhóm, cancel/stale action/nháp/revoke, cột Admin, tab active và logout/menu ở cửa sổ thấp |
| Preflight cuối | PASS: role ZIP/entrypoint/jdeps; DIRECT sender6/peer3; hai UserApp JVM sender11/peer7; M2 full10/restored4; GROUP thường full7/restored5; API full12/restored3; User5/Admin3 smoke; DB restore/đổi port |
| Build | Release Maven BUILD SUCCESS; Architecture5139 + negative fixtures; ba role JAR/manifest/boundary PASS ở lượt build theme; role package cuối được kiểm bằng preflight |

Các lượt UI trên có ca trùng nhau, không cộng thành số trường hợp độc lập. Lượt 253 sau sửa được chạy trước phần nhãn/chart; hai bộ targeted sau đó xác nhận các thay đổi cuối. Các log đều giữ lại theo đúng lượt, không gộp thành một full RC.

Preflight regular code được ghi ở `package-localized-final.log`: role ZIP giải nén, hai UserApp JVM, DIRECT/GROUP thường, DB fresh/upgrade/rerun/rollback/backup-restore và đổi DB/port. Đây không phải nghiệm thu E2EE. Không gọi SMTP/Gemini thật, không đổi credentials hay cấu hình Google Cloud trong lượt follow-up.

## #202/#205 còn thiếu gì?

Cả hai giữ mở/In Progress: cần head bàn giao search/CLEAR, device/envelope/encrypted backend, crypto UI/rotation và G06/fault; sau đó review khác tác giả, ghép theo dependency và chạy RC đầy đủ. #207 và #208 cũng cần review độc lập. Không dùng CI xanh, UI đẹp hoặc preflight regular để thay những điều kiện này.

Video/báo cáo học phần/slide vẫn để sau code. Tài liệu này chỉ ghi tình trạng và bằng chứng kỹ thuật.

## Ảnh render từ lần chạy thật

Bạn online và action thật:

![Social online sau đồng bộ](../ai-evidence/member1_24127014/rc-followup-2026-12-08/after/social-online-unified.png)

Nhóm thật và role tiếng Việt:

![Quản lý nhóm sau đồng bộ](../ai-evidence/member1_24127014/rc-followup-2026-12-08/after/m2-workspace-group.png)

Biểu đồ Admin:

![Biểu đồ theo V1](../ai-evidence/member1_24127014/rc-followup-2026-12-08/after/admin-chart-unified.png)

Menu Admin khi cửa sổ thấp:

![Admin compact](../ai-evidence/member1_24127014/rc-followup-2026-12-08/after/admin-navigation-compact.png)

[Snapshot repo](../ai-evidence/member1_24127014/rc-followup-2026-12-08/repo-snapshot.json), [metadata](../ai-evidence/member1_24127014/rc-followup-2026-12-08/run-metadata.json), [hash/log/ảnh trước-sau](../ai-evidence/member1_24127014/rc-followup-2026-12-08/). CI cuối và reviewer xem trực tiếp PR #208.

Quét secret bằng chính hai giá trị đang cấu hình (đọc từ store, không xuất giá trị): 2223 Git blobs, 860 files, 28 archive paths/28 unique nested archives/8290 entries; 0 match, 0 Google-key-shaped candidate, 0 skipped. Đây là phạm vi local ghi trong JSON, không chứng nhận cloud hoặc toàn máy.
