# T5 — Đóng gói và khung báo cáo V1

## Kế hoạch và tiến độ
1. Đã đọc spec, hướng dẫn repo, issue #27/#28/#30 và assignee #19–#30.
2. Đang tạo script và khung báo cáo trong đúng phạm vi cho phép.
3. Sẽ kiểm tra bằng PowerShell 5.1 với dữ liệu tạm, kiểm tra link, review diff và commit.

## Phát hiện
- Chỉ có T5-spec.md chưa theo dõi khi bắt đầu; không sửa/commit file này.
- Không có AGENTS.md và _ref/Quy-dinh-su-dung-AI.md trong worktree; áp dụng hướng dẫn được cung cấp và docs/AI_RULES.md.
- DryRun cảnh báo thiếu ảnh/thành viên theo tiêu chí nghiệm thu; chế độ thật coi đây là lỗi.
- Chỉ ghi kế hoạch trong results/T5.md vì spec giới hạn danh sách file được tạo.

- Đã tạo script, hướng dẫn ảnh Git và khung báo cáo 31 màn hình; bước tiếp theo là kiểm tra thật.

## Kiểm tra thật
PowerShell: 5.1.26100.9711


### DryRun default
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -DryRun
WARNING: No Git commit images in: docs/v1/git-commits
WARNING: Missing Git image member directory: anh
WARNING: Missing Git image member directory: minh
WARNING: Missing Git image member directory: khoa
WARNING: Missing report: supply -Report with a .pdf or .docx file.
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
Dry run complete; no ZIP created.
Exit: 0
```

### Package fixtures outside repo
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-661e93b09ff1495e8262efdf764b8b60\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-661e93b09ff1495e8262efdf764b8b60\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-661e93b09ff1495e8262efdf764b8b60\output
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
git/anh/nested/fixture.png
git/khoa/nested/fixture.png
git/minh/nested/fixture.png
Fixture Report.pdf
ZIP root entries:
Fixture Report.pdf
git
README.md
script
src
Created ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-661e93b09ff1495e8262efdf764b8b60\output\Group14-V1.zip
Exit: 0
```

ZIP content assertion: PASS (50 entries); all tracked src/script files, README, report and three nested image paths match exactly. Roots: Fixture Report.pdf, git, README.md, script, src.

Removed temporary fixtures and ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-661e93b09ff1495e8262efdf764b8b60

## Kiểm tra thật
PowerShell: 5.1.26100.9711


### DryRun default
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -DryRun
WARNING: No Git commit images in: docs/v1/git-commits
WARNING: Missing Git image member directory: anh
WARNING: Missing Git image member directory: minh
WARNING: Missing Git image member directory: khoa
WARNING: Missing report: supply -Report with a .pdf or .docx file.
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
Dry run complete; no ZIP created.
Exit: 0
```

### Package fixtures outside repo
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
git/anh/nested/fixture.png
git/khoa/nested/fixture.png
git/minh/nested/fixture.png
Fixture Report.pdf
ZIP root entries:
Fixture Report.pdf
git
README.md
script
src
Created ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output\Group14-V1.zip
Exit: 0
```

ZIP content assertion: PASS (50 entries); all tracked src/script files, README, report and three nested image paths match exactly. Roots: Fixture Report.pdf, git, README.md, script, src.

