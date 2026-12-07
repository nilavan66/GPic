<div align="center">

# 📸 GPic

**A clean, lightweight Android camera app that saves the GPS location with every photo and keeps them in a date-grouped gallery.**

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![CameraX](https://img.shields.io/badge/CameraX-1.5.3-4285F4)
![Room](https://img.shields.io/badge/Room-2.7.2-4285F4)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-orange)

</div>

---

## 🔗 Links

| Resource | Link |
|---|---|
| 🎨 **UI/UX design (Figma)** | [figma.com/community/file/1711701447029803939/gpic](https://www.figma.com/community/file/1711701447029803939/gpic) |
| 📱 **Download the app (APK)** | [github.com/nilavan66/GPic/releases/tag/app](https://github.com/nilavan66/GPic/releases/tag/app) |

---

## 📖 Overview

GPic is a native Android app written in Kotlin. It has a full-screen camera built on **CameraX**. While the camera is open, a bound location service follows the device's GPS position, and the coordinates are saved with each photo you take. Photos are saved to the shared `Pictures/Gpic` folder. Their details (path, time, location, size) go into a local **Room** database, which feeds a date-grouped gallery and a swipeable photo viewer that can open each photo's location in Google Maps.

---

## ✨ Task completed

- Implemented a custom camera functionality to capture photos (using CameraX).
- Saved the photo path, GPS coordinates, and capture date/time. Used background service to fetch the current location and communicate it to the Activity.
- Displaying all captured photos in a second Activity using RecyclerView, including capture date/time and latitude/longitude.
- Handled camera and location permissions appropriately.
- Displaying captured photo's location on Google Maps.

---

## 👤 Author

**Nilavan**
- GitHub: [@nilavan66](https://github.com/nilavan66)

---

<div align="center">

**[📱 Download APK](https://github.com/nilavan66/GPic/releases/tag/app)** · **[🎨 View Design](https://www.figma.com/community/file/1711701447029803939/gpic)**

</div>
