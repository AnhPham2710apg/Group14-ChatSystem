# T15: Đóng gói fail sớm khi certs/ đầu ra có store ngoài allowlist (#220)

Quy tắc: caveman + ponytail. Không push, không merge. Không thêm Co-Authored-By hay "Generated with Claude Code".

## Bối cảnh
Worktree `C:/Users/Minh/Desktop/chatServer-t9`. Chạy `git switch feature/v2-rc-package-prep` (head `94653f2`, PR #220) trước khi sửa.
Review của Anh: `scripts/package-release.ps1` chỉ chép 2 store allowlist (`client-truststore.p12`, `server-keystore.p12`), nhưng nếu `OutDir/certs/` đã có `.p12` khác từ lượt trước thì file đó vẫn nằm trong gói. Không được tự xóa store của người dùng.

## Việc
- `scripts/package-release.ps1`: trước khi chép, nếu `OutDir/certs` đã tồn tại và có file nào không thuộc allowlist thì `throw` với thông báo nêu tên file và cách xử lý (chọn OutDir khác hoặc tự dọn). Sau khi chép, kiểm inventory cuối của `OutDir/certs` đúng bằng allowlist, lệch thì `throw`.
- `scripts/verify-release-preflight.ps1` hoặc script check sẵn có: thêm ca đóng gói vào OutDir cũ có file đánh dấu giả `certs/extra-marker.p12` (nội dung giả, không phải secret), kỳ vọng script fail và file đánh dấu vẫn còn (không bị xóa). Nếu khó gắn vào preflight, viết một lệnh PowerShell ngắn trong results thay thế.
- Commit: `fix(release): dừng đóng gói khi certs đầu ra có store ngoài allowlist`.

## Không được đụng
`src/**`, migration, file ngoài 2 script trên.

## Cách kiểm tra (Git Bash; chép output vào results/T15.md, không commit results)
```
cd C:/Users/Minh/Desktop/chatServer-t9
MSYS_NO_PATHCONV=1 docker run --rm -v "C:/Users/Minh/Desktop/chatServer-t9:/src" -v "C:/Users/Minh/.m2:/root/.m2" -w /src maven:3.9-eclipse-temurin-21 sh -c "mvn -q --batch-mode --no-transfer-progress clean verify && mvn -q --batch-mode --no-transfer-progress dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency && echo BUILD_OK"
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/package-release.ps1 -OutDir target/t15-clean        # phải OK
mkdir -p target/t15-dirty/certs && echo fake > target/t15-dirty/certs/extra-marker.p12
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/package-release.ps1 -OutDir target/t15-dirty; echo exit=$?   # phải fail, marker còn
ls target/t15-dirty/certs
```
Thêm: `PGOPTIONS='-c client_min_messages=warning' powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-release-preflight.ps1 -PostgresBin 'C:/Users/Minh/AppData/Local/Temp/chatserver-t8-edb-16.16/pgsql/bin' -SkipBuild` phải PASS (JAVA_HOME như T14: `C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9`).

## Tiêu chí xong
Commit trên `feature/v2-rc-package-prep`, các lệnh trên đúng kỳ vọng, `results/T15.md` có output và mục "Giải thích cho vấn đáp".