### Refuse overwrite
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : ZIP already exists: 
C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output\Group14-V1.zip. Use -Force to 
replace it.
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Force overwrite
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output -Force
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
git/anh/nested/fixture.png
git/khoa/nested/fixture.png
git/minh/nested/fixture.png
Fixture Report.pdf
ZIP root entries:
Fixture Report.pdf
git
README.md
script
src
Created ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output\Group14-V1.zip
Exit: 0
```

### Missing report with valid images
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output -ZipName missing-report.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : Missing report: supply -Report with a .pdf or .docx file.
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Missing khoa directory
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output -ZipName missing-member.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : Missing Git image member directory: khoa
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Member directory without image
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output -ZipName empty-member.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : No Git commit images for member: khoa
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### No images default in real package
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\Fixture Report.pdf -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output -ZipName no-images.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : No Git commit images in: docs/v1/git-commits
Missing Git image member directory: anh
Missing Git image member directory: minh
Missing Git image member directory: khoa
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Invalid report extension
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images\ignored.txt -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e\output -ZipName invalid-report.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : Report must be .pdf or .docx.
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

Report assertions PASS: 5 sections; 31 screen IDs; 38 existing local links (35 image links); 76 source references; screen descriptions blank.

Removed temporary fixtures and ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-540406bcaffc434591283e4445fa6e4e

## Ghi chú kiểm tra ban đầu
- Harness tạm lần đầu gặp lỗi parse do dấu backtick trong chuỗi Markdown; sửa cách ghép chuỗi trong harness, không phải script đóng gói.
- Lần chạy kế tiếp tạo ZIP và kiểm tra 50 entries thành công, nhưng harness dừng khi PowerShell 5.1 coi stderr của ca lỗi dự kiến là NativeCommandError với ErrorActionPreference Stop; đã đổi harness sang Continue chỉ trong lúc gọi tiến trình con, rồi kiểm tra exit code rõ ràng.
- Khi ghép bảng ban đầu, parser ảnh C lấy nhầm đoạn trước dấu chấm phẩy trong ma trận; đã sửa, hiện có 35 link ảnh thực tế.
- Thêm kiểm tra đường dẫn staging trước khi xóa đệ quy; sẽ chạy lại toàn bộ harness trên bản cuối.

## Kiểm tra thật
PowerShell: 5.1.26100.9711


### DryRun default
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -DryRun
WARNING: No Git commit images in: docs/v1/git-commits
WARNING: Missing Git image member directory: anh
WARNING: Missing Git image member directory: minh
WARNING: Missing Git image member directory: khoa
WARNING: Missing report: supply -Report with a .pdf or .docx file.
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
Dry run complete; no ZIP created.
Exit: 0
```

### Package fixtures outside repo
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
git/anh/nested/fixture.png
git/khoa/nested/fixture.png
git/minh/nested/fixture.png
Fixture Report.pdf
ZIP root entries:
Fixture Report.pdf
git
README.md
script
src
Created ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output\Group14-V1.zip
Exit: 0
```

ZIP content assertion: PASS (50 entries); all tracked src/script files, README, report and three nested image paths match exactly. Roots: Fixture Report.pdf, git, README.md, script, src.

### Refuse overwrite
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : ZIP already exists: 
C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output\Group14-V1.zip. Use -Force to 
replace it.
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Force overwrite
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output -Force
Package files:
src/main/java/com/group14/admin/AdminApp.java
src/main/java/com/group14/admin/AdminLauncher.java
src/main/java/com/group14/admin/controllers/AdminDashboardController.java
src/main/java/com/group14/common/config/AppConfig.java
src/main/java/com/group14/common/models/User.java
src/main/java/com/group14/common/security/TLSUtil.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/java/com/group14/preview/anh/AnhPreviewApp.java
src/main/java/com/group14/preview/anh/AnhPreviewController.java
src/main/java/com/group14/preview/anh/AnhPreviewLauncher.java
src/main/java/com/group14/preview/anh/PreviewLayout.java
src/main/java/com/group14/preview/anh/PreviewPage.java
src/main/java/com/group14/preview/khoa/AdminPreviewController.java
src/main/java/com/group14/preview/khoa/AdminStatsLauncher.java
src/main/java/com/group14/preview/khoa/AdminStatsPreview.java
src/main/java/com/group14/preview/khoa/SocialPreviewApp.java
src/main/java/com/group14/preview/khoa/SocialPreviewLauncher.java
src/main/java/com/group14/server/ServerMain.java
src/main/java/com/group14/user/UserApp.java
src/main/java/com/group14/user/UserLauncher.java
src/main/java/com/group14/user/controllers/MainChatController.java
src/main/java/com/group14/user/controllers/SocialPreviewController.java
src/main/java/com/group14/user/controllers/SpamReportDialogController.java
src/main/resources/certs/chat_keystore.p12
src/main/resources/com/group14/admin/styles/admin-style.css
src/main/resources/com/group14/admin/views/admin-dashboard.fxml
src/main/resources/com/group14/common/styles/tokens.css
src/main/resources/com/group14/preview/anh/account-form.fxml
src/main/resources/com/group14/preview/anh/preview.css
src/main/resources/com/group14/preview/anh/preview.fxml
src/main/resources/com/group14/preview/khoa/activity.fxml
src/main/resources/com/group14/preview/khoa/admin-preview.css
src/main/resources/com/group14/preview/khoa/admin-preview.fxml
src/main/resources/com/group14/preview/khoa/chart.fxml
src/main/resources/com/group14/preview/khoa/groups.fxml
src/main/resources/com/group14/preview/khoa/registrations.fxml
src/main/resources/com/group14/preview/khoa/reports.fxml
src/main/resources/com/group14/preview/khoa/social-shell.css
src/main/resources/com/group14/user/styles/social-preview.css
src/main/resources/com/group14/user/styles/user-style.css
src/main/resources/com/group14/user/views/main-chat.fxml
src/main/resources/com/group14/user/views/social-view.fxml
src/main/resources/com/group14/user/views/spam-report-dialog.fxml
script/01_create_database_postgres.sql
script/02_dummy_data_postgres.sql
README.md
git/anh/nested/fixture.png
git/khoa/nested/fixture.png
git/minh/nested/fixture.png
Fixture Report.pdf
ZIP root entries:
Fixture Report.pdf
git
README.md
script
src
Created ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output\Group14-V1.zip
Exit: 0
```

