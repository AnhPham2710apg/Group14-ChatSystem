# Task: native-input check of PR #63 fix (commit 84192e2)

Always apply the `caveman` (terse output) and `ponytail` (minimal, no extra code) rules.

## Target
- Worktree `C:\Users\Minh\Desktop\chatServer-t4`, branch `fix/chat-composer-polish`, HEAD `84192e2`. JavaFX 21 desktop app (not a web page; Playwright cannot drive it).
- **Read-only:** do NOT edit, commit, push or switch branches in any repo. Write all output only under `C:\Users\Minh\AppData\Local\Temp\t63check\` (create it).

## Build (JDK 25 only on this machine; compile with --release 21)
Module path (one line, `;`-separated, Windows paths): contents of
`C:\Users\Minh\AppData\Local\Temp\claude\b76a7acaaca76696\f9044fc2-3e26-4902-a66c-5ab298474faa\scratchpad\mp.txt`.
```
javac --release 21 -encoding UTF-8 --module-path <MP> --add-modules javafx.controls,javafx.fxml,javafx.swing -d <OUT>\classes <all src\main\java\**\*.java>
copy src\main\resources\* into <OUT>\classes
java --module-path <MP> --add-modules javafx.controls,javafx.fxml,javafx.swing -cp <OUT>\classes com.group14.user.UserApp
```
First stop any already running `java` process whose window title is `Chat Application - Nhóm 14 (User Client)`, then launch your own. GUI needs to run outside any sandbox.

## How to drive it
Use real OS input: helper script
`C:\Users\Minh\AppData\Local\Temp\claude\b76a7acaaca76696\f9044fc2-3e26-4902-a66c-5ab298474faa\scratchpad\ui.ps1`
(copy it into your output dir; usage: `-Action click -X <px> -Y <px> [-Arg right]`, `-Action keys -Arg "<SendKeys>"`, `-Action none`, each with optional `-Out <png>`; coordinates are physical pixels relative to the app window top-left, window ~1400x875 at 125% DPI; composer input is near (700,818)).
**Safety (mandatory):** the user has a personal browser open. Never send keys or clicks unless the script's foreground guard passes (it throws `app not in foreground; no input sent`). If it throws, retry at most 3 times, then stop and report; never remove the guard. Capture only the app window (the script uses PrintWindow).

## Cases (screenshot before/after each; look at the images to judge)
1. Click composer, type `Chào` (inline grey suggestion appears), press Shift+Tab (`+{TAB}`). PASS: text stays exactly `Chào`, focus leaves composer (backwards).
2. Click composer end, press Tab (`{TAB}`). PASS: suggestion appended into composer, focus stays in composer. Then clear the composer (`^a{DEL}`).
3. Open "Tạo nhóm" (the `+` button top of conversation list, ~ (390,85)), type a group name, left-click a member row. Then press `{DOWN}`/`{UP}`. PASS: clicked row ticked; arrow keys move the list focus/selection, not the name caret.
4. Left-click a second member: both ticked. Left-click the first again: it unticks.
5. Right-click a member row: PASS when ticks do not change.
6. Close the dialog with Hủy/Esc. Close the app at the end.

## Deliverable
`C:\Users\Minh\AppData\Local\Temp\t63check\report.md`: per case PASS/FAIL, what you saw, screenshot file names. A FAIL is a valid result to report, not a task failure. Task fails only if you could not run the cases (say why). Then report with worker_done including the PASS/FAIL table.
