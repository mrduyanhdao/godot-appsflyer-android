# Godot AppsFlyer Plugin

A Godot 4 v2 Android plugin for [AppsFlyer](https://www.appsflyer.com/) mobile attribution, event tracking, and ad revenue measurement.

Built on the [AppsFlyer Android SDK](https://dev.appsflyer.com/hc/docs/android-sdk-reference-app) v6.17.6.

---

## Features

- **Attribution tracking** — conversion data delivered via signal
- **Custom events** — log any event with JSON parameters
- **Ad revenue** — `log_ad_revenue()` for impression-level monetization tracking
- **Customer user ID** — cross-platform user attribution
- **SDK control** — stop/resume, debug mode, currency code
- **Lightweight** — single Kotlin class, single AAR

---

## Quick Start

### 1. Build the AAR

```bash
cd godot-appsflyer-android
./gradlew :plugin:assembleRelease
```

Output: `plugin/build/outputs/aar/plugin-release.aar`

### 2. Install in your Godot project

```
your_project/
  android/
    plugins/
      AppsFlyer.aar              ← renamed from plugin-release.aar
      AppsFlyer.gdap
```

**AppsFlyer.gdap**:
```ini
[config]
name="AppsFlyerAndroid"
binary_type="local"
binary="AppsFlyer.aar"

[dependencies]
local=[]
remote=[
  "com.appsflyer:af-android-sdk:6.17.6",
  "com.android.installreferrer:installreferrer:2.2",
  "com.google.android.gms:play-services-appset:16.1.0"
]
```

### 3. Enable in Godot Editor

**Project → Export → Android → Plugins tab → check ☑ AppsFlyerAndroid**

### 4. Use from GDScript

```gdscript
# Get the engine singleton
var af = Engine.get_singleton("AppsFlyerAndroid")

# Initialize with your dev key
af.initialize("YOUR_APPSFLYER_DEV_KEY", OS.is_debug_build())

# Connect conversion data signal
af.connect("conversion_data_received", _on_conversion_data)
af.connect("init_complete", _on_init_complete)

# Log events
af.log_event("af_level_achieved", JSON.stringify({"af_level": 5}))

# Set user ID for cross-platform attribution
af.set_customer_user_id("player_123")

# Log ad revenue (from AdMob on_paid_event, etc.)
af.log_ad_revenue(
    "google_admob",      # monetization network
    "google_admob",      # mediation network
    "USD",               # currency
    0.0034,              # revenue
    JSON.stringify({"ad_type": "rewarded"})
)
```

---

## Kotlin API Reference

| Method | Parameters | Description |
|--------|-----------|-------------|
| `initialize` | `(devKey: String, isDebug: Boolean)` | Initialize the AppsFlyer SDK |
| `log_event` | `(eventName: String, jsonParams: String)` | Log a custom event |
| `set_customer_user_id` | `(userId: String)` | Set customer user ID |
| `set_additional_data` | `(jsonParams: String)` | Set additional custom data |
| `get_apps_flyer_id` | `() → String` | Get the AppsFlyer unique device ID |
| `log_ad_revenue` | `(monetizationNetwork, mediationNetwork, currencyCode, revenue, jsonAdditionalParams)` | Log ad revenue |
| `set_sdk_stopped` | `(stopped: Boolean)` | Stop or resume SDK |
| `set_currency_code` | `(code: String)` | Set currency for purchase events |

---

## Signals

| Signal | Parameters | Description |
|--------|-----------|-------------|
| `init_complete` | `(success: bool)` | SDK initialization completed |
| `conversion_data_received` | `(json: String)` | Attribution conversion data |
| `deep_link_received` | `(json: String)` | Deep link data |

---

## Ad Revenue Integration

Connect the AppsFlyer `log_ad_revenue()` call to your AdMob `on_paid_event` signal:

```gdscript
# In admob_manager.gd
func _on_paid_event(ad_type: String, _uid: int, value_micros: int, currency_code: String, precision: int):
    var revenue = value_micros / 1000000.0
    if Engine.has_singleton("AppsFlyerAndroid"):
        var af = Engine.get_singleton("AppsFlyerAndroid")
        af.log_ad_revenue("google_admob", "google_admob", currency_code, revenue,
            JSON.stringify({"ad_type": ad_type}))
```

---

## Project Structure

```
godot-appsflyer-android/
  plugin/
    src/main/
      AndroidManifest.xml
      java/com/point1studio/appsflyer/
        AppsFlyerPlugin.kt
    build.gradle.kts
    libs/
      godot-lib.aar
  build.gradle.kts
  settings.gradle.kts
```

---

## Building from Source

```bash
./gradlew :plugin:assembleRelease
```

---

## License

MIT