### Missing report with valid images
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output -ZipName missing-report.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : Missing report: supply -Report with a .pdf or .docx file.
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Missing khoa directory
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output -ZipName missing-member.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : Missing Git image member directory: khoa
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Member directory without image
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\Fixture Report.pdf -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output -ZipName empty-member.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : No Git commit images for member: khoa
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### No images default in real package
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\Fixture Report.pdf -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output -ZipName no-images.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : No Git commit images in: docs/v1/git-commits
Missing Git image member directory: anh
Missing Git image member directory: minh
Missing Git image member directory: khoa
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

### Invalid report extension
```text
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images\ignored.txt -GitImages C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\images -OutDir C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb\output -ZipName invalid-report.zip
C:\Users\Minh\Desktop\chatServer-t5\scripts\package-v1.ps1 : Report must be .pdf or .docx.
    + CategoryInfo          : NotSpecified: (:) [Write-Error], WriteErrorException
    + FullyQualifiedErrorId : Microsoft.PowerShell.Commands.WriteErrorException,package-v1.ps1
 
Exit: 1
```

Report assertions PASS: 5 sections; 31 screen IDs; 38 existing local links (35 image links); 76 source references; screen descriptions blank.

Removed temporary fixtures and ZIP: C:\Users\Minh\AppData\Local\Temp\group14-t5-test-e384afd083fd4ec885ef27df2dbc18eb

## Kết quả và file thay đổi
- `scripts/package-v1.ps1`: đóng gói PowerShell 5.1, chỉ lấy src/script theo Git, chép ảnh theo cấu trúc thành viên, báo cáo PDF/DOCX và README gốc, kiểm tra thiếu dữ liệu, DryRun, chống ghi đè và Force, mở lại ZIP liệt kê cấp gốc.
- `docs/v1/git-commits/README.md`: hướng dẫn cung cấp ảnh commit thật và chạy script.
- `docs/v1/report/BaoCao-V1-khung.md`: đúng 5 mục, 12 issue lấy assignee thật, 31 màn hình theo ma trận, 35 link ảnh; không viết mô tả hoặc phần trăm đóng góp thay thành viên.
- `.gitignore`: chỉ thêm `dist/`.
- `results/T5.md`: kết quả/kiểm tra và giải thích, không commit.
- Toàn bộ harness cuối đã chạy exit 0; các ca lỗi dự kiến exit 1. `git diff --check` exit 0, không có output.

