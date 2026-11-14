# PR #63 native-input check — 84192e2

Build: `javac --release 21` with JavaFX 21 module path succeeded; resources copied. JDK 25.0.4.1. Input used the supplied foreground guard; for the separate JavaFX dialog, a copy of the helper targeted its window handle with the same guard and captured that window with PrintWindow. No guard failure occurred.

| Case | Result | Observation | Screenshots |
|---|---|---|---|
| 1 Shift+Tab | PASS | `Chào` remained unchanged, suggestion disappeared and focus moved backward to the composer plus button. | `case1-before.png`, `case1-after.png` |
| 2 Tab | PASS | Suggestion became actual text `Chào sẽ gửi thông tin cho bạn sớm nhé.`; caret remained at end in composer. Cleared with Ctrl+A/Delete. | `case2-before.png`, `case2-after.png` |
| 3 Click and arrows | PASS | First member ticked; Down selected second row and Up selected first again, while group name remained unchanged and unfocused. | `case3-before.png`, `case3-click.png`, `case3-down.png`, `case3-up.png` |
| 4 Multiple clicks | PASS | Clicking second ticked both; clicking first again unticked first and retained second. | `case4-before.png`, `case4-both.png`, `case4-after.png` |
| 5 Right-click | PASS | Right-clicking first row left first unchecked and second checked. | `case5-before.png`, `case5-after.png` |
| 6 Cancel | PASS | Hủy closed the dialog and returned to the main window; application then closed. | `case5-after.png`, `case6-after.png` |

The name field showed `Tét group` from keyboard layout; an arbitrary nonempty name was sufficient for these cases. No group was created or message sent. No backend behavior was tested.
