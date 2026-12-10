# Bộ bàn giao kiểm độc lập RC — 09/12/2026

Source/scripts:848f421757c973ec92fb18db0b0368b2fa60922b của PR222. Ba role ZIP được chép nguyên byte từ bộ đã chạy full RC, không build lại. SHA-256 trong manifest.json khớp bằng chứng RC. Source archive là git archive đúng commit; không chứa .git, environment hoặc secret store cá nhân. Demo certificates/config có sẵn trong source/role package giữ nguyên phạm vi test.

Đây là candidate để Minh/Khoa kiểm độc lập, chưa phải Final V2 hoặc xác nhận #203/#204/#206 Done. Bộ ZIP này chưa được đưa lên dịch vụ chia sẻ; đường dẫn local không chứng minh Khoa đã nhận được trên máy khác.

## Chạy

Giải nén toàn bộ gói vào thư mục mới trên Windows. Chỉ kiểm hash (không DB/network/provider):

```powershell
& './review-rc.ps1'
```

Kiểm độc lập full RC: Windows desktop, JDK21, PostgreSQL16 binaries (không cần kết nối DB có sẵn). Runner tự tạo cluster/DB thử trên loopback/cổng rảnh và dừng cluster khi xong. Dùng thư mục có quyền ghi, không dùng DB sản xuất. Không cần Gemini key hoặc SMTP password; dịch vụ giả lập trong full RC.

```powershell
$env:JAVA_HOME='C:/path/to/jdk-21'
& './review-rc.ps1' -Run -PostgresBin 'C:/path/to/PostgreSQL/16/bin'
```

Runner mở UserApp/AdminApp JVM thật và ghi dist/full-rc-* trong source đã giải nén của lượt chạy. Không thao tác vào cửa sổ fixture trong khi runner chạy. Ghi nguyên log FAIL nếu có, không tăng timeout/bỏ assertion để xanh. Giữ script psql-native.ps1 cạnh v2-db.ps1 và các runner.

Nếu thiếu PG16/JDK21 hoặc initdb/port/quyền chạy không được, ghi nguyên nhân môi trường; không gọi đó là kiểm DB PASS. Khoa ghi kết quả độc lập ở #203 rồi chốt review222; Minh kiểm role package #204, Anh đối chiếu205, Minh chốt206. Review phải khác tác giả thực tế của delta.

## Phân biệt kết quả

Hash/inventory/parse trên máy Anh chỉ xác nhận bộ bàn giao. Full RC của Anh đã có evidence ở docs/v2/native-psql-acceptance-2026-12-09.md trong source archive; không thay kết quả độc lập của Khoa. Live RC/inbox trước giữ phạm vi lịch sử, không chạy lại live. Kit không chứa báo cáo học phần/video/tự đánh giá/slide.
Windows PowerShell5.1 nếu policy mặc định chặn file, có thể chạy process riêng: 

powershell.exe -NoProfile -ExecutionPolicy Bypass -File '.\review-rc.ps1'

Tùy chọn chỉ áp dụng process đó, không đổi policy máy/người dùng.