## Vấn đề còn lại và giới hạn
- Chưa có ảnh commit thật của cả ba hoặc báo cáo PDF/DOCX thật, nên chưa tạo gói nộp chính thức.
- B04, B06, B07, B08, B09, B10 chưa có ảnh trong worktree; đã ghi rõ trong khung.
- Thành viên phải tự viết nội dung, xác nhận tỷ lệ tổng 100, hoàn thiện ERD/data dictionary sau #50 và DDL tích hợp; PR #55 vẫn OPEN/chưa merge khi kiểm tra.
- Chưa chạy Maven/JavaFX/PostgreSQL vì không sửa source/schema; không khẳng định gói nộp đã mở UI hay chạy DB sạch.
- Script kiểm tra loại file bằng phần mở rộng, không xác nhận tính thật của ảnh Git hoặc nội dung/độ đầy đủ của báo cáo. Fixture PDF và PNG chỉ dùng kiểm tra đóng gói, không phải bằng chứng học thuật; đã xóa ZIP và fixture sau kiểm tra.
- Không push, không sửa nhật ký AI/minh chứng; điều phối cần ghi nhật ký thực tế theo quy định nhóm.

## Giải thích cho vấn đáp
1. Script nhận thư mục xuất ZIP, tên ZIP, báo cáo và thư mục ảnh. DryRun chỉ liệt kê; Force cho phép thay ZIP cũ.
2. Script chuyển về gốc repo theo vị trí của chính script, nên có thể gọi từ nơi khác. Khi xong, trả lại thư mục ban đầu.
3. Với src và script, gọi git ls-files để lấy danh sách file được Git quản lý. Kiểm tra từng file còn trên đĩa; lọc thư mục build và file IDE. README phải tồn tại.
4. Tìm ảnh dưới thư mục GitImages, giữ đường dẫn con, kiểm tra anh/minh/khoa và mỗi người có ảnh. Chế độ thật dừng khi thiếu; DryRun cảnh báo để nhóm biết cần bổ sung.
5. Báo cáo cần là file PDF hoặc DOCX tồn tại; DryRun có thể thiếu báo cáo. Không đọc hay viết nội dung báo cáo thay thành viên.
6. In danh sách file sẽ đóng gói. Kiểm tra ZIP cũ để không vô tình ghi đè khi chưa dùng Force.
7. Tạo thư mục staging có tên ngẫu nhiên trong TEMP. Chép từng file nguồn/script theo danh sách Git, ảnh vào git/, báo cáo và README vào gốc.
8. Dùng thư viện .NET có sẵn tạo ZIP từ nội dung staging, rồi mở lại bằng ZipFile.OpenRead để in các mục cấp gốc. Dispose đóng file ZIP trước khi di chuyển tới thư mục đích.
9. Bắt lỗi và trả exit 1; thành công trả 0. Finally kiểm tra staging nằm trực tiếp trong TEMP rồi xóa staging và trả lại thư mục làm việc, kể cả khi có lỗi.

