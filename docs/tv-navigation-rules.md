# TV Navigation Rules

Android TV'de fare/dokunmatik yok. Her şey D-pad ile çalışmalı.

---

## D-pad Keys
- `DPAD_UP` / `DPAD_DOWN` / `DPAD_LEFT` / `DPAD_RIGHT` — navigation
- `DPAD_CENTER` / `ENTER` — select/confirm
- `BACK` — back/cancel
- `MENU` — context menu (optional)

---

## Focus Rules (Compose for TV)

### Always set explicit focus order
```kotlin
// Bad — Compose might guess wrong order
Button(onClick = {}) { Text("A") }
Button(onClick = {}) { Text("B") }

// Good — explicit order
val (aFocus, bFocus) = remember { FocusRequester.createRefs() }

Button(
    modifier = Modifier
        .focusRequester(aFocus)
        .focusProperties { next = bFocus }
) { Text("A") }

Button(
    modifier = Modifier
        .focusRequester(bFocus)
        .focusProperties { previous = aFocus }
) { Text("B") }
```

### Grid focus (3×2 layout)
```
[BTN1] → [BTN2] → [BTN3]
  ↕                  ↕
[BTN4] → [BTN5] → [BTN6]
```
- Row wrap: BTN3 RIGHT → goes to BTN4 (next row start) OR stays at BTN3 (your choice, be consistent)
- Column wrap: BTN1 UP → goes to BTN4 (bottom) — TV convention is NO wrap, just stop at edge
- Recommended: **no wrap** at edges (less confusing on TV)

### Initial focus
```kotlin
// Set focus to first button on screen show
LaunchedEffect(Unit) {
    firstButtonFocusRequester.requestFocus()
}
```

---

## Dialog Navigation Rules

1. Dialog opens → focus automatically goes to **safe action** (Cancel/Close for destructive, Confirm for informational)
2. BACK key = cancel dialog (always)
3. Tab order inside dialog: left to right, top to bottom
4. No focus escape outside dialog while dialog is open (modal behavior)

```kotlin
// Trap focus in dialog
Dialog(onDismissRequest = { dismiss() }) {
    Surface {
        // focus requester on first element
        LaunchedEffect(Unit) { cancelButton.requestFocus() }
        
        Row {
            Button(modifier = Modifier.focusRequester(cancelButton)
                .focusProperties { right = confirmButton }
            ) { Text("İptal") }
            
            Button(modifier = Modifier.focusRequester(confirmButton)
                .focusProperties { left = cancelButton }
            ) { Text("Onayla") }
        }
    }
}
```

---

## Key Event Handling

### Back key (Main screen)
```kotlin
BackHandler {
    // First press: show "Çıkmak istiyor musunuz?" toast
    // Second press within 2 seconds: exit
    if (backPressedOnce) {
        finish()
    } else {
        backPressedOnce = true
        showToast("Çıkmak için tekrar basın")
        Handler(Looper.getMainLooper()).postDelayed({ backPressedOnce = false }, 2000)
    }
}
```

### Long press (optional context actions)
```kotlin
Modifier.combinedClickable(
    onClick = { normalAction() },
    onLongClick = { showContextMenu() }
)
```

---

## Scrollable Lists

Always use `TvLazyColumn` or `TvLazyRow` from `androidx.tv.foundation`:
```kotlin
TvLazyColumn(
    pivotOffsets = PivotOffsets(parentFraction = 0.5f) // keep focused item centered
) {
    items(appList) { app ->
        AppListItem(app = app, modifier = Modifier.focusable())
    }
}
```

---

## Keyboard Input (Dev Panel Terminal)

Android TV remote doesn't have a full keyboard.  
For text input fields:
1. Show `EditText` or Compose `BasicTextField`
2. Clicking it opens system keyboard overlay
3. User types, confirm with Enter
4. Return focus to next element

```kotlin
BasicTextField(
    value = commandText,
    onValueChange = { commandText = it },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    keyboardActions = KeyboardActions(onDone = { executeCommand() })
)
```

---

## Screen Transitions

Use `Crossfade` or `AnimatedContent` between screens:
```kotlin
AnimatedContent(
    targetState = currentScreen,
    transitionSpec = {
        fadeIn(tween(200)) + slideInHorizontally(tween(250)) togetherWith
        fadeOut(tween(150)) + slideOutHorizontally(tween(200))
    }
) { screen ->
    when (screen) {
        Screen.MAIN -> MainScreen()
        Screen.APP_MANAGER -> AppManagerScreen()
        Screen.SETTINGS -> SettingsScreen()
        Screen.DEV_PANEL -> DevPanelScreen()
    }
}
```

---

## TV-Specific Anti-Patterns (NEVER DO)

- ❌ `clickable { }` without `focusable { }` — not D-pad reachable
- ❌ Very small click targets (<48dp) — TV is 10-foot experience
- ❌ Hover states instead of focus states — no hover on TV
- ❌ Snackbar at top of screen — put at bottom, it's further from buttons
- ❌ Floating action button (FAB) — doesn't make sense on TV
- ❌ Swipe gestures — no touchscreen
- ❌ onTouch listeners — useless on TV
- ❌ Map/scroll views without explicit D-pad control — user gets stuck
- ❌ Tab bar at top — use side drawer or bottom nav adapted for TV
