# DreamMusic

[English](README.md) | 繁體中文

一款參考 Apple TV 設計語言、專為 **Android TV / Google TV** 打造的 **Apple Music** 非官方第三方用戶端，結合 Jetpack Compose 原生電視介面與背景 MusicKit WebView 播放引擎。

> **免責聲明**：DreamMusic 為個人學習與自用導向的非官方開源專案，與 Apple Inc. 無任何關聯、合作或授權關係。本專案透過官方 Widevine DRM 播放串流，使用者仍須具備正版 Apple Music 訂閱資格。

## 實機畫面截圖

### 正在播放與無框動態同步歌詞（摺疊導覽列）
![DreamMusic 動態同步歌詞](screenshots/05_lyrics.png)

| 首頁與同步播放清單 | 全螢幕正在播放 |
| :---: | :---: |
| ![首頁](screenshots/01_home.png) | ![正在播放](screenshots/04_now_playing.png) |

| 專輯／歌單曲目頁 | 藝人專屬頁面 |
| :---: | :---: |
| ![專輯詳情](screenshots/02_collection.png) | ![藝人頁面](screenshots/03_artist.png) |

## 核心功能

- **Apple TV 風格原生介面（Jetpack Compose）**
  - 無漸層、無白框的純淨毛玻璃左側導覽列（支援平滑摺疊成 `78dp` 純圖示條），頂部顯示即時時鐘。
  - 極簡無底框圓角封面卡片搭配平滑聚焦浮起動畫，全站按鈕單擊即觸發。
  - 內嵌 **源泉圓體台灣版（GenSenRounded2TW）**，繁體中文、日文與英文在客廳遠距離閱讀皆清晰溫潤。
- **完整個人資料庫與雲端歌單同步**
  - 透過 Apple Music REST API 直接同步個人播放清單、最近播放、已加入的藝人／專輯／歌曲與全站搜尋。
  - 支援 **藝人專屬頁面**（該藝人所有專輯與熱門歌曲）、資料庫專輯一鍵展開 **顯示完整專輯**，以及 **完整專輯清單** 多欄網格瀏覽。
  - **一鍵「喜好項目」與「加入播放清單」**：支援全站批次同步喜好星號狀態（含正在播放與所有歌曲列），點擊即可即時加入／取消喜好項目，或透過毛玻璃歌單選擇視窗將歌曲一鍵加入自建播放清單。
- **設定、關於頁面與自訂毛玻璃語言切換**
  - 獨立 **設定** 分頁整合重新同步（附旋轉動畫與最後同步時間）、Apple TV 風格自訂毛玻璃語言視窗（`跟隨系統語言` / `繁體中文` / `English`）、切換網頁版、登出、退出與 **關於 DreamMusic** 頁面，左側導覽列更精簡俐落。
- **2GB 電視盒記憶體瘦身優化**
  - 原生介面下自動停載背景 WebView 網頁圖片、Coil 啟用 `RGB_565` 與 `10%` 記憶體快取上限，搭配 `720×720` 清晰虛化背景，在 2GB RAM 小米盒子上更穩定流暢。
- **TTML 動態時間軸同步歌詞**
  - 無底框動態歌詞直接浮於加深虛化的專輯背景上，提前 `0.85 秒` 高亮預讀、自動平滑滾動置中，點擊任意歌詞可直接跳轉該時間點。
  - 底部毛玻璃播放列提供一鍵直達歌詞按鈕；在歌詞畫面按遙控器 **返回鍵** 即可快速收起。
- **穩定背景播放與效能優化**
  - 透過 `mediaPlayback` 前景服務（`PlaybackService`）、`PARTIAL_WAKE_LOCK` 與 `MediaSessionCompat`，按 Home 鍵退回桌面或切換其他 App 時音樂不中斷；佇列播畢自動清空正在播放狀態。
  - 拆離播放秒數狀態流（`playbackTimeSec`）避免全畫面每秒重繪，並以 `240×240` 輕量圖源進行背景模糊。
  - 四層播放備援鏈（集合佇列 → 批次曲目 → 資料庫 ID → Catalog ID），搭配點播即時 Loading 動畫與異常提示。