## Harness tự kiểm tra đã chạy
Harness nằm trong TEMP, chỉ dùng fixture TEMP, không sửa src/script hoặc ảnh repo. Nội dung dưới đây là lệnh kiểm tra có thể chạy lại sau khi lưu ra TEMP; output thật của các lần chạy đã ghi phía trên.
```powershell
$ErrorActionPreference = 'Stop'
Set-Location 'C:\Users\Minh\Desktop\chatServer-t5'
$repoRoot = (Get-Location).Path
$log = Join-Path $repoRoot 'results/T5.md'
Add-Content $log "`n## Kiểm tra thật`nPowerShell: $($PSVersionTable.PSVersion)`n" -Encoding UTF8
function Invoke-Package([string]$Label, [string[]]$Arguments, [bool]$ShouldPass) {
    $ErrorActionPreference = 'Continue'
    $output = & powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 @Arguments 2>&1
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    Add-Content $log (("`n### " + $Label + "`n") + '```text' + "`npowershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 " + ($Arguments -join ' ') + "`n" + ($output -join "`n") + "`nExit: $code`n" + '```') -Encoding UTF8
    Write-Output "$Label exit=$code"
    if (($code -eq 0) -ne $ShouldPass) { throw "Unexpected exit for $Label" }
}
$tempRoot = Join-Path ([IO.Path]::GetTempPath()) ('group14-t5-test-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tempRoot | Out-Null
try {
    Invoke-Package 'DryRun default' @('-DryRun') $true
    if (Test-Path 'dist') { throw 'DryRun created dist' }
    $images = Join-Path $tempRoot 'images'
    foreach ($member in @('anh','minh','khoa')) {
        $dir = Join-Path $images ($member + '/nested')
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        # Valid 1x1 PNG fixture, never commit or treat as evidence.
        [IO.File]::WriteAllBytes((Join-Path $dir 'fixture.png'), [Convert]::FromBase64String('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII='))
    }
    Set-Content (Join-Path $images 'ignored.txt') 'not an image'
    $report = Join-Path $tempRoot 'Fixture Report.pdf'
    Set-Content $report '%PDF-1.4 TEST FIXTURE ONLY'
    $outDir = Join-Path $tempRoot 'output'
    $baseArgs = @('-Report',$report,'-GitImages',$images,'-OutDir',$outDir)
    Invoke-Package 'Package fixtures outside repo' $baseArgs $true
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zipPath = Join-Path $outDir 'Group14-V1.zip'
    $archive = [IO.Compression.ZipFile]::OpenRead($zipPath)
    try {
        $actual = @($archive.Entries | ForEach-Object { $_.FullName.Replace('\','/') } | Sort-Object)
        $expected = @(@(git ls-files src script) + @('README.md','Fixture Report.pdf','git/anh/nested/fixture.png','git/minh/nested/fixture.png','git/khoa/nested/fixture.png') | Sort-Object)
        $difference = @(Compare-Object $actual $expected)
        if ($difference.Count) { throw ('Unexpected ZIP entries: ' + ($difference | Out-String)) }
        $roots = @($actual | ForEach-Object { $_.Split('/')[0] } | Sort-Object -Unique)
        if (($roots -join ',') -ne 'Fixture Report.pdf,git,README.md,script,src') { throw 'Wrong ZIP roots' }
        Add-Content $log "`nZIP content assertion: PASS ($($actual.Count) entries); all tracked src/script files, README, report and three nested image paths match exactly. Roots: $($roots -join ', ')." -Encoding UTF8
        Write-Output "ZIP content assertion PASS ($($actual.Count) entries)"
    } finally { $archive.Dispose() }
    $hashBefore = (Get-FileHash $zipPath).Hash
    Invoke-Package 'Refuse overwrite' $baseArgs $false
    if ((Get-FileHash $zipPath).Hash -ne $hashBefore) { throw 'Existing ZIP changed on refusal' }
    Invoke-Package 'Force overwrite' ($baseArgs + '-Force') $true
    Invoke-Package 'Missing report with valid images' @('-GitImages',$images,'-OutDir',$outDir,'-ZipName','missing-report.zip') $false
    Rename-Item -LiteralPath (Join-Path $images 'khoa') -NewName 'other'
    Invoke-Package 'Missing khoa directory' @('-Report',$report,'-GitImages',$images,'-OutDir',$outDir,'-ZipName','missing-member.zip') $false
    Rename-Item -LiteralPath (Join-Path $images 'other') -NewName 'khoa'
    Rename-Item -LiteralPath (Join-Path $images 'khoa/nested/fixture.png') -NewName 'fixture.txt'
    Invoke-Package 'Member directory without image' @('-Report',$report,'-GitImages',$images,'-OutDir',$outDir,'-ZipName','empty-member.zip') $false
    Rename-Item -LiteralPath (Join-Path $images 'khoa/nested/fixture.txt') -NewName 'fixture.png'
    Invoke-Package 'No images default in real package' @('-Report',$report,'-OutDir',$outDir,'-ZipName','no-images.zip') $false
    Invoke-Package 'Invalid report extension' @('-Report',(Join-Path $images 'ignored.txt'),'-GitImages',$images,'-OutDir',$outDir,'-ZipName','invalid-report.zip') $false
    $reportFile = Join-Path $repoRoot 'docs/v1/report/BaoCao-V1-khung.md'
    $text = Get-Content $reportFile -Raw -Encoding UTF8
    if ([regex]::Matches($text, '(?m)^## [1-5]\. ').Count -ne 5) { throw 'Expected five sections' }
    $rows = @($text -split "`n" | Where-Object { $_ -match '^\| [ABC]\d{2} \|' })
    $expectedIDs = @(@(1..13 | ForEach-Object { 'A{0:00}' -f $_ }) + @(1..10 | ForEach-Object { 'B{0:00}' -f $_ }) + @(1..8 | ForEach-Object { 'C{0:00}' -f $_ }))
    $actualIDs = @($rows | ForEach-Object { $_.Split('|')[1].Trim() })
    if (@(Compare-Object $expectedIDs $actualIDs).Count -or $rows.Count -ne 31) { throw 'Screen IDs mismatch' }
    $links = [regex]::Matches($text, '\]\(([^)]+)\)')
    $localLinks = 0
    $imageLinks = 0
    foreach ($link in $links) {
        $target = $link.Groups[1].Value
        if ($target -match '^https://') { continue }
        if (-not (Test-Path -LiteralPath (Join-Path (Split-Path $reportFile -Parent) $target) -PathType Leaf)) { throw "Broken local link: $target" }
        $localLinks++
        if ($target -match '\.png$') { $imageLinks++ }
    }
    $sourceCount = 0
    foreach ($row in $rows) {
        if ($row.Split('|')[5].Trim()) { throw 'Description must remain blank' }
        foreach ($match in [regex]::Matches($row.Split('|')[3], '`([^`]+)`')) {
            if (-not (Test-Path -LiteralPath $match.Groups[1].Value -PathType Leaf)) { throw 'Source file missing' }
            $sourceCount++
        }
    }
    foreach ($row in @($text -split "`n" | Where-Object { $_ -match '^\| (Phạm Nhựt Anh|Bùi Nguyễn Đăng Khoa|Nguyễn Tiến Minh) \| 241\d+ \| \|' })) {
        if ($row.Split('|')[3].Trim()) { throw 'Contribution must be blank' }
    }
    $message = "Report assertions PASS: 5 sections; 31 screen IDs; $localLinks existing local links ($imageLinks image links); $sourceCount source references; screen descriptions blank."
    Write-Output $message
    Add-Content $log ("`n" + $message) -Encoding UTF8
} finally {
    $resolved = (Resolve-Path -LiteralPath $tempRoot).Path
    if ((Split-Path $resolved -Parent) -ne ([IO.Path]::GetTempPath().TrimEnd('\'))) { throw 'Unsafe fixture cleanup path' }
    Remove-Item -LiteralPath $resolved -Recurse -Force
    Write-Output "Removed temporary fixtures and ZIP: $resolved"
    Add-Content $log "`nRemoved temporary fixtures and ZIP: $resolved" -Encoding UTF8
}

```

## Review cuối
- `git diff --cached --check` lần đầu phát hiện một dòng trống cuối script mới (file chưa theo dõi không nằm trong diff trước khi stage); đã xóa dòng thừa, stage lại và chạy lại exit 0, không có output.
- Staged đúng 4 file được phép; không có T5-spec.md hoặc results/T5.md.
- Kế hoạch hoàn tất: đọc dữ kiện, triển khai, chạy kiểm tra thật, review diff; chỉ còn commit và báo điều phối.

## Commit và bàn giao
- Nhánh: `feature/v1-packaging`.
- Commit: `3d635b3 chore(release): add V1 ZIP packaging and report scaffold`.
- Commit chỉ có `.gitignore`, `scripts/package-v1.ps1`, `docs/v1/git-commits/README.md`, `docs/v1/report/BaoCao-V1-khung.md`.
- `git status --short` sau commit: `?? T5-spec.md`, `?? results/`; không có thay đổi tracked còn sót.
- Không push. `results/T5.md` và T5-spec.md không commit.
