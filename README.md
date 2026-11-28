# OtpView

[![Build](https://github.com/ManiRamesh18/OtpView/actions/workflows/build.yml/badge.svg)](https://github.com/ManiRamesh18/OtpView/actions/workflows/build.yml)
[![JitPack](https://jitpack.io/v/ManiRamesh18/OtpView.svg)](https://jitpack.io/#ManiRamesh18/OtpView)
![minSdk](https://img.shields.io/badge/minSdk-21-blue)

An OTP input for Android with both a Jetpack Compose and a classic View implementation.

- **Compose and XML**: `OtpField` for Compose, `OtpView` for layouts
- **Paste-aware**: pasting `"Your code is 482-913"` fills in `482913`
- **Auto-focus**: optional, opens the keyboard on its own
- **Custom cells**: style the built-in boxes, or draw your own
- **SMS autofill hint**, masking, error state, numeric or alphanumeric codes

## How it works

Most OTP widgets stack one `EditText` per digit and move focus between them. That breaks paste, autofill, accessibility and backspace in small ways that keep turning up as bugs.

Both implementations here use **a single text field** and only draw the cells. The keyboard, clipboard and IME all see one ordinary input. The input rules (filtering, paste extraction) sit in `otpview-core`, a plain Kotlin module that both UIs share and that is covered by unit tests.

```
otpview-core      plain Kotlin: input rules, paste parsing
├── otpview          View implementation (AppCompatEditText)
└── otpview-compose  Compose implementation (BasicTextField)
sample            demo app showing both
```

Depend only on the module you use. Compose apps don't pull in AppCompat, and View apps don't pull in Compose.

## Installation

Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Then add the module you need:

```kotlin
dependencies {
    implementation("com.github.ManiRamesh18.OtpView:otpview-compose:1.0.0") // Compose
    implementation("com.github.ManiRamesh18.OtpView:otpview:1.0.0")         // Views
}
```

## Compose

```kotlin
var code by rememberSaveable { mutableStateOf("") }

OtpField(
    value = code,
    onValueChange = { code = it },
    length = 6,
    autoFocus = true,
    isError = uiState.wrongCode,
    onComplete = { viewModel.verify(it) },
)
```

### Custom cells

`cell` is a slot that receives an `OtpCellState` (character, active, error, enabled). Use one of the defaults with your own colours:

```kotlin
OtpField(
    value = code,
    onValueChange = { code = it },
    cell = { state ->
        OtpFieldDefaults.Cell(
            state = state,
            shape = CircleShape,
            colors = OtpFieldDefaults.colors(activeBorder = Color(0xFF00897B)),
        )
    },
)
```

or draw something completely different:

```kotlin
cell = { state ->
    Box(
        Modifier
            .size(44.dp)
            .background(if (state.isFilled) Teal else Grey, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        state.char?.let { Text(it.toString(), color = Color.White) }
    }
}
```

## Views

```xml
<com.maniramesh.otpview.OtpView
    android:id="@+id/otp"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:textSize="22sp"
    app:otp_length="6"
    app:otp_autoFocus="true"
    app:otp_cellShape="box"
    app:otp_cellCornerRadius="12dp"
    app:otp_cellActiveStrokeColor="?attr/colorPrimary" />
```

```kotlin
binding.otp.setOnCompleteListener { code -> viewModel.verify(code) }

// later
binding.otp.isError = true   // cleared automatically on the next edit
binding.otp.clear()
binding.otp.setCodeFrom(smsBody) // e.g. from the SMS User Consent API
```

### Attributes

| Attribute | Default | |
|---|---|---|
| `otp_length` | `6` | Number of cells |
| `otp_inputType` | `numeric` | `numeric` or `alphanumeric` |
| `otp_autoFocus` | `false` | Focus and open the keyboard on attach |
| `otp_mask` | — | Character shown instead of the input, e.g. `•` |
| `otp_cellWidth` / `otp_cellHeight` | `48dp` / `56dp` | Cell size |
| `otp_cellSpacing` | `8dp` | Gap between cells |
| `otp_cellShape` | `box` | `box` or `underline` |
| `otp_cellCornerRadius` | `12dp` | Box corner radius |
| `otp_cellStrokeWidth` / `otp_cellActiveStrokeWidth` | `1dp` / `2dp` | Outline width |
| `otp_cellFillColor` | transparent | Box fill |
| `otp_cellStrokeColor` | `colorControlNormal` | Empty cell outline |
| `otp_cellActiveStrokeColor` | `colorPrimary` | Outline of the cell being typed into |
| `otp_cellFilledStrokeColor` | `colorControlNormal` | Filled cell outline |
| `otp_cellErrorColor` | red | Outline in the error state |
| `otp_cursorVisible` / `otp_cursorColor` / `otp_cursorWidth` | `true` / `colorPrimary` / `2dp` | Cursor |

Text size, colour and typeface come from the usual `android:textSize`, `android:textColor` and `android:fontFamily`.

### Custom cells

Implement `CellRenderer` to draw the cell background yourself. The view still draws the character and cursor on top:

```kotlin
otp.cellRenderer = CellRenderer { canvas, bounds, state ->
    paint.color = if (state.isActive) accent else surface
    canvas.drawCircle(bounds.centerX(), bounds.centerY(), bounds.width() / 2, paint)
}
```

## Building

```bash
./gradlew build          # compiles everything and runs the tests
./gradlew :sample:installDebug
```

## License

MIT, see [LICENSE](LICENSE).
