# Kiểm chứng baseline V1 ngày 15/11/2026

## Mã nguồn và phạm vi

- Repo: AnhPham2710apg/Group14-ChatSystem; dev `53affb1378014dedefca9bd21755fd24e2ac12af`.
- Worktree kiểm tra: `C:/Users/admin/Downloads/LTUDJ/verify-current-dev`, detached baseline; sạch trước khi chạy.
- #64 merge `74eab49`; #69 merge `53affb1`; DB #68 merge `d5a6bbb`. #53 đóng không merge. Baseline dùng để nghiệm thu đề xuất; chưa phải tag nộp hay main.
- Tài liệu này ghi kiểm tra do trợ lý chạy local, không thay xác nhận thủ công của thành viên.

## JavaFX

JDK 21, JavaFX 21.0.2 Windows x64 đầy đủ. Từ thư mục repo:

```powershell
.\scripts\verify-shared-ui.ps1 -JavaFxSdk 'C:\duong-dan\javafx-sdk-21.0.2'
```

Exit code 0: AnhPreviewCheck PASS 574 assertions (56 page/state combinations, 14 small-size snapshots, 42 responsive layouts); SharedUiCheck PASS 32; ComposerInputCheck PASS 19; AdminStatsReviewCheck PASS; SpamReasonCheck PASS 7; ApplicationFlowCheck PASS 42; AdminAccountReviewCheck PASS 16. Các bước capture chat và 22 ảnh theme thành công.

Không bao phủ bàn phím native, DPI/màn hình thực tế, backend, DB hay email. Ảnh phát sinh được phục hồi về bản tracked sau chạy để giữ worktree sạch; lần đồng bộ tài liệu không đưa ảnh mới vào repo. Các kết quả này có trước thay đổi tài liệu trên nhánh hiện tại, không phải lần chạy lại sau chỉnh code.

## PostgreSQL

PostgreSQL SERVER 16.16, cluster kiểm tra mới độc lập:

```powershell
.\scripts\verify-v1-schema.ps1 -PostgresBin 'C:\duong-dan\pgsql\bin'
```

Exit code 0, PASS 76 integrated schema assertions và 3 ca hai kết nối:

1. Tranh chuyển OWNER được serialize; chuyển theo đích cũ bị từ chối.
2. Tạo trùng hội thoại DIRECT chỉ một giao dịch commit.
3. Đóng nhóm chặn thao tác thêm thành viên đang đợi lock.

Cluster đã dừng sau kiểm tra. Không dùng DB thật hoặc xóa volume đang có dữ liệu. Không chứng minh phân quyền service, kết nối UI–DB hay toàn bộ nghiệp vụ V2.

## Dấu vết và cửa tiếp theo

Log local trong workspace cha: `temp/v1-final-ui-assessment.log` và `temp/v1-final-db-assessment.log`. Hai file log không được đính kèm/đưa vào gói nộp trong thay đổi tài liệu này; có thể chạy lại bằng lệnh ở trên. Không ghi thời lượng hoặc timestamp chi tiết chưa lưu.

Tiếp tục [ma trận 31 màn hình](screen-matrix.md), [luồng ứng dụng](application-flow.md), [DB chung](database-v1.md). Nhóm còn kiểm tra thao tác Windows, đối chiếu ảnh/ERD/báo cáo và chạy từ gói giải nén sạch trước khi đóng nghiệm thu. Không tick Done Project chỉ vì PR đã merge.
