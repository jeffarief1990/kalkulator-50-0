# Changelog

## [5.0]
- New floating calculator (Float): a movable overlay window shown on top of other apps (for example the camera app). The home-screen widget is not changed or moved; the overlay is a separate window.
- New small "Float" button at the top right of the widget (can be hidden in Settings) and a "Turn on floating calculator" button in Settings. The first time, the app opens the "Display over other apps" permission screen.
- The overlay is only as big as the calculator, so touches outside it go to the app underneath. It reuses Editor, Calc, LineCache, SepStyle and Store, so the notes and all display settings (colors, sizes, thousands space, decimal comma) are shared with the widget and stay in sync.
- Initial size is copied from the widget size, then size and position are stored separately (`floatBaseW`, `floatBaseH`, `floatScale`, `floatX`, `floatY`). Drag the handle at the top edge to move; long-press the handle for adjust mode (thin frame, corner handle scales the whole calculator proportionally; tap the check mark or outside the frame to finish). The X button closes it, and so does the "Close" action in the notification.
- Runs as a foreground service (type specialUse on Android 14+) with a persistent low-priority notification. New permissions: SYSTEM_ALERT_WINDOW, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE, POST_NOTIFICATIONS.
- Calc.eval, note storage and the existing widget rendering are untouched. Version, app name, APK and artifact names updated to 5.0.

## [4.9]
- The thousands separator is now a non-breaking space (U+00A0) instead of an apostrophe (10 000), and the decimal dot is now shown as a comma (10 000,5), on typed numbers, results and Total. Display only: the stored note text (decimal stays `.`) and the calculation are unchanged (`Calc.normalize` already ignores U+00A0 and turns `,` into `.`). Still controlled by the existing "thousands separator" switch (default off).
- New slider for the width of the thousands space (`sepSpacing`, 25%-500%, default 100%), applied with `ScaleXSpan`, and new slider for the size of the decimal comma (`dotScale`, 100%-300%, default 100%), applied with `RelativeSizeSpan`. Both live in the collapsible separator section (closed by default) and apply only while the separator switch is on. The settings preview shows a sample number while the switch is on.
- The color of the decimal comma (`dotColor`) stays. The apostrophe color setting (`sepColor`) was removed because a space has no visible color.
- While the separator switch is on, the keypad decimal key is labeled `,` (it still inserts `.`).
- `SepStyle.colorize` now takes (text, dotColor, spacingPct, dotPct). Calc.eval, Editor and note storage are untouched. Version, app name, APK and artifact names updated to 4.9.

## [4.8]
- Thousands separator changed from a comma to an apostrophe (3'000). It now also shows on the numbers typed in the note (display only), not just on results and Total. It starts at 4 digits. The decimal stays a dot typed by hand; digits after the dot are never grouped. The stored note text and the calculation are unchanged. Still controlled by the existing "thousands separator" switch (default off).
- Added two color settings, one for the apostrophe (`sepColor`, default amber) and one for the decimal dot (`dotColor`, default light blue), in a collapsible section that is closed by default. They apply only while the separator switch is on, to typed numbers, results and Total.
- Calc.eval, the keypad, Editor and note storage are untouched. New: `Calc.groupLine` (display text plus a position map so the cursor and operator colors stay in the right place), `SepStyle.colorize` (colors results and Total).
- Settings label of the switch updated. Version, app name, APK and artifact names updated to 4.8.

## [4.7]
- A line that ends with an operator (e.g. "100+100+") now keeps showing the result of the part before the operator (200); the Total counts it too. Calc.eval itself is unchanged.
- Settings: the numpad color section (group picker, color wheel, brightness, HEX, slots) is now a collapsible dropdown, closed by default.
- Added transparency sliders (0-100%, 100 = fully transparent, default 0) for the number-key background, function-key background, number-key text and function-key text (`leftBgTransp`, `rightBgTransp`, `numKeyTransp`, `funcKeyTransp` in CalcPrefs).
- Enter (and other keys that move the cursor) now re-sends the scroll command shortly after (`SCROLL_RETRY_MS`, 200 ms) so the list scrolls to the new line at once. Tap-to-select behavior is unchanged.
- Added a "thousands separator" switch (`thousandSep`, default off): results and Total show a comma every three digits (10,000); decimal stays a dot; typed text and parsing are unchanged.
- Version, app name, APK and artifact names updated to 4.7.

## [4.6]
- Key colors are now per group instead of per key: one color for all number keys (`numKeyColor`) and one color for all function/operator keys (`funcKeyColor`). The color wheel, brightness, HEX input and the four color slots remain and apply to the selected group. Note text color and note operator color stay separate. Old per-key colors (`keyColor_*`) are no longer read but not deleted. On first read the two new colors copy the current note text / operator colors, so the look does not change after updating.
- The "0" key no longer differs from the other numbers.
- Enter key symbol changed to a bold check mark.
- Added a "Tampilkan Total" switch in Settings (default off). When off, the Total row is hidden and the note area is taller. Stored in CalcPrefs (`showTotal`).
- Replaced the "00" key with a "%" key (function color). The calculator engine already supported percent.
- Note list: all data used to draw rows is now swapped in one step, to avoid half-old/half-new data while tapping or scrolling. Tap behavior is unchanged (tapping a row still moves the cursor to the end of that row).
- Version, app name, APK and artifact names updated to 4.6; the workflow step name no longer contains a version number.

## [4.5]
- Removed the small control row (A-/A+/T-/T+/Tombol/Atur) from the top of the widget, so the note area is taller.
- Added to Settings: note font size slider (8-30sp), one free key-box height slider for all keys (16-120dp), and a show/hide keypad checkbox. Settings is opened by launching the app.
- Key height starts from the previous T level, so the look does not change after updating. Stored in CalcPrefs (`keyHeightDp`); notes and other settings untouched.

## [4.4]
- Keypad key box height is now fixed and controlled only by the T-/T+ buttons; the number and operator font-size sliders no longer enlarge the key boxes.
- Font size shown on the widget is limited so the symbol always fits inside the key box (raise T+ to allow larger symbols). Slider range and saved values are unchanged.
- Key boxes in the same row now share one height.
- Carried over the 4.3 fix: compile error in SettingsActivity (transparency SeekBar context).

## [4.3]
- Added independent keypad font-size sliders for numeric keys and operator/function keys (12sp–200sp).
- Added an HSV color wheel with a separate brightness control and HEX input validation (#RRGGBB / #AARRGGBB).
- Added per-key text colors for every keypad key, plus four reusable color slots (tap to apply, long-press to save).
- Moved display preferences to SharedPreferences `CalcPrefs`; existing display preferences are migrated from `catatan_prefs` on first launch. Note content remains in `catatan_prefs`.
- Preserved the existing calculator, note editor, widget layout, and prior display settings.
- Fixed compile error in SettingsActivity (transparency SeekBar used `this` of SeekBar instead of the Activity context).

## [4.2]
- Updated keypad layout grid to 5 columns x 4 rows matching visual specification:
  - Row 1: 7 | 8 | 9 | Backspace | Enter
  - Row 2: 4 | 5 | 6 | * | /
  - Row 3: 1 | 2 | 3 | + | -
  - Row 4: 0 | 00 | . | Left Arrow | Right Arrow
- Added dynamic background color settings in SettingsActivity:
  - Keypad Left Color (Numbers)
  - Keypad Right Color (Operators/Controls)
- Fully backward compatible with Calc engine, line cache, and GitHub Actions build workflow.
