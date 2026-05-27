# 📱 Mobile Controller — Phone as Xbox Controller for PC

> Turn your Android phone into a fully functional Xbox controller for PC racing games like Forza Horizon 5/6

![Platform](https://img.shields.io/badge/Platform-Android%2015+-green)
![Language](https://img.shields.io/badge/Language-Java%20%7C%20Python-blue)
![Status](https://img.shields.io/badge/Status-Active-brightgreen)
![Made by](https://img.shields.io/badge/Made%20by-Mahir%20Malhotra-orange)
![GitHub stars](https://img.shields.io/github/stars/MahirMalhotra297/MobileController?style=social)
![GitHub forks](https://img.shields.io/github/forks/MahirMalhotra297/MobileController?style=social)

---

## 📋 Table of Contents
- [Demo](#-demo)
- [Features](#-features)
- [Architecture](#️-architecture)
- [Screenshots](#-screenshots)
- [Tech Stack](#️-tech-stack)
- [Setup Guide](#️-setup-guide)
- [Performance](#-performance)
- [Configuration](#-configuration)
- [Tested Devices](#-tested-devices)
- [Troubleshooting](#-troubleshooting)
- [Contributing](#-contributing)
- [Author](#-author)

---

## 🎮 Demo

[![Demo Video](https://img.shields.io/badge/YouTube-Watch%20Demo-red?logo=youtube)](https://youtu.be/DzNmp2IZ6LY)

> Playing Forza Horizon 6 using Samsung Galaxy S24 FE as an Xbox controller

---

## ✨ Features

- **Dual Layout** — Switch between Xbox controller layout and Steering Wheel layout
- **Analog Triggers** — Pressure sensitive gas and brake (harder press = more throttle)
- **Tilt Steering** — Gyroscope based steering in wheel mode (tilt phone like a real wheel)
- **In-Game Haptic Feedback** — Phone vibrates with game rumble events (crashes, rumble strips)
- **Auto Calibration** — Set neutral steering position with one tap
- **USB + WiFi** — Connect via USB cable (lowest latency) or WiFi
- **Dead Zone** — Prevents joystick drift near center
- **Battery Monitor** — Shows phone battery level in app, warns at 20%
- **Splash Screen** — Animated startup screen
- **60Hz Input Rate** — 60 controller updates per second
- **Optimized** — Only sends data when state changes, saving CPU and battery

---

## 🏗️ Architecture

```text
┌──────────────────┐
│   Android App    │
│──────────────────│
│ • Touch Input    │
│ • Gyroscope      │
│ • Haptic Feedback│
└────────┬─────────┘
         │
         │ TCP (USB / WiFi)
         ▼
┌──────────────────┐
│   Python Server  │
│──────────────────│
│ • Parse JSON     │
│ • ViGEmBus       │
│ • Virtual Xbox   │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│      Game        │
│──────────────────│
│  Forza Horizon   │
│  Xbox Input API  │
└────────┬─────────┘
         │
         │ Rumble Events
         ▼
┌──────────────────┐
│   Android App    │
│──────────────────│
│ • Phone Vibration│
└──────────────────┘
```


```text
Android App
    → Sends controller input
Python Server
    → Converts to Xbox controller
Game
    → Sends rumble feedback
Android App
    → Vibrates phone
```

**Data flow:**
1. Android app captures touch, gyroscope and button input
2. Sends data as JSON over TCP socket at 60Hz
3. Python server on PC receives and parses the data
4. ViGEmBus driver injects it as a real Xbox 360 controller
5. Game sees a genuine Xbox controller — no configuration needed
6. Game rumble signals travel back to phone for haptic feedback

---

## 📱 Screenshots

| Xbox Layout | Wheel Layout |
|-------------|--------------|
| ![Xbox](screenshots/xbox_layout.jpg) | ![Wheel](screenshots/wheel_layout.jpg) |

---

## 🛠️ Tech Stack

| Component | Technology |
|-----------|------------|
| Android App | Java, Android SDK (API 35+) |
| PC Server | Python 3 |
| Virtual Controller | ViGEmBus + vgamepad |
| Connection | TCP Socket over ADB reverse / WiFi |
| Sensors | Android SensorManager (Game Rotation Vector) |
| Haptics | Android VibrationEffect API |
| Process Priority | psutil (HIGH_PRIORITY_CLASS) |

---

## ⚙️ Setup Guide

### PC Setup

**1. Install ViGEmBus driver**
- Download from: `github.com/nefarius/ViGEmBus/releases`
- Run installer as Administrator
- Restart PC after installation
- Verify in Device Manager → System Devices → "Nefarius Virtual Gamepad Emulation Bus"

**2. Install Python dependencies**
```bash
pip install vgamepad psutil
```

**3. Install ADB**
- Download Platform Tools: `developer.android.com/tools/releases/platform-tools`
- Extract and add to system PATH
- Verify: `adb version`

### Phone Setup

**1. Enable Developer Options**
	(Settings → About Phone → Software Information → tap Build Number 7 times)
**2. Enable USB Debugging**
	(Settings → Developer Options → USB Debugging → ON)
**3. Install the app**
- Open project in Android Studio
- Connect phone via USB
- Click Run ▶
- Accept USB debugging prompt on phone

### Running — USB Mode (Recommended)

**1. Start Python server**
```bash
cd path/to/mobile_controller
python server.py
```

**2. Set up USB tunnel**
```bash
adb reverse tcp:5005 tcp:5005
```

**3. Open MobileController app on phone**

App shows ● CONNECTED when ready — you're good to go!

### Running — WiFi Mode

**1. Find your PC's IP**
```bash
ipconfig
# Look for IPv4 Address under Wireless LAN adapter Wi-Fi
# Example: xxx.xxx.x.x
```

**2. Update WiFi IP in app**

In `MainActivity.java`:
```java
private static final String WIFI_IP = "xxx.xxx.x.x"; // your PC's IP
```

Rebuild and reinstall the app.

**3. Allow through Windows Firewall (run Terminal as Administrator)**
```bash
netsh advfirewall firewall add rule name="MobileController" dir=in action=allow protocol=TCP localport=5005
netsh advfirewall firewall add rule name="MobileController" dir=out action=allow protocol=TCP localport=5005
```

**4. Tap USB button in app to switch to WiFi mode**

---

## ⚡ Performance

| Connection | Latency | Recommended |
|------------|---------|-------------|
| USB (ADB reverse) | ~20-30ms | ✅ Best |
| WiFi (same network) | ~30-60ms | ✅ Good |
| Bluetooth | ~60-100ms | ❌ Not supported |

> Real Xbox controller latency is ~8-16ms for reference.
> USB mode at ~20-30ms is imperceptible during gameplay.

---

## 🎮 Tested Games

- ✅ Forza Horizon 5
- ✅ Forza Horizon 6
- ✅ Any game supporting Xbox controller input (XInput)

---

## 📁 Project Structure

| Path | Description |
|------|-------------|
| `server.py` | Python PC server |
| `README.md` | Documentation |
| `screenshots/xbox_layout.jpg` | Xbox layout screenshot |
| `screenshots/wheel_layout.jpg` | Wheel layout screenshot |
| `app/src/main/java/.../MainActivity.java` | Main controller logic |
| `app/src/main/java/.../JoystickView.java` | Custom joystick widget |
| `app/src/main/java/.../SplashActivity.java` | Startup animation |
| `app/src/main/res/layout/activity_main.xml` | Controller UI layout |
| `app/src/main/res/layout/splash_activity.xml` | Splash screen layout |
| `app/src/main/res/values/themes.xml` | App theme and colors |
| `app/src/main/AndroidManifest.xml` | App permissions and config |

---

## 🔧 Configuration

**WiFi IP** — In `MainActivity.java`:
```java
private static final String WIFI_IP = "xxx.xxx.x.x"; // your PC's WiFi IP
```

**Steering sensitivity** — In `MainActivity.java`:
```java
float steering = (tiltAngle - tiltOffset) / 0.3f;
// Lower value = more sensitive | Higher value = less sensitive
```

**Dead zone** — In `MainActivity.java`:
```java
private static final float DEAD_ZONE = 0.08f;
// Range: 0.0 (no dead zone) to 1.0 (full dead zone)
// Increase if joystick drifts, decrease for more precision
```

**Input rate** — In `MainActivity.java`:
```java
Thread.sleep(16); // 16ms = 60Hz — do not increase
```

---

## 📱 Tested Devices

| Device | Android | Status |
|--------|---------|--------|
| Samsung Galaxy S24 FE | Android 16 | ✅ Fully working |
| Lenovo Legion 5i (2025) | Windows 11 | ✅ Fully working |

---

## ❓ Troubleshooting

**App shows DISCONNECTED**
- Make sure `python server.py` is running on PC
- Run `adb reverse tcp:5005 tcp:5005` in Terminal
- Unplug and replug USB cable
- Check phone screen for USB debugging authorization popup

**No dots appearing in server Terminal**
- Rebuild and reinstall app via Android Studio
- Make sure adb reverse is active: `adb reverse --list`

**Joystick drifting**
- Increase `DEAD_ZONE` value (try 0.12)

**Steering too sensitive / not sensitive enough**
- Adjust the divisor (try 0.5 for less sensitive, 0.2 for more)
- Tap CALIBRATE button when switching to wheel mode

**WiFi not connecting**
- Verify both devices on same WiFi network
- Check firewall rules are added correctly
- Make sure `HOST = '0.0.0.0'` in server.py
- Try disabling Windows Defender temporarily to test

**FPS drop in game**
- Make sure psutil is installed: `pip install psutil`
- Close unnecessary background apps on PC
- Use USB mode instead of WiFi

**No haptic feedback**
- Go to phone Settings → Apps → MobileController → Battery → Set to Unrestricted
- Make sure VIBRATE permission is granted

---

## 🤝 Contributing

Contributions are welcome! Feel free to:
- Report bugs by opening an issue
- Suggest new features via issues
- Submit pull requests

**Planned features:**
- [ ] Custom button mapping
- [ ] Sensitivity sliders in UI
- [ ] Multiple phone support
- [ ] Auto-detect PC IP on WiFi

---

## ⭐ Support

If you found this project useful, please consider giving it a ⭐ star on GitHub!
It helps others discover the project and motivates me to keep improving it.

---

## 👨‍💻 Author

**Mahir Malhotra**
First Year IT Student — NIT Kurukshetra
GitHub: [github.com/MahirMalhotra297](https://github.com/MahirMalhotra297)

*MIT License — free to use, modify, and distribute.*

---

## 📄 License

MIT License — free to use, modify, and distribute.