- **免開發者帳號登入與完整登出**
  - 點選「前往網頁版登入」時顯示防誤按 Loading 遮罩，自動以 Android 原生觸控事件（`MotionEvent`）點擊 `Sign In` 彈出 Apple ID 視窗，並啟用原生游標模式支援跨網域 2FA 驗證；登入完成後自動同步帳號地區並跳回原生介面。
  - 支援 1 分鐘連線逾時提示、一鍵切換網頁版，以及 **完整登出**（清除所有 Cookie、`WebStorage`、快取與記憶體狀態）。
- **多國語言介面與即時切換（英文／繁體中文）**
  - 預設自動跟隨電視系統語言（其他語系自動顯示英文），並於側邊欄與遙控器選單內建 **語言設定**（`跟隨系統語言` / `繁體中文` / `English`），即時切換且不中斷背景音樂播放。

## 技術棧

- **語言與建置**：Kotlin 2.2.10、Android Gradle Plugin 9.0.0、Gradle 9.1.0（`minSdk 26`、`targetSdk 35`、`compileSdk 36`）
- **介面與圖片**：Jetpack Compose（BOM `2025.05.00`）、Material 3、Coil Compose `2.7.0`
- **網路與非同步**：OkHttp `4.12.0`、Kotlin Coroutines `1.9.0`
- **媒體與 DRM**：AndroidX Media `1.7.0`、Chromium WebView Widevine EME + MusicKit JS（最高音質 AAC 256kbps）

## 實測設備與效能觀測

於真實電視盒進行 90 秒連續操作（瀏覽首頁、歌單、藝人、播歌與開啟動態歌詞），每 5 秒透過 `adb dumpsys meminfo` 與 `dumpsys cpuinfo` 採樣：

- **測試設備**：Xiaomi TV Box（`MiTV-AFMU0`）
- **系統版本**：Google TV / Android 14（API 34）
- **記憶體**：2 GB（可用 `1917 MB`）
- **輸出解析度**：1920 × 1080（`xhdpi`）

| 監測項目 | 最小值 | 平均值 | 最大值 | 說明 |
| :--- | :---: | :---: | :---: | :--- |
| **Total PSS（總記憶體）** | `347.3 MB` | `~404 MB` | `429.6 MB` | 全程平穩波動，無記憶體洩漏 |
| **Java Heap** | `9.3 MB` | `~12.8 MB` | `15.2 MB` | Kotlin / Jetpack Compose UI 記憶體 |
| **Native Heap** | `17.0 MB` | `~20.2 MB` | `23.2 MB` | 原生層佔用穩定 |
| **Graphics（GPU）** | `148.4 MB` | `~197 MB` | `211.4 MB` | 背景 WebView 圖層 + Compose 背景模糊 |
| **CPU 使用率** | — | `~18.5%` | — | 四核處理器操作與播放期間約佔單核 74% |

## 編譯與安裝

```bash
# 編譯 Debug APK
./gradlew assembleDebug

# 透過 ADB 安裝至 Android TV / Google TV
adb connect <電視IP>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 遙控器操作說明

| 按鍵 | 功能 |
| :--- | :--- |
| 方向鍵 / 確定鍵 | 瀏覽與選取項目 |
| 返回鍵（Back） | 關閉歌詞／返回上一層；於首頁先跳回左側導覽列，再按一次退至背景繼續播放 |
| Menu 鍵 / 長按返回鍵 | 開啟選單（切換原生／網頁模式、虛擬游標、停止並退出） |
| 媒體鍵 | 播放／暫停／上一首／下一首 |

## 致謝與授權

- 由 **teddream.tw** 發想，搭配 **Antigravity** 開發。
- 專案原始碼採用 [MIT License](LICENSE) 授權。
- 內嵌字體：**源泉圓體（GenSenRounded2TW）**，來源 [ButTaiwan/gensen-font](https://github.com/ButTaiwan/gensen-font)，採 **SIL Open Font License 1.1** 授權。
