# Tiếp tục sau review local — 05/11/2026

Chỉ phần Anh; không đánh giá hoặc thay code thành viên khác. Bản review ANHPHAM-LOCAL-REVIEW-2026-11-05.md là nhận xét tại thời điểm trước các thay đổi này.

## Đã xử lý

1. **Routing ổn định:** thêm enum PreviewPage, dùng page ID cho menu/switch và mọi nút chuyển trang. Bỏ các index 1/2/9/12/13 và substring tên trang; thêm một trang vào giữa không làm đổi đích nút hiện có.
2. **Giữ CSS class mặc định:** feedback trước đó dùng setAll(error/caption/...) và mất class `label`. Đã giữ `label` cùng class trạng thái cả khi render và khi Hủy. Kiểm tra tương tác đã phát hiện trường hợp này; sau sửa kiểm tra phản hồi Hủy/reset qua.
3. **Runtime UI:** scripts/checks/AnhPreviewCheck.java và scripts/verify-anh-preview.ps1 kiểm tra trong JavaFX runtime. Kết quả: PASS 318 assertion, 56 tổ hợp (14 trang × 4 trạng thái), 11 route bằng Button.fire, Hủy/reset và snapshot cả 14 trang ở 860×540. Không dùng Robot hoặc ghi DB/email. Đây không phải kiểm tra bàn phím/Tab qua hệ điều hành hoặc xác nhận thao tác tay của Anh.
4. **SQL nháp đã chạy:** scripts/verify-anh-schema.ps1 tạo cluster độc lập, bind 127.0.0.1:58814 với mật khẩu tạm, chạy schema-a-draft.sql và schema-a-check.sql, rollback dữ liệu test và tắt server. Không dùng database dự án, không sửa script/01_create_database_postgres.sql. Password file tạm được xóa sau kiểm tra; data/log thử còn ở LTUDJ/temp, không đưa vào commit.

## Kết quả SQL thực tế

Môi trường có PostgreSQL **17.7**, chưa có PostgreSQL 16; Docker daemon không chạy. Lần thử khởi tạo trong sandbox bị hạn chế tiến trình và đã dừng đúng tiến trình thử đó. Lần kiểm chứng ngoài sandbox trên cluster mới hoàn tất thành công, server đã tắt.

| Tình huống | Kết quả |
|---|---|
| Tạo schema, bốn bảng và index miền A từ DB sạch | PASS |
| Username trùng / trạng thái user ngoài enum | Bị từ chối đúng ràng buộc |
| Quan hệ hợp lệ có người gửi là một đầu của cặp | PASS |
| Cặp đảo chiều / tự kết bạn / người gửi ngoài cặp / cặp trùng / FK user không tồn tại | Bị từ chối đúng ràng buộc |
| Hai bên chặn nhau; bỏ một phía | Giữ được row chặn phía còn lại |
| Tự chặn | Bị từ chối đúng ràng buộc |
| Login thất bại username lạ | Lưu được với user_id=NULL |
| Xóa user có lịch sử login và block | Login giữ attempted_username/status và SET NULL user_id; block liên quan được cascade |
| Dữ liệu kiểm tra | ROLLBACK; server riêng đã tắt |

Kết quả trên **không xác nhận PostgreSQL 16** hoặc schema chung toàn nhóm. Chưa kiểm chứng migration từ action_user_id/BLOCKED hiện tại; chưa triển khai trigger/service đồng bộ block với friendship. Các điểm này đã công bố là contract chờ nhóm chốt.

## Cách chạy lại

```powershell
./scripts/verify-anh-preview.ps1
./scripts/verify-anh-schema.ps1 -PostgresBin 'C:/Program Files/PostgreSQL/17/bin'
```

Khi có bản 16, thay đường dẫn PostgresBin tương ứng. Script SQL tự tạo cluster mới trong LTUDJ/temp; nếu port thử 58814 đang có tiến trình dùng thì dừng với lỗi, không kết nối vào server đó. Không cấu hình test trỏ tới database đang sử dụng.

## Còn cần xác nhận trước bước tiếp theo

- Anh kiểm tra trực tiếp Tab/focus/cuộn và xác nhận nội dung form; dữ liệu nhập của gallery vẫn không persist khi đổi trang/trạng thái như đã công bố.
- Nhóm chốt các quyết định trong data-contract-a.md và ownership/điểm nối. SQL chạy được không có nghĩa thiết kế đã được nhóm đồng ý.
- Kiểm tra lại đúng PostgreSQL 16 trước nghiệm thu schema cuối.
- Các form tài khoản nay dùng `src/main/resources/com/group14/preview/anh/account-form.fxml`, mở được trong Scene Builder. Bảng/thống kê và các xác nhận vẫn tạo trong controller Java; chưa tách riêng.
- Đã tạo commit checkpoint `2de1291` trên nhánh `feature/anh-v1-checkpoint`; trạng thái issue V1 chưa được tick Done từ kiểm tra nháp này.

## Sửa sau code review checkpoint

- Giữ nút phụ ẩn ở màn đổi mật khẩu để không xuất hiện nút trống.
- Phản hồi Hủy trên form FXML luôn đặt lại class label/caption, kể cả từ trạng thái lỗi/thành công.
- Kiểm tra hồi quy bổ sung: nút đang hiển thị phải có nhãn; Hủy ở ba trạng thái phải có style trung tính. Tổng mới 318 assertion đạt.
- Cập nhật checklist về launcher/FXML/CSS thực tế và ghi nhận commit checkpoint đã có.
