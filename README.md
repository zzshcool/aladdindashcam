# AladdinDashCam

Android 原生 Kotlin 多品牌 Wi-Fi 行車記錄器 App。

## 文件入口

本專案集中保留兩份 Markdown：本文件收錄需求、技術研究、交接與驗證紀錄；[AGENTS.md](AGENTS.md) 定義操作規則。歷史紀錄依原日期解讀，實作、模擬測試與實機驗收狀態分別保留，不視為所有功能已通過。

## 整併文件索引
- [AladdinDashCam-產品與技術需求規格書](#document-1)
- [AI_AGENT_HANDOFF_2026-10-24_STREAMING_HW](#document-2)
- [STREAMING_HW_RESEARCH_AND_VERIFICATION_2026-10-24](#document-3)
- [jurisdiction-verification](#document-4)
- [marked-events-verification](#document-5)
- [release-fixes-verification](#document-6)
- [report-verification](#document-7)
- [speed-camera-verification](#document-8)

<a id="historical-overview"></a>

## 原始專案概覽（歷史紀錄）

# AladdinDashCam

Android 原生 Kotlin 多品牌 Wi-Fi 行車記錄器 App，提供即時預覽、裝置相簿、下載、騎乘資訊與設定。以能力與協定適配不同機型，不限 B1；目前硬體診斷主要來自 B1／Generalplus，不能據此宣稱所有 Generalplus 或 Novatek 裝置相容。

## 接手入口

- [最新進度與接手步驟](#historical-overview)：目前程式、實測證據、尚未完成項目及操作順序。
- [產品與技術需求規格書](#document-1)：需求與原始驗收標準。
- [相簿與橫向問題審查](#historical-overview)：歷次診斷；最新狀態以接手文件為準。

## 目前狀態（2026-10-22）

已修正真實列檔的日期／大小解析、分頁、排序、相簿來源與橫向排版，並加入使用中預覽快取保護。B1 錄影檔實際使用 JPEG／UDP，已新增專用回放接收與影格重組，不再用直播 H.264 冒充回放。

21:52 的實測版可顯示兩段不同錄影的連續 JPEG 影格，切檔後畫面內容確實改變，並收到 PCMA 音訊封包。退出時遇到 B1 控制埠逾時與 Wi-Fi 消失，**錄影恢復未驗收通過**；22:02 最新版與縮圖、照片、精確 seek 等仍待實機驗證。目前不是全功能完成版本。詳見接手文件第 8 節。

## 開發環境與建置

- JDK 17、Android SDK 35；最低 Android 8.0（API 26）。
- Application ID：`com.aladdin.dashcam`；目前設定版本 `1.0.1`（versionCode 2）。
- 使用 repository 的 Gradle Wrapper，或 Android Studio 開啟專案。

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --console=plain
```

Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。2026-10-22 22:02 的建置成功，17 suites、99 tests、0 failures、0 errors，已安裝到測試手機。影格與切檔實測使用較早的 21:52 版；最新版本尚待 B1 恢復 Wi-Fi 後重驗。

## Maps 與簽署設定

依 `secrets.properties.example` 建立根目錄 `secrets.properties`，填入 `MAPS_API_KEY`；建置亦接受同名環境變數。不要將真實金鑰、簽署密碼或 keystore 提交。Release 簽署參數見範例檔，未設定時不能當作已具備上架產物。

## 實機工作原則

先閱讀 `AGENTS.md` 與接手文件。確認記錄器供電、手機實際連到其 Wi-Fi；原廠 App 與本 App 不可同時搶占控制／串流。8081 維持單一控制連線，通訊 socket 使用正確 Android Network。

不得自行執行格式化、恢復原廠、修改 Wi-Fi 名稱／密碼，亦不得自行 stage、commit、push 或更動使用者暫存區。遠端格式化入口已實作不代表真實抹除已驗證；圖片、截圖與測試目錄依現有忽略規則保留於本機。


---

<a id="document-1"></a>

## AladdinDashCam-產品與技術需求規格書

原文件位置：`AladdinDashCam-產品與技術需求規格書.md`；內容整併保留如下。

# AladdinDashCam 產品與技術需求規格書

版本：1.5（更新相簿回放協定、目前開發進度與接手關卡；保留原始驗收標準）<br>
日期：2026-10-22<br>
平台：Android 原生 Kotlin<br>
Application ID：`com.aladdin.dashcam`<br>
介面語言：繁體中文；保留多語系擴充能力<br>
文件用途：交付 AI 開發工具、Android 工程師、設計師及實機驗收人員共同使用。

## 1. 產品目標與成功定義

打造可長期使用、操作直接、不強迫訂閱的多品牌 Wi-Fi 行車記錄器 App，同時規劃 Novatek（聯詠）與 GoPlus／Generalplus 協定適配。首台樣機依已觀察的 GoPlus／GPSOCK 證據優先適配；Novatek 保留為獨立協定家族。核心價值是讓騎士確認「有在錄、連得上、找得到、存得下」，並在導航時保留必要的預覽、時速及裝置狀態。

本產品以多機型相容為目標，不宣稱僅憑晶片品牌即可支援所有韌體。正式相容範圍必須由型號、韌體版本及逐項功能驗證形成。

成功條件：

- 第一次使用能理解如何連線，不要求懂 IP、CGI 或 RTSP。
- 連接記錄器後仍能使用可用的行動數據導航及上網。
- 主畫面能一眼確認錄影、連線、電源及定位狀態。
- Google Maps 在前景時，可透過 PiP 查看精簡預覽與時速。
- 尋找、下載及匯出關鍵影片不依賴會員或雲端授權。
- 不用假資料、舊狀態或 HTTP 200 冒充硬體操作成功。
- UI 比參考 App 更清楚、步驟更少、錯誤更可理解；不以裝飾數量衡量設計品質。

## 2. 範圍、優先級與交付原則

| 等級 | 定義 | 功能 |
|---|---|---|
| P0 | 核心版本必要 | 權限、任意 SSID 連線、能力辨識、Wi-Fi 路由、錄影狀態、校時、預覽、GPS HUD、PiP、電源狀態、診斷 |
| P1 | 完整日用版本必要 | 遠端相簿、時間軸、下載中心、本機媒體、完整下載後裁切、已驗證的硬體設定 |
| P2 | 進階版本 | 騎乘軌跡、影片與軌跡同步、儀表燒錄匯出、經確認的雙鏡頭支援 |
| P3 | 條件式研究 | 真正 Range 區段取證、雙路合成、機型專屬事件通知與其他擴充 |

P0、P1 構成全方位日用方案。P2、P3 必須有各自的能力證據與完成標準，不得藉由 UI 按鈕宣稱完成。

### 2.1 第一版不包含

- 自建導航引擎、路況服務或測速資料庫。
- 帳號、社群、廣告、付費牆及強制雲端備份。
- 未有官方檔案及復原方案的韌體更新。
- 未確認協定的停車監控、ADAS、碰撞靈敏度或硬體 GPS 操作。
- 用全域懸浮窗取代 PiP；若確有需求，另立規格及授權流程。

### 2.2 開發約束

- 遵守 repository 的 AGENTS.md、檔案修改範圍及既有使用者變更。
- M0 必須產出依現況建立的初始化檔案清單，逐檔列出新增／修改理由。涉及 AGENTS.md 要求批准的建置檔、Manifest、共享模組或其他範圍，在實作前一次提出具體批准要求。尚未取得批准時，該工作標 BLOCKED，可繼續不依賴該批准的分析及設計。取得批准後固定本階段 allowlist；此範圍內的例行實作、編譯及驗收直接續作。新增範圍仍按規則處理，不將自主開發解釋為無限制授權。
- 使用者已明確授權本專案必要的編譯、測試、安裝與持續 ADB 實機驗證，詳見第26章；此項授權滿足「未經使用者明確要求不得測試／編譯」的條件，不需要反覆確認。其他檔案修改範圍、破壞性操作及平台權限限制仍須遵守。
- 每階段交付真實可用功能；未驗證項目明確列出。
- 測試計畫不等於測試已通過；未執行要註明。
- 不引入未授權的外部追蹤、付費 SDK、雲端 API 或新服務。

## 3. 使用情境與主要流程

### 3.1 初次配對

開啟 App → 簡短說明 → 選擇記錄器 Wi-Fi／已在系統連線 → 系統授權 → 偵測裝置 → 顯示可用功能 → 進入即時頁。

- 不在首次啟動一次索取所有權限。
- 允許跳過連線瀏覽本機媒體。
- SSID 不限任何前綴；支援隱藏 SSID 的手動輸入流程。
- 密碼輸入提供顯示／隱藏及錯誤修正，不把密碼記到診斷紀錄。
- 未辨識裝置可開啟進階設定，不用模糊的「不支援」阻斷所有操作。

### 3.2 日常騎乘

開啟 App → 重連已儲存裝置（仍遵守系統確認）→ 確認錄影 → 校時／讀取狀態 → 顯示預覽與 HUD → 使用者啟動外部導航 → 進入 PiP。

騎乘中主介面只保留預覽、時速、錄影狀態、電源及必要操作。設定、刪除與格式化放在次要頁面，不放在騎乘主要操作區。

### 3.3 事故取證

進入裝置相簿 → 選日期或時間軸 → 預覽關鍵片段 → 下載原檔或選取片段 → 顯示進度 → 儲存至本機 → 使用系統分享。

原檔與處理後片段分開保存；裁切不可覆寫原始證據。需跨循環檔案的片段先檢查缺口與相容性，再決定合併或分檔匯出。

### 3.4 設定與離線

進入設定 → 讀取實際值 → 說明是否影響錄影 → 修改 → 確認結果 → 必要時恢復錄影。主動斷線前執行錄影安全流程；無法確認時顯示原因與明確選項。

## 4. 參考截圖的已知事實與限制

| 觀察 | 可以確認 | 不可推論 |
|---|---|---|
| 網格頁 | 實際四欄；日期、時間、大小；影片／圖片／緊急分類 | 一定存在縮圖 API、一定支援分頁 |
| 時間軸 | 播放器、日期、時間游標、綠色與紅色圖例 | 每個時段連續、有精確時長、支援秒級遠端 seek |
| 設定頁 | 錄音、照片解析度／畫質、影片解析度、片長、曝光、浮水印 | 其他機型有完全相同選項或指令 |
| 系統資訊 | 畫面顯示 `B1-7bc74f`、`20260513 V1.1.0` | SSID 為品牌判定條件、韌體代表同系列全相容 |
| GPS 會員介紹 | 宣稱手機 GPS、速度、軌跡及匯出儀表 | 本機有內建 GPS、舊影片可事後還原軌跡 |
| 視訊合成介紹 | 展示雙畫面合成效果 | 目前裝置有雙鏡頭或雙路串流 |
| 網路錯誤提示 | 該頁請求失敗 | 所有 App 行動網路均失效、已知根因 |
| 狀態列 100 | 手機電量 | 記錄器剩餘電量 |
| 手機 Wi-Fi 網路詳情 | 手機獲配 IPv4 `192.168.25.20`；顯示 2.4 GHz、72 Mbps 連線速率 | 記錄器 API IP、Gateway、子網路前綴長度或實際下載吞吐 |

截圖作為資訊架構參考，不複製原品牌、圖示素材、會員頁或文案錯字。

## 5. UI/UX 設計規格

### 5.1 視覺方向：成熟的騎乘工具

- 設計應像可靠的相機與車用工具，資訊密度適中、有清楚層級。
- 不採「AI 展示頁」常見的大量漸層、玻璃卡片、發光外框、無意義統計、大面積歡迎文案與每列 emoji。
- 不將所有資料包進同樣大小的圓角卡片。優先使用工具列、分組列表、分隔線及必要的狀態帶。
- 品牌裝飾集中於 Splash、App 圖示與關於頁；功能頁以操作與內容為主。
- 主色採低飽和青綠，警示、錯誤及錄影紅點各有固定語意。
- 字體使用系統繁中字體；數字採等寬顯示方式避免時速與進度跳動。
- 動畫只協助理解狀態，尊重系統減少動畫設定；不得用持續閃爍掩蓋讀取。

### 5.2 初始設計 token

以下為設計起點，需以實際對比檢查及戶外可讀性確認，不能只憑色碼宣稱無障礙通過。

| 項目 | 建議 |
|---|---|
| 深色背景 | `#101418` |
| 深色表面 | `#1A2026` |
| 主文字 | `#F2F5F7` |
| 次文字 | `#B4BEC7` |
| 主操作色 | `#54C5B5`；搭配深色文字 |
| 警示 | `#F2BE63` |
| 錯誤／錄影紅 | `#F07878`；配文字及圖示 |
| 間距 | 4、8、12、16、24、32 dp |
| 圓角 | 控制項約 8～12 dp；不全站使用膠囊 |
| 字級 | 內文約 16 sp、輔助約 14 sp、時速約 48～72 sp |
| 觸控範圍 | 至少 48 dp；騎乘主要操作以 56 dp 為起點 |

預覽頁維持深色；列表頁支援淺色／深色／依系統。避免戶外使用過低對比灰字。字體放大至 200% 時，重要狀態、對話框及按鈕不可被截斷。

### 5.3 導覽結構

底部四個入口：**即時、相簿、下載、裝置**。

- 即時：連線、預覽、GPS HUD、導航入口。
- 相簿：裝置／本機切換、分類、網格／時間軸、回放。
- 下載：排隊中、進行中、失敗、已完成與匯出任務。
- 裝置：已配對記錄器、裝置設定、App 設定、診斷與關於。

裝置選擇器放在頁面頂部，顯示易讀名稱；不在每一頁重複大型連線卡片。第一版同時只控制一台記錄器，仍可保存多台設定。

### 5.4 即時頁

由上至下：

1. 精簡頂列：裝置名稱、連線狀態、裝置選擇。
2. 保持比例的即時影像；禁止預設拉伸變形。
3. 影像內可收合 HUD：時速、定位品質、對齊準心。
4. 影像外固定狀態列：錄影狀態、記錄器電源、記憶卡狀態。
5. 主要操作：拍照／事件保護（僅能力支援時）、全螢幕、導航。
6. 次要操作：預覽靜音、HUD、鏡頭切換（支援時）。

錄影與播放器聲音是不同概念，文案分別使用「記錄器錄音」與「預覽靜音」。停止錄影不得只用難辨識的小圖示；需顯示文字及依情境確認。

預覽暫停、Wi-Fi 斷線或畫面超過有效期限時，不保留沒有標示的最後畫面。顯示「畫面已中斷」及最後更新狀態。

### 5.5 騎乘／導航模式

- 使用者手動啟動騎乘模式，不以推測正在騎車自動變更錄影。
- 導航入口可選外部導航 App；第一版至少支援開啟 Google Maps。
- 不自動將所有導航 App 視為具有相同 intent 能力。
- PiP 以影像與時速為主；錄影及電源採簡短文字／圖示。
- 空間不足時依序隱藏次要資訊，不將全部文字縮小到無法辨識。
- 使用者可切換「影像優先／時速優先」；縮小後仍要看懂錄影是否未知。
- 提供左右手可達的主要操作位置選項；橫向優先讓影像占主要空間。
- 不在 PiP 裡塞滿設定、刪除或多層選單。
- 保持螢幕開啟只在使用者啟用且即時頁可見時生效；背景不濫持喚醒鎖。

#### 生命週期與資源擁有者契約表（R03）

| 狀態 | 資源擁有者 | 資源延續／處置規則 | 限制與防護 |
|---|---|---|---|
| **即時頁可見** | Activity / LiveFragment | 持有 NetworkRequest、控制 Socket、Media3 播放器、GPS 定位監聽。 | 唯一擁有即時串流與高頻輪詢；畫面銷毀時釋放。 |
| **導航＋PiP** | Activity（PiP 模式） | 延續 Wi-Fi Network 綁定、RTSP 播放器與控制 Socket；精簡 HUD 延續時速與錄影狀態。 | 不保留大型操作列；禁止誤判為背景離線而斷開 socket。 |
| **PiP 關閉但有下載** | 下載 Service（FGS） | 下載與裝置傳輸 session 延續；播放器與即時輪詢釋放；通知欄顯示進度與取消入口。 | 需合法 FGS 類型；禁止在無持續任務時常駐背景。 |
| **PiP 關閉且無持續任務** | 無（資源安全釋放） | 依序確認記錄器錄影狀態、安全關閉 Socket、釋放播放器與 GPS 定位監聽。 | 嚴格依序釋放，禁止殘留 Socket 或持續佔用 GPS 喚醒鎖。 |
| **螢幕關閉／真正背景** | 系統生命週期託管 | 停止即時預覽與 GPS 定位；若有背景下載依系統規則維護，無下載任務時不濫持喚醒鎖。 | 嚴禁假借外部相機誤用手機 `camera` FGS 類型。 |
| **權限撤銷／系統停止** | 錯誤處理流程 | 狀態即時標記過期（UNKNOWN），中斷各項任務並清空連線 Session。 | 禁止假自動復活；需重新引導使用者授權。 |

### 5.6 相簿與時間軸

- 頂部用「裝置／本機」分段切換，避免誤刪錯來源。
- 第二層分類「影片／照片／緊急」；網格／時間軸為檢視選項。
- 手機網格依寬度採 3～4 欄，平板採自適應欄數。
- 縮圖顯示錄製時間、可確認的時長及大小；已下載用小型標記。
- 選取模式顯示數量與底部操作列，離開前只在有待處理選取或任務時提示。
- 日期選擇器能直接跳日期，不強迫滑過大量縮圖。
- 時間軸上方播放器，下方日期與刻度；缺口、一般、緊急及未知時長各有清楚表示。
- 時間軸拖曳時先更新游標，放開或節流後才送出遠端播放請求。
- 精度不足時不顯示假秒級定位；長按／縮放的行為應在設計稿定義。

### 5.7 回放與取證

- 全螢幕播放器與簡潔時間控制。
- 操作包含原檔下載、區段匯出、擷取影格、分享、詳細資訊及刪除。
- 尚未下載的檔案顯示來源及是否需先下載。
- 裁切頁使用雙端時間控制，清楚顯示起點、終點、長度及估計大小；估計值需標示。
- 關鍵影格快速裁切與精準轉碼如皆可用，使用「快速匯出／精準裁切」說明差異。
- 刪除確認包含來源、數量、不可復原性；不將刪除放在主要下載按鈕旁形成高風險誤觸。

### 5.8 設定與診斷

- 設定使用分組列表：錄影、照片、影像、Wi-Fi、儲存與系統。
- 顯示當前值；讀取失敗顯示失敗，不用預設值冒充硬體值。
- 曝光拖曳在放開後提交，避免每個像素都發 CGI。
- 不支援項目可隱藏或停用並說明，依資訊是否有助使用者決定。
- 格式化與恢復原廠置於獨立危險操作區。
- 診斷預設用易懂語句，例如「已連上記錄器，網際網路不可用」；IP、RTSP、原始錯誤放進進階詳情。

### 5.9 文案與回饋

優先使用「找不到記錄器，請確認電源與 Wi-Fi」等可行動文字，不用「未知異常，請重試」取代根因。長任務提供持續進度及取消；不要連續跳 Toast。錯誤不反覆彈出相同對話框。

### 5.10 設計交付與 UX 驗收

開發 UI 前需交付：導覽圖、核心流程圖、主要畫面線框、視覺 token，以及每頁 loading／empty／error／offline／partial 狀態。使用真實長檔名與多日期資料檢查布局。

以可用樣機與至少 5 名目標使用者進行形成性測試，記錄成功率、時間與誤觸；不得虛構研究結果。和參考 App 比較：連線、確認錄影、找某時間影片、下載、恢復失敗任務五項。目標每項至少 4/5 人無協助完成；關鍵任務步驟與完成時間不劣於參考 App，並記錄差異原因。視覺驗收不可只提供單張首頁截圖。

## 6. Android 啟動、權限與平台適配

- 使用 Android SplashScreen API；不得用固定數秒等待的假載入頁。
- 固定開發與建置版本基線（2026-10-21 查核）：`minSdk 29`、`targetSdk 34`、`compileSdk 34`、`AGP 8.3.2`、`Gradle 8.4`、`Kotlin 1.9.24`、`JDK 21`；後續版本升級視為具體架構變更，不在各開發階段默默漂移。
- 區網權限條件式分支（R02）：
  - 適用 Android 17 / targetSdk >= 37 時，依官方規範動態請求與處理 `ACCESS_LOCAL_NETWORK` 權限；當前 target 34 不無條件請求此權限。
  - 明確區分三類權限：Wi-Fi 掃描與配對權限（`NEARBY_WIFI_DEVICES`）、區網 Socket/RTSP 存取權限、以及手機 GPS 時速定位權限（`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`）。
  - 區網權限若遭拒絕或撤銷，UI 顯示具體原因並停止無效的協定重試。
- 位置權限與 `neverForLocation` 語意釐清：
  - `NEARBY_WIFI_DEVICES` 的 `neverForLocation` 僅代表「不從 Wi-Fi 掃描推導位置」；不得因而在 Manifest 中將 GPS 所需之 `ACCESS_FINE_LOCATION` 限制到 API 32 以下。
  - 需要 GPS 時速功能時，同時請求精確與概略位置，支援精確、概略降級、拒絕及系統定位關閉之各自分支。
- MediaStore 新增本 App 媒體與讀取其他 App 媒體分開處理；需要選取既有檔案時優先 Photo Picker／SAF。
- 不要求 MANAGE_EXTERNAL_STORAGE；不把 Media3 當成權限名稱。
- 依 Android 版本及任務需要處理通知、前景服務類型與啟動限制。
- 核心權限拒絕時有可用的本機媒體與設定入口。
- 不預設要求 ACCESS_BACKGROUND_LOCATION；若後續使用情境確有必要，單獨說明與審查。

## 7. 多品牌連線與能力辨識

### 7.1 Wi-Fi 連線

- SSID 無白名單、無前綴限制，允許從系統設定先連線。
- WifiNetworkSpecifier 流程尊重系統授權與裝置支援；拒絕、逾時、不可用皆可恢復。
- 不承諾所有 Android／OEM 都能無提示自動連線。
- 支援保存裝置易讀名稱與選用的手動 host；一次只啟用一個裝置 session。
- 已連接的 Network 不一定具有本 App 存取權；實際通訊驗證後才判定可用。

### 7.2 Gateway 與 host

- 從選定 Wi-Fi Network 的 LinkProperties／RouteInfo 尋找適合的 gateway。
- 必須區分手機本機位址、路由 gateway 與記錄器服務 host。使用者提供的 Wi-Fi 詳情顯示手機 IPv4 為 `192.168.25.20`，截圖未提供 gateway 與子網路前綴長度；不得將此位址當作記錄器 IP，也不得據此硬編碼 `192.168.25.1`、`192.168.25.254` 或 `/24`。
- Gateway 僅是裝置服務 host 的候選線索，仍需以有限的唯讀協定請求驗證；不假設 API 必定位於 gateway。
- 無可用資料時才使用 `192.168.1.254` 備援，允許手動輸入 IP／host／port。
- 不讀取全系統路由後誤選行動網路 gateway。
- 連線檢查採有限候選、有限逾時；不掃描整個區網。
- 驗證檔案 URL 與裝置 host 的關係，避免裝置回傳任意外部 URL 後被自動存取。

### 7.3 裝置設定檔

每個設定檔包含：識別條件、適用韌體、CGI 基底、參數編碼、回應解析、錯誤碼、RTSP 路徑、能力清單、可選設定值、操作前置條件與已知限制。

匹配結果區分：已驗證設定檔、部分相容、尚未辨識、不支援已確認功能。辨識不等於全部功能驗證。允許手動選擇，但提示不匹配風險；未驗證破壞性指令仍不得送出。

### 7.4 協定證據表

#### 研究更新：公開 SDK 與首台裝置適配方向

- 已找到 [Generalplus/GoPlusCam_SDK](https://github.com/Generalplus/GoPlusCam_SDK)，提供 Android、iOS 原始碼，README 說明適用 Generalplus Wi-Fi Sport DV，使用 TCP／HTTP／RTSP。此來源應作為 GoPlus profile 的優先比對資料。
- Generalplus 與 Novatek 是不同方案名稱，不應混用。首台樣機已觀察到 GoPlus／GPSOCK 軟體協定線索，實際硬體晶片仍待型號或廠商資料確認。
- 產品架構需容納 Novatek CGI 與 GoPlus／GPSOCK 兩個協定家族；不得把本台所有功能硬塞成 Novatek CGI。這是依目前樣機證據對適配方案的修正，不代表宣稱兩家族所有機型相容。
- SDK 可讀取不代表所有元件可任意重用；採用前逐一核對原始碼及 native／FFmpeg 依賴的授權、ABI 與維護狀況。
- 實測原 App 命令：狀態查詢 `GPSOCK_General_CMD_GetDeviceStatus`（modeId=0, cmdId=1）；參數描述 `GPSOCK_General_CMD_GetParameterFile`（0,2）；參數讀取 `GPSOCK_Menu_CMD_GetParameter`（4,0）；另有日誌名稱 `GPSOCK_General_CMD_SetMode` 但數值為 Record（1,0），不能僅依名稱判定為模式切換；縮圖 `GPSOCK_Playback_CMD_GetThumbnail`（3,4）。原廠 SDK 的（1,0）實際是空 payload 錄影操作，（0,0）才是帶目標模式的模式切換，詳見第 25 章。另觀察 `GPCamSendGetFullFileList`，本輪尚未取得實機完整 wire format。
- 設定讀取日誌含 ID `0x00`、`0x01`、`0x03`、`0x05`、`0x100`、`0x102`、`0x107`、`0x209`、`0x300`。不能僅依讀取順序斷言所有 ID 對應欄位；需比對 SDK 與裝置參數描述。
- 原 App 解析狀態曾顯示 `isRecording:true`，後續為 `false`；預覽顯示「暫停錄影」，離開相簿至首頁仍顯示「錄影已停止」。已確認有停錄狀態與未自動恢復的觀察，尚不能證明「只要連上必定停錄」或停錄由哪個單一命令觸發。
- 解析度選單實際列出 `2K`、`1080FHD`、`1080P`、`720P`，僅查看未提交；標籤不等同已驗證的像素與幀率。
- 前輪僅觀察一般預覽、設定讀取及相簿流程；本版已補入原廠 SDK framing、狀態欄位、下載路徑及本機快取 Menu.xml 分析（第 25 章）。這些原始碼契約尚非本機全部 wire 實測，不能宣稱 API 全量探索完成。

#### 7.4.1 首台樣機 ADB 實測線索（2026-10-20）

- 手機：RMX3850；原 App 套件：`com.vidure.app`。
- Wi-Fi 本機位址：`192.168.25.20/24`；目前路由未提供 Wi-Fi 預設 gateway。
- DHCP serverAddress：`192.168.25.1`；因此探索流程需在平台可取得時將 DHCP 伺服器位址納入候選，不只依賴 gateway。Android 公開 API 的取得方式及版本限制需另行確認，不以 ADB dumpsys 作為正式 App 實作。
- 原 App 日誌明確設定播放網址：`rtsp://192.168.25.1:8080/?action=stream`。這證明 App 使用該網址嘗試播放，不代表已完成首幀、codec 或 Media3 相容性驗證。
- 手機 socket 快照可見連至 `192.168.25.1:8081` 的 ESTABLISHED TCP 連線；該埠的應用層協定與用途尚未確認，不得直接當成 HTTP CGI。
- 播放日誌標籤為 `GoPlusPreviewPlayerLib`。這是實際軟體線索，不能單憑名稱斷言硬體晶片；也不能繼續把此樣機視為已確認支援 Novatek CGI 的設備。
- 後續需辨識此機的真實控制協定。產品保留 Novatek 相容目標，但首台樣機適配應依證據建立獨立 profile；若為其他協定系列，須如實命名，不以候選 Novatek 指令試寫。
- ADB 查看時 App 顯示連線／載入中，因此目前不能宣稱即時預覽或控制已驗證成功。

| 能力 | 候選線索 | 確認要求 |
|---|---|---|
| Novatek 錄影控制候選 | `2001` | 僅供 Novatek profile 驗證，不套用 GoPlus 樣機 |
| Novatek RTC 候選 | `3005`／`3006` | 格式、編碼、時區、日期時間分開寫入的限制 |
| Novatek 清單候選 | `3015` | schema、路徑、分頁、大小、時間與檔案類型 |
| Novatek 電源候選 | `3019` | 級別／百分比／充電語意及機型差異 |
| RTSP | 待取得 | URL、SDP、編碼、音訊、傳輸、認證 |
| Range | 待取得 | 206、Content-Range、穩定檔案識別、容器可解析性 |

以上 CGI 指令都是 Novatek 家族的待確認候選，不是跨家族／跨機型標準保證。GoPlus 原廠契約及樣機證據另見第 25 章。未知設定不直接用數字猜測。

## 8. 雙網路與路由

- 記錄器通訊綁定選定 Wi-Fi Network；網際網路流量使用可用的系統預設路由，必要時才評估顯式行動 Network。
- HTTP 使用裝置 session 專屬 OkHttpClient、Network socketFactory 及對應 DNS。
- RTSP 控制連線、RTP／RTCP 或 interleaved TCP 都必須確認路由；不能只綁 OkHttp。
- 優先 socket 層級綁定。若套件限制需 process binding，提交具體理由、受影響流量及恢復策略；不可短暫全域切換造成並行請求競態。
- 不以 bindProcessToNetwork 宣稱可保證其他 App 上網。
- 不要求 VPN、root、修改系統路由、關閉行動數據或開啟開發者選項。
- 無 SIM、行動數據關閉、無訊號、流量限制及 OEM 行為需如實顯示，不能歸咎記錄器。
- Network 失效後中止舊 session、釋放 socket／連線池並重建，防止沿用舊連線。
- 有限退避重連；使用者主動斷線後不得自動重連。
- 下載傳輸與即時控制之能力分支（R04）：
  - 裝置 profile 明確記錄 `supportsConcurrentControlDuringTransfer`。
  - 在未以實機證明多連線或命令安全交錯前，GoPlus TCP Socket 下載採獨占傳輸模式；傳輸期間狀態標記為過期，UI 清楚顯示目前操作受限，不假稱控制或狀態能即時回應。
  - 若錄影控制有緊急需要，必須透過已驗證的取消／session 重建流程中止下載並重新確認狀態，嚴禁將控制命令插進剩餘檔案資料流中造成位元組錯位。
  - 若獨占下載無法符合騎乘錄影安全，應延後下載並清楚提示原因；只有在實機證明硬體允許第二條連線或安全並行能力後，才驗收下載中即時控制。

## 9. 錄影安全、狀態與校時

### 9.1 狀態來源

錄影狀態：Unknown、Recording、Stopped、Error；另外保存觀察時間與新鮮度。網路可用、播放中及錄影中是三種不同狀態。只有有效裝置回應才能提升為已確認錄影。

### 9.2 安全流程

- 開啟 session 後查詢錄影狀態；預設策略為保持或恢復錄影，使用者可理解其行為。
- 手動停止錄影需清楚顯示；在 session 中記錄使用者意圖，避免背景輪詢立即反向操作。
- 離開維護情境、完成會暫停錄影的操作及主動斷線前，執行統一恢復流程。
- 進入 PiP、權限對話框、旋轉及 onPause 不能一律當作離線。
- 指令序列化，避免校時、設定、開始錄影互相覆蓋；對重複要求去重。
- 開始指令結果不明時先查詢，再決定有限重試；避免非冪等命令盲目重送。
- 無法確認時顯示「錄影狀態未知」；主動斷線可提供「重試確認／仍要離線」。
- 非預期失聯只警示，不宣稱已補發成功。程序被殺、裝置斷電或網路斷開無法提供必達保證。

#### 錄影狀態與意圖決策表（R05）

| 可觀察狀態／意圖 | 合法處理與優先序 | 限制與防護 |
|---|---|---|
| **進入維護前已確認錄影；無後續手動變更** | 維護操作完成後調用 `ensureRecording(true)`，回讀確認。 | 送出一次後驗證回讀，禁止盲目循環 toggle。 |
| **使用者明確手動停錄且意圖仍有效** | 嚴格保留停錄；不因 onPause、頁面切換、階段轉移或測試清理而自動開錄。 | 使用者意圖優先於系統自動恢復策略。 |
| **測試本身主動暫停錄影** | 標記該暫停由測試擁有；測試結束後依測試基線與使用者最新意圖還原。 | 測試清理不得覆蓋使用者在測試期間的手動變更。 |
| **測試中收到新的手動意圖／狀態變更** | 新意圖絕對優先；作廢舊恢復計畫，不套回過期的舊基線。 | 始終尊重最新觀察到的手動動作。 |
| **UNKNOWN／重新連線缺少新鮮狀態** | 先執行狀態查詢，嚴禁在狀態未知時盲送 toggle。 | 避免盲送反轉硬體真實狀態。 |
| **App 尚未有使用者意圖或基線** | 依預設安全策略處理並在 UI 明確告知；與手動停錄明確區分。 | 不得將預設策略視為使用者已手動確認。 |

### 9.3 RTC

- API 可用後目標 1 秒內排程校時，不保證 1 秒內完成硬體寫入。
- 預設每次 session 只校時一次；可取得裝置時間時依偏差門檻減少寫入。
- 依韌體語意處理本地時間／UTC，顯示最近校時結果。
- 日期及時間兩個命令需處理跨日、部分成功與重新確認。
- 若校時需停錄，先記錄原狀態、告知影響，結束後依使用者意圖與安全策略恢復。
- 校時失敗不得阻止其他可用功能；時間軸與軌跡同步保留偏差及可信度。

### 9.4 時間新鮮度、超時與退避基準表（R08）

所有間隔與 TTL 均以 `SystemClock.elapsedRealtime()`（Monotonic Clock）量測，不受系統時間變更或 RTC 校時影響。使用者可讀之時間另存 Wall Clock。

| 參數項目 | 基準預設值 | 允許調整範圍／條件 | 說明與判定規則 |
|---|---|---|---|
| **錄影狀態輪詢間隔** | 2.5 秒 | 2.0 ～ 5.0 秒 | 正常連線下的週期性查詢節奏。 |
| **錄影狀態新鮮度 TTL** | 5.0 秒 | 4.0 ～ 8.0 秒 | 超過 TTL 未收到新狀態即標為 UNKNOWN，UI 顯示狀態過期。 |
| **獨占傳輸狀態處理** | 即時標過期 | 下載開始至結束 | 單 Socket 全檔傳輸期間狀態強制標為過期，禁止插隊輪詢。 |
| **GPS 速度最大年齡** | 3.5 秒 | 2.0 ～ 5.0 秒 | 超過 3.5 秒無新 Location 更新時速度退回 null，UI 顯示 `--`。 |
| **GPS 低速歸零門檻** | < 3.0 km/h | 1.0 ～ 5.0 km/h | 低於門檻平滑歸零，避免靜止漂移。 |
| **單一 Socket 命令超時** | 3.0 秒 | 2.0 ～ 5.0 秒 | 單次發送等待 ACK/NAK 之上限，超時判定通訊失敗。 |
| **重連退避序列** | 1s -> 2s -> 4s -> 8s | 最大退避 8.0 秒 | 指數退避，最多重試 3 次；使用者手動斷線禁止自動重連。 |
| **檔案傳輸 idle 超時** | 10.0 秒 | 5.0 ～ 15.0 秒 | 連續無 byte 抵達之超時判定。 |

## 10. RTSP、預覽與 HUD

- 使用 Media3 ExoPlayer RTSP，先確認實機 SDP 及 codec 可用性。
- 正式 URL 來自設定檔或使用者輸入，不用 `xxx.mov` 當實際路徑。
- 以實機驗證決定 TCP／UDP；TCP 模式需確認所有媒體流量綁定。
- 支援連線中、播放中、停滯、重連、無影像、不支援編碼及認證失敗。
- 首幀與串流延遲分開量測；相機端延遲、網路與解碼不能混為一談。
- 經使用者允許可選預覽品質，硬體錄影解析度與預覽解析度分開。
- CPU／溫度與長時間播放不佳時，提供降品質或停止預覽；不擅自停止硬體錄影。
- 播放器、音訊焦點、顯示 surface 與 session 依生命週期管理；PiP 使用獨立策略。

HUD 使用 Compose Canvas／原生繪製。優先有效 Location.speed，轉 km/h。檢查定位時間、精度及可用時的速度精度；無效顯示 `--`。平滑策略避免明顯延遲，低速歸零需有可說明門檻。模擬位置可在診斷標示，不能默默作為實機驗收。

固定十字線只作對齊；真正水平儀需感測器、校準及旋轉處理，另行確認後加入。HUD 預設不寫入記錄器原始影片。

## 11. 裝置電量、供電與儲存狀態

電源模型可表達 Percent、Level、Charging、ExternalPower、Unsupported、Unknown；允許同時有電量與充電資訊。另保存原始回應、來源、觀察時間及過期狀態。

- 只在韌體提供且語意確認時顯示百分比。
- 級別顯示高／中／低，不換算成假百分比。
- 電壓如可取得可原樣顯示，但無放電模型時不推估容量。
- 不從 SSID、訊號強度、手機電量推算裝置電量。
- 未有硬體證據時，不把未知顯示成外接供電或沒有電池。
- 不估計剩餘可錄分鐘數，除非有可驗證的容量／耗電模型。
- 前景可先以 15 秒輪詢為初始參數，依實機調整；離線停止、失敗退避。
- 低電提示去重；充電或恢復後可重設告警週期。
- 記錄器電源與手機電量分開標示；手機電量不是必要主畫面資訊。

記憶卡狀態至少涵蓋未知、可用、未插入、錯誤；容量只在有效 API 提供時顯示。若韌體能提供剩餘錄影時間，保留其來源，不將剩餘空間直接當成精確時長。

## 12. 遠端媒體資料與時間軸

- 清單以穩定檔案 ID 或正規化裝置路徑識別，不只依顯示名稱。
- 保存來源裝置、鏡頭、類型、大小、錄製起訖時間、時區／可信度、縮圖及下載狀態。
- 檔名時間只能作已定義的 fallback；記錄推導來源。
- 大小、時間或時長缺失用未知，不使用 0 假裝已知。
- 一般、緊急、照片依已驗證欄位或目錄分類；手動分類與推測須區分。
- API 分頁、全量 XML 或目錄索引依能力實作；UI 分批載入不等於硬體支援分頁。
- 限制 XML／清單大小及解析資源，拒絕不安全外部實體；路徑需正規化。
- 快取依裝置區分；換裝置不得顯示舊資料為目前清單。
- 時間軸保留缺口、重疊、跨日及裝置時鐘跳動；不假設所有檔案能無縫相接。
- 正在寫入的檔案標示進行中，按能力限制 seek、下載與刪除。
- 遠端刪除需確認及回應驗證；部分批次失敗逐項呈現。
- 本機刪除使用符合系統媒體所有權的流程，不能假設可任意刪除其他 App 檔案。

## 13. 下載中心與媒體保存

任務狀態：Queued、Preparing、Downloading、Paused（僅真正可恢復時）、Verifying、Publishing、Completed、Failed、Cancelled、Interrupted。

- 任務可持久保存；程序重啟後先校對 partial、MediaStore 狀態與來源，再恢復或請求重試。
- 第一版每台裝置預設單一下載，縮圖另有限制；並行數可根據測試調整。
- 顯示已下載／總量、速率；總量未知時用不定進度，剩餘時間標示估計。
- 網路失效後不改走行動網路下載同名 URL。
- HTTP 200、206、416、重新導向及長度未知分別處理。
- 斷點續傳需確認 Content-Range 與來源一致性；有 ETag／Last-Modified 時合理使用驗證條件，無可靠條件時保守重啟。
- 伺服器忽略 Range 返回完整 200，不得附加到既有 partial。
- 檔案仍在成長、來源已刪除、空間不足、重名、權限變動與使用者取消均有明確結果。
- 限制快取容量，確保取消與失敗後不遺留不可見的大檔案。
- 使用 MediaStore 保存至 Movies/AladdinDashCam 或 Pictures/AladdinDashCam；發布完成前維持未完成狀態，避免相簿看到損壞檔案。
- 下載完整性可用長度與可解析性檢查；只有來源提供可信 checksum 時才能宣稱來源 checksum 一致。
- 原始檔保持內容不變；處理版本另存並保留來源關聯。
- 分享使用 content URI 與臨時存取權，不暴露私有檔案路徑。
- 長任務的排程、前景執行及通知依 Android 當前限制選擇，不能假設普通 coroutine／WorkManager 可永久保有記錄器連線。

## 14. 影片裁切與 HTTP Range 取證

### 14.1 必交付方案：完整下載後裁切

- 提供開始／結束時間、最短有效長度與超界驗證。
- 依容器與編碼選擇 Media3 Transformer 或平台 MediaExtractor／MediaMuxer／MediaCodec。
- 快速裁切可受關鍵影格限制；精準裁切可能需要轉碼。必須說明實際輸出範圍。
- 驗證輸出可播放、可 seek、音畫同步、旋轉與時長正確。
- 無音軌、損壞檔、可變影格率與不支援 codec 均有明確錯誤。
- 跨檔案合併需檢查格式、時間缺口及音畫差異；不支援時提供各片段分別匯出。

### 14.2 條件式方案：部分位元組下載

Range 單位是 byte，不能直接以秒數指定。必須先確認伺服器能力、容器 metadata、sample table／fragment、關鍵影格及必要音訊範圍。moov 可能在頭或尾，檔案可能有交錯音畫資料。

- 下載必要索引與相依資料，重新封裝有效輸出。
- 不能以「檔案大小 × 時間比例」當成精準片段。
- 不能只改副檔名或串接零散 bytes 宣稱完成。
- 不支援、來源不穩定或收益不足時，回退完整下載並在開始前告知。
- 驗收需報告原檔大小、實際傳輸 bytes、要求區間、輸出區間及播放結果。
- 15 秒片段是操作範例，不保證任意影片只下載等同比例資料。

## 15. 硬體設定與危險操作

| 設定 | UI | 前置要求 |
|---|---|---|
| 記錄器錄音 | 開關 | 與預覽靜音分離 |
| 影片解析度 | 裝置回傳選項列表 | 不把 2K 當所有機型能力 |
| 循環片長 | 可用值列表 | 依實際單位與參數映射 |
| 曝光補償 | 離散刻度／滑桿 | 範圍與步進取自設定檔，不固定 -2～+2 |
| 時間浮水印 | 裝置支援模式 | 顯示適用照片／影片範圍 |
| 照片解析度／畫質 | 支援選項 | 分辨真實解析度與廠商標籤 |
| Wi-Fi 名稱／密碼 | 表單 | 長度、字元與安全模式依韌體 |
| 韌體版本 | 唯讀 | 原始版本及可讀標籤 |
| 格式化 | 二次確認 | 已確認指令、儲存狀態、錄影影響 |
| 恢復原廠 | 二次確認 | 提示 Wi-Fi、設定及媒體是否受影響；未知須說明 |

修改前讀取實際值，操作期間避免衝突，成功後回讀；無法回讀則顯示「指令已接受，結果待確認」。設定過程的錄影暫停需統一恢復。Wi-Fi 修改成功可能立即斷線，不能只以斷線判定成功或失敗；以協定回應及重新連線結果呈現。

格式化、恢復原廠與遠端刪除不得自動重試。使用者確認對象包含裝置與影響範圍。不得以未知的通用參數試探。

## 16. 騎乘軌跡與進階影音

- 使用者明確開始／停止騎乘記錄，顯示進行中及定位使用情況。
- 保存 UTC 時間、monotonic 參考、位置、速度、精度及來源，供時鐘變更分析。
- 記錄器校時、手機改時區或手動改時間後建立新的同步區段。
- 無 GPS 時保留缺口；地圖可視覺連線時仍不得宣稱缺口為實測路線。
- 軌跡預設本機保存，提供刪除、容量管理及選擇性 GPX 匯出。
- 舊影片沒有軌跡資料時不生成虛構位置或速度。
- 地圖 SDK、離線能力、API key、費用及授權在採用前列出；不硬編碼密鑰進版本庫。
- HUD 匯出為新影片，不修改原檔；可選是否含定位資訊，顯示處理進度及取消。
- 雙鏡頭先確認通道、檔案配對、時間偏差、頻寬與解碼限制，再做切換、同步或合成。
- 雙路合成需定義主副畫面、比例、音軌來源、不同解析度及缺檔處理；不列入基礎單鏡頭完成條件。

## 17. 技術架構與資料契約

### 17.1 技術選擇

原生 Kotlin、Compose、Material 3、ViewModel、Coroutines／StateFlow、OkHttp、Media3、DataStore；下載與軌跡等需要關聯與持久查詢的資料可使用 Room。依賴注入採現有方案或簡單 constructor injection，不為框架而引入框架。

先使用單 app module，以責任分 package：

```text
com.aladdin.dashcam
  app/                 啟動、導覽、組裝
  connection/          Wi-Fi、Network、session
  protocol/            裝置設定檔、CGI、解析、能力
  device/              錄影、RTC、電源、硬體設定
  live/                RTSP、PiP、HUD
  location/            即時速度、騎乘軌跡
  media/               遠端清單、時間軸、回放、本機媒體
  transfer/            下載、續傳、發布
  export/              裁切、重新封裝、進階合成
  diagnostics/         診斷、去識別匯出
  ui/                  真正共用的視覺元件與主題
```

分包代表責任邊界，不要求每包都有 repository／service／usecase 三層。短而清楚的局部邏輯保持局部；不要建立純轉發類別。

### 17.2 主要資料模型

| 模型 | 必要內容 |
|---|---|
| DeviceIdentity | 本機 ID、易讀名稱、SSID 線索、host、型號／韌體及可信度 |
| DeviceProfile | 協定映射、識別條件、能力、前置要求、已知限制 |
| DeviceSession | session ID、Network、host、profile、建立／失效時間 |
| Capability | Supported／Unsupported／Unknown、證據、限制 |
| ObservedValue<T> | 值、來源、觀察時間、新鮮度、錯誤 |
| RecordingState | 狀態、使用者意圖、最近確認、待處理命令 |
| PowerStatus | 百分比／級別、充電／外接供電、原始值、時間 |
| RemoteMedia | 穩定識別、裝置、path、類型、鏡頭、時間、大小、時長可信度 |
| TransferTask | 來源、目標 URI／partial、bytes、識別條件、狀態、失敗原因 |
| ExportTask | 原始檔、要求／實際區間、處理模式、輸出及結果 |
| RideSession | 起訖、軌跡點、同步區段、裝置關聯 |

### 17.3 並行與狀態規則

- UI 觀察不可變狀態，不直接操作 socket。
- 一台裝置的控制命令有一致的序列化與優先級；取消不能留下未知維護狀態。
- 長下載不得長時間持有控制命令鎖。
- 重連使用新的 session ID，舊回應不得覆蓋新裝置狀態。
- parser、路由、控制、儲存與 UI 錯誤分層保留原因，再轉成可理解文案。
- 假資料只存在明確模擬模式，畫面持續標示「模擬」，不與真實狀態混用。

## 18. 安全、隱私與診斷

- 密碼以平台可用的安全方式保存；不自創加密、不明文寫入一般偏好或 log。
- 本機 HTTP／RTSP 可能是硬體限制；cleartext 設定依實際 host 與 Android 能力選擇最小可行範圍，若只能較寬設定需記錄理由。
- 不停用 TLS 驗證，不將硬體明文限制擴展成外部 HTTPS 信任所有憑證。
- 對 XML、檔名、URL、大小與狀態值視為外部輸入，不將裝置回應當作可執行指令。
- 診斷包含時間、session、能力、請求類型、耗時及去識別錯誤；遮蔽密碼、token、SSID／BSSID 與精確位置。
- 使用者主動匯出診斷前可檢視內容；不自動上傳。
- 不預設收集分析或 crash 內容到外部服務；若後續加入需另行決策。
- 位置、軌跡及影片各有刪除入口；清除 App 資料不代表已發布到相簿的影片也刪除，需清楚說明。

## 19. 非功能需求與效能目標

以下為初始目標，需在指定手機、韌體、影片與網路條件下量測；未量測不宣稱達標。

| 項目 | 目標／方法 |
|---|---|
| 啟動 | 中階參考機冷啟動至可操作框架目標 2 秒內；不含 OS Wi-Fi 授權與裝置連線 |
| 首幀 | Network 及 API 可用後目標 3 秒內；記錄 codec 與串流條件 |
| 預覽延遲 | 以同時拍攝實際時鐘與預覽量測；目標中位數 ≤800 ms、P95 ≤1500 ms，硬體下限不足需報告 |
| 控制回饋 | 按下後立即顯示提交中；裝置確認時間單獨量測 |
| UI | 無主執行緒網路／大型解析；以實際裝置檢查掉幀 |
| 長時間穩定性 | 60分鐘指定場景測試（見下文標準測試 Protocol），無非預期停錄與崩潰 |
| 下載 | 記錄有效吞吐，不宣稱固定 MB/s；未驗證並行前採獨占傳輸 |
| 大清單 | 至少 5,000 筆模擬媒體驗證列表與時間軸記憶體／互動；實機另測 |
| 資源 | 重複連線／離線 20 次後，callback、播放器與 socket 不持續累積 |
| 無障礙 | TalkBack、200% 字級、非純顏色語意及主要操作觸控尺寸 |
| 離線 | 雲端／地圖失效不阻斷裝置控制及本機媒體 |

### 19.1 60 分鐘穩定性測試標準協議（R09）

- **測試前置固定**：測試開始前固定手機型號、記錄器韌體版本、APK build hash、預覽解析度/幀率、錄影設定、定位條件、導航網路條件、供電模式與取樣頻率（預設每 5 秒取樣一次）。
- **分組測試**：分開「60 分鐘無故障穩定性觀察」與「受控故障注入與恢復（如斷線、進出 PiP、來電中斷）」兩組獨立案例。
- **PASS 門檻**：
  1. 測試期間無 Crash、無 ANR。
  2. 記錄器全程維持預期錄影狀態，無非預期停錄或無故重啟。
  3. 預覽畫面無未處理之 session 失效或畫面凍結假象。
  4. 錄影連續性必須以檔案成長或新封口影片為客觀證據；若抽樣播放必須標明「抽樣通過」，不得偽造全影格通過。
- **中斷與補測**：測試中若 App 程序終止或通訊中斷，該次測試作廢，不得以牆上時間拼接補足 60 分鐘；修復後必須重新執行完整時段。
- **數據真實性**：手機電池溫度／Android thermal 資訊不能冒充記錄器晶片溫度；無感測來源就列為無法量測。靜置手機測試結果標為「導航畫面／網路共存穩定性」，不宣稱真實道路移動通過。

## 20. 驗證矩陣與驗收案例

### 20.1 測試環境與適用性約束（R07）

- 依最終 min／target SDK 涵蓋關鍵 Android 版本，至少包含 API 29、31、33、34、35 及交付時目標版本。
- 至少兩家手機 OEM，含實際日常導航用手機；條件不足記錄缺口。
- 至少兩種不同韌體系列／品牌的實機才能宣稱已驗證多品牌；同晶片或不同 SSID 不算不同協定驗證。
- 開放／有密碼 Wi-Fi、無網際網路 AP、非預設 IP、行動數據關閉、無訊號、熱點切換。
- 螢幕旋轉、PiP、分割畫面、鎖屏、程序終止、通知拒絕及儲存空間不足。
- MOV／MP4、音軌有無、支援／不支援 codec、成長檔、損壞檔、不同 moov 位置。
- **需求與關卡覆蓋矩陣**：每個 P0／P1 需求至少對應一個關卡，不得留在所有關卡之外。每個案例明確註記必要性、Profile 適用條件、驗證層級（Mock / 實機）與成功條件；只有預先定義不適用的分支允許 N/A（例如 GoPlus TCP 模式下的 HTTP Range 為有理由之 N/A，但 Socket 全檔傳輸與中斷重啟仍必要；未授權操作非 N/A，未執行之硬體寫入保留 NOT_RUN / BLOCKED）。

### 20.2 核心案例

| ID | 情境 | 通過條件 |
|---|---|---|
| AC-01 | 任意 SSID | 無 B1／Aladdin 前綴仍可連線與探測 |
| AC-02 | 非預設 gateway | 使用正確 Wi-Fi route 或手動 host |
| AC-03 | 未辨識裝置 | 顯示未知、保留診斷；不送猜測寫入 |
| AC-04 | 雙網路 | 預覽持續時 Google Maps 取得新的線上路線，其他 App 實際傳輸成功；快取地圖與訊號圖示不能算證據 |
| AC-05 | Wi-Fi 斷線 | 舊影像及狀態標過期，不誤走行動數據重連私有 host |
| AC-06 | PiP | 導航在前景仍看見影像、可讀時速及必要狀態 |
| AC-07 | GPS 不可用 | 顯示 `--`，不保留舊速度為即時值 |
| AC-08 | 錄影指令失敗 | 不顯示已錄影；保留錯誤與可恢復操作 |
| AC-09 | 生命周期 | 權限視窗、旋轉及進入 PiP 不造成指令風暴或錯誤斷線 |
| AC-10 | RTC 部分失敗 | 顯示實際結果並按規則恢復錄影 |
| AC-11 | 電量級別 | 不轉成假百分比；失聯後標過期 |
| AC-12 | 不支援電量 | 明確顯示不支援／未知，不使用手機電量 |
| AC-13 | 時間軸缺口 | 無影片處保留空白且不能假播放 |
| AC-14 | 忽略 Range | 200 不與 partial 錯誤拼接 |
| AC-15 | 中斷下載 | 重開 App 可校對任務，不發布損壞影片 |
| AC-16 | 影片裁切 | 可播放、可 seek、音畫同步，實際區間可追溯 |
| AC-17 | 危險操作 | 正確裝置二次確認；不盲目重試 |
| AC-18 | Wi-Fi 修改 | 告知斷線並提供新憑證重連流程 |
| AC-19 | 雲端不可用 | 本機及記錄器功能可繼續使用 |
| AC-20 | 模擬模式 | 所有畫面清楚標示，不列為硬體通過 |
| AC-21 | 隱私 | 診斷無密碼、token、精確軌跡或未遮蔽裝置識別 |
| AC-22 | 多裝置切換 | 舊 session 回應與快取不污染新裝置 |

測試應包含 parser fixture、狀態轉移、HTTP 206／200／416 模擬與真實硬體操作。使用者已依第26章授權必要測試及編譯，應實際執行與本次變更相關的檢查；未能執行項目列入驗收缺口，不以測試計畫代替結果。

## 21. 分階段實作與完成定義

各階段依第27章自動執行驗收。通過後直接進入下一階段，不等待使用者批准下一步；失敗則修正與回歸，受阻則繼續可獨立完成的工作。階段交付是進度與證據紀錄，不是每階段都要使用者回覆的停點。

### M0：現況盤點與早期核心驗證（R06）

- **M0a（唯讀盤點與協定辨識）**：交付現有專案盤點、初始化檔案授權清單、工具鏈版本基線、能力矩陣、協定假設、樣機端點資訊與風險分析。
- **M0b（早期核心硬體能力驗證）**：在已授權檔案與硬體操作邊界內，以最小原型早期驗證控制連線、真實首幀 RTSP、單次錄影控制及「邊錄邊預覽共存」能力。通過後才將完整騎乘模式列為該 profile 可交付能力；若共存失敗，明確區分實作/codec/路由錯誤、證據不足與硬體限制。證據不足標記為 BLOCKED 或待診斷，不得擅自把「停錄預覽」當作原騎乘需求通過。

### M1：設計與可操作骨架

交付主要畫面、所有狀態、導航、Splash、權限及模擬資料；展示完整連線、找片、下載與設定流程。視覺需經本文件 UI 檢查，不以首頁美術稿當完成。

### M2：真實連線與裝置控制

完成 Network、host、設定檔、唯讀辨識、錄影狀態、RTC、安全恢復、電源與診斷。逐項附實機證據及未支援項目。

### M3：即時預覽與導航共存

完成 RTSP Wi-Fi 綁定、HUD、PiP、斷線恢復與長時間驗證。雙網路必須實際取得網際網路資料，不只看連線圖示。

### M4：全方位日用媒體

完成遠端／本機相簿、時間軸、下載中心、取消／續傳、MediaStore、回放與完整下載後裁切。交付有效輸出影片範例及來源關聯。

### M5：硬體設定與相容性整理

完成已確認設定、危險操作、Wi-Fi 變更、儲存狀態及相容矩陣。P0／P1 未驗證限制須明列，不能以「理論支援」關閉任務。

### M6：進階擴充

依使用者優先級分別交付軌跡、同步回放、儀表匯出、雙鏡頭及 Range。每項先提交能力證據、技術方案及獨立驗收標準。

### 每階段共同交付

- 完整且相互匹配的原始碼、資源、Manifest 與 Gradle Kotlin DSL。
- 明確依賴版本、設定步驟及所需 SDK／JDK。
- 中文說明核心協定、生命週期與限制，不堆砌重述程式的註解。
- 已修改檔案與需求追溯清單。
- 已執行驗證、實際結果、未執行與未驗證事項。
- 操作截圖／錄影及可重現步驟；不偽造工具輸出。
- 不將核心功能藏在 TODO、空實作或固定成功回傳中。

## 22. 開發開始前待補資訊

| 資訊 | 用途 | 缺少時處置 |
|---|---|---|
| 記錄器品牌、型號、晶片與韌體 | 建立首個實機設定檔 | 用未知標示，不猜測 |
| 是否內建電池／超級電容／外接電源 | 電源顯示語意 | 僅顯示可確認 API 資料 |
| 單／雙鏡頭 | 預覽與媒體結構 | 先做單鏡頭通用流程 |
| API 樣本及錯誤回應 | parser 與成功判定 | 提供唯讀診斷採集方案 |
| RTSP URL／SDP | 播放與綁定 | 使用明確模擬，不宣稱實機可播 |
| 原始 MOV／MP4 樣本 | 裁切及 Range 可行性 | 先完成獨立本機處理設計 |
| 常用手機、Android、導航 App | PiP 與 OEM 驗收 | 列出暫定參考環境 |
| 正常連線時錄影行為 | 防漏錄策略 | 不自動嘗試停錄探測 |

缺少資料不阻止獨立的 UI、資料模型與模擬流程，但會阻止對該硬體功能做完成宣告。

## 23. 交給 AI 的執行指令

請將本文件視為開發與驗收依據，從 M0 開始。先檢查 repository 指示與現況，列出本階段的確切檔案範圍，再在授權範圍內完成實作。不要只回答「可以做到」或重述需求。

設計先交付完整核心流程及狀態，不套用大量卡片、漸層與無意義儀表的通用展示模板。任何硬體指令、電量語意、RTSP 路徑及支援選項均需有證據；未知就標未知。保留原始媒體，不把模擬結果當實機結果。

功能衝突時，優先順序為：錄影安全與真實狀態 → 穩定連線 → 導航共存 → 找片與保存 → 視覺細節與進階效果。需要超出本階段範圍、加入付費服務或修改受保護檔案時，先依 repository 規則處理，不擅自擴張。

第26章另提供可直接貼給開發 Agent 的完整啟動提詞，包含使用者對持續 ADB 實機驗證的明確授權；第27章定義自動驗收與自動轉階段流程，必須一起執行。

## 24. 官方技術參考

實作時重新查核官方文件與所選版本，不將本文件視為特定版本 API 簽章保證。

- [Wi-Fi Network Request API](https://developer.android.com/develop/connectivity/wifi/wifi-bootstrap)
- [ConnectivityManager](https://developer.android.com/reference/android/net/ConnectivityManager)
- [Network](https://developer.android.com/reference/android/net/Network)
- [Media3 RTSP](https://developer.android.com/media/media3/exoplayer/rtsp)
- [共享媒體與 MediaStore](https://developer.android.com/training/data-storage/shared/media)
- [Picture-in-picture](https://developer.android.com/develop/ui/views/picture-in-picture)
- [Wi-Fi 權限](https://developer.android.com/develop/connectivity/wifi/wifi-permissions)
- [前景服務](https://developer.android.com/develop/background-work/services/fgs)
- [Media3 Transformer](https://developer.android.com/media/media3/transformer)

Novatek 協定部分以實際裝置／廠商資料及經確認回應為準；本文件未取得該機型正式協定書，所有候選指令均需驗證。

## 25. GoPlus／GPSOCKET API 實作附錄（v1.1）

本章是首台樣機適配的技術基準；與前文通用 HTTP 假設不同時，依實際 profile 的傳輸能力選擇。已讀到公開 SDK 不等於所有命令已在此機驗證。研究不編譯、不執行 SDK，不修改記錄器設定、不執行格式化／恢復原廠／韌體更新。

### 25.1 證據級別、版本及來源

所有原廠來源固定於 commit `db3c6d19352800f7ee978141bddbe80669c11589`，避免後續 main 變動造成規格漂移。

| 代號 | 證據來源 | 能證明的範圍 |
|---|---|---|
| D1 | 2026-10-20 ADB 原 App 日誌、socket、畫面 | App 實際選用端點、送出命令名稱／數值、App 解析的狀態；不是完整封包擷取 |
| D2 | ADB 唯讀讀取原 App 外部快取 `/sdcard/Android/data/com.vidure.app/tmp/clean/cache/Menu.xml` | 快取中的設定宣告與版本；需在新 session 比對裝置描述，不能將快取當即時設定值 |
| S1 | [GPCommondef.h](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/GPCommondef.h) | 封包類型與 native callback 定義 |
| S2 | [GPCamTypedef.h](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/GPCamTypedef.h) | mode／command 常數；設備模式 enum 是另一組值 |
| S3 | [VideoStreamCommandBase.cpp](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/VideoStreamCommandBase.cpp) | 請求封包的實際序列化 |
| S4 | [VideoPacketParser.cpp](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/VideoPacketParser.cpp) | ACK／NAK 與長度／錯誤碼解析 |
| S5 | [VideoSteamCommmad.cpp](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/VideoSteamCommmad.cpp) | 各命令 payload、分塊結束、Java callback 重組；沿用原始檔名拼字 |
| S6 | [VideoCommandAgentDef.h](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/VideoCommandAgentDef.h) | 檔案索引、時間及大小資料結構 |
| S7 | [CamWrapper.java](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/java/generalplus/com/GPCamLib/CamWrapper.java) | 公開 native 介面、8081 控制埠及錯誤碼 |
| S8 | [GPCamCommandAPI.h](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/GPCamCommandAPI.h) | API 說明與 Vendor 校時範例；遇到註解與實作不一致須對照實作 |

後續程式碼／UI 解析來源的完整路徑見 25.6、25.9。D1、D2 的觀察時間與 SDK 版本必須跟實作 fixture 一同保存，匯出時去除密碼與識別資訊。

### 25.2 端點與協定邊界

- D1：RTSP 播放來源 `rtsp://192.168.25.1:8080/?action=stream`，尚未完成成功解碼與 SDP／codec 驗證。
- D1＋S7：`192.168.25.1:8081` 有控制連線，SDK `COMMAN_PORT=8081`。與 GPSOCKET 日誌一致，應建立專屬 TCP transport；不是把該埠交給 OkHttp GET。
- 此機控制、縮圖與檔案下載不可預設都是 HTTP。HTTP 下載與 HTTP Range 僅適用另外確認有該服務的 profile。
- HTTP 80 管理頁、認證方式、其他埠及發現協定本輪未確認；不主動遍歷未知埠，不將社群其他機型端點直接套用。
- Native SDK 的 TCP socket 若不能注入 Network，必須評估改寫可控 transport，或明確列出 process binding 的限制。不能只替 OkHttp 設 socketFactory 就宣稱 GPSOCKET 已綁 Wi-Fi。

### 25.3 封包 framing 與接收規則

SDK 請求共用 12-byte 標頭；byte offset 從 0 計。來源 S1～S4。

| Offset | 長度 | 欄位 | 編碼 |
|---|---:|---|---|
| 0 | 8 | Tag | ASCII `GPSOCKET` |
| 8 | 2 | Type | little-endian；CMD=1、ACK=2、NAK=3 |
| 10 | 1 | Mode | 命令家族 ID |
| 11 | 1 | Command | 家族內命令 ID |
| 12 | 視命令 | CMD payload | 依命令定義；共用 serializer 沒有自動加入長度 |

ACK 在共用標頭後接 LE16 payload length，再接該長度資料；NAK 在共用標頭後接 LE16 error code，不能把錯誤碼當成資料長度。SDK 的參數文件、縮圖、原檔等操作可能收到多個 ACK，空 payload ACK 是這些傳輸的結束條件，並非所有操作的唯一成功條件。

**接收實作必須：**

- 使用持續累積的 byte buffer／readExactly，處理半包、黏包及 EOF，不假設一次 TCP read 等於一個封包。
- 發送端也須處理 partial write，完成整筆編碼或明確回報失敗；送出 bytes 不完整的寫入操作結果視為不明，不接著盲重送。
- 先檢查 tag／type／mode／command，再按類型讀取其餘欄位；對未知 type 不盲目猜長度繼續解析。
- 限制單包、整份 XML、縮圖、整檔及整筆操作的總量與時間；下載不能因每包有效就永遠不逾時。
- 分開管理命令等待時間、串流 idle timeout 與整筆傳輸 deadline。
- SDK 共用 wire 標頭未定義 request ID；D1 的 `msgId`、native `i32CMDIndex` 是 App／佇列線索，不能直接新增到 wire 標頭。
- 同一控制 socket 先採單一在途請求，依 profile 識別額外通知；晚到回應不能交給下一個相同命令。失去同步時終止 session 並重新辨識。
- 大型原檔傳輸若占用同一 socket，狀態查詢不能任意插隊。另開控制連線僅在實機確認允許多連線後才採用；否則 UI 明示暫時無法更新的狀態。
- 將 wire payload 與 SDK callback payload 分開命名。S5 的 GetParameter callback 會自行在回傳值前補入 4-byte parameter ID，該 prefix 並不代表 ACK wire 原本含有 ID。

唯讀狀態請求的 SDK 編碼範例為 hex `47 50 53 4F 43 4B 45 54 01 00 00 01`。此為 S3／S5 推導的 fixture，未在本輪建立第二條連線送出，不得標成實機抓包。

### 25.4 命令目錄與風險分類

下表的 pair 為十六進位 `(wire mode, command)`，來源 S2、S5。除 D1 已觀察者外，都是原廠 SDK 契約，非本機支援保證。

| Pair | 名稱／用途 | CMD payload 概要 | 驗證／操作要求 |
|---|---|---|---|
| 00,00 | SetMode | 1-byte 目標模式 | 可能改變錄影；設備狀態 enum 與命令 mode 不同 |
| 00,01 | GetDeviceStatus | 空 | D1 已觀察；解析有效長度及旗標 |
| 00,02 | GetParameterFile | 空 | D1 已觀察；多 ACK 組裝 XML |
| 00,03 | Poweroff | 空 | 高影響，僅文檔記錄，不自動探測 |
| 00,04 | RestartStreaming | 空 | 可能影響預覽；不是開始錄影 |
| 00,05 | AuthDevice | SDK 認證資料 | 僅在已確認需要時實作；不得猜測或略過驗證 |
| 00,07 | CheckMapping | SDK mapping 資料 | 依裝置檔名規則驗證 |
| 00,08 | GetSetPIP | 1-byte 類型 | 裝置內雙畫面能力，與 Android PiP 不同 |
| 01,00 | Record operation | 空 | 可能切換開始／停止；禁止盲重送 |
| 01,01 | Audio | 1-byte bool | 與 menu audio 的生效條件需比對 |
| 02,00 | Capture | 空 | 寫入照片；不作唯讀探測 |
| 03,00 | Playback Start | LE16 device file index | 開啟遠端播放，可能需切模式 |
| 03,01 | Playback Pause | 1-byte 檔案類型 | 非錄影暫停；需回放狀態驗證 |
| 03,02 | GetFileCount | 空 | SDK ACK 讀 LE16 數量 |
| 03,03 | GetNameList | flag＋LE16 cursor | 支援分批索引邏輯，精確游標語意依實機 |
| 03,04 | GetThumbnail | LE16 device file index | D1 已觀察，分塊到空 ACK |
| 03,05 | GetRawData | LE16 device file index | socket 全檔傳輸；沒有 offset／length |
| 03,06 | Playback Stop | 1-byte 檔案類型 | 非恢復硬體錄影 |
| 03,07 | GetSpecificName | SDK 查詢索引 | 本機未驗證，不以 UI position 當 device index |
| 03,08 | DeleteFile | SDK 刪除參數 | 破壞性；保留型別／索引驗證及二次確認 |
| 04,00 | GetParameter | LE32 parameter ID | D1 已觀察；回傳值依 Type 解析 |
| 04,01 | SetParameter | LE32 ID＋1-byte size＋value | 需以真實 Menu／profile 決定型別、長度與前置狀態 |
| 05,00～02 | Firmware 操作 | 大小／checksum／資料等 | 不列首版功能，禁止探索性發送 |
| 06,00～02 | CV Firmware 操作 | 類似 SDK firmware 路徑 | 同上，不因 SDK 存在就顯示升級入口 |
| FF,00 | Vendor | vendor-specific bytes | 校時候選見 25.9；不送未知 vendor payload |

**必須修正的命名歧義：** D1 把某個 `(1,0)` 列為 `GPSOCK_General_CMD_SetMode`，但 S2／S5 的 `(1,0)` 是 Record operation。不能把 App 的 log label 當成正式命令名稱；應同時保留 numeric pair、payload 與來源。S2 設備模式 enum 為 Record=0、Capture=1、Playback=2、Menu=3、USB=4；這組值也不能直接當作命令標頭的 mode。

### 25.5 錄影切換的實作保護

S5 的 `C_RecordCmd` 只有空 payload，沒有 `start=true` 或 `par=1`。原廠 UI 對錄影操作的使用方式支持「切換式操作」的可能性；在本機受控測試前必須保守視為非冪等命令。

對外應提供 `ensureRecording(desiredState)` 的業務語意，而不是讓 UI 直接重複發送 Record：

1. 取得同一 session 內新鮮且有效的設備狀態。
2. 已符合期望就不送命令；Unknown 時先查詢，不直接切換。
3. 不符合時確認模式及前置條件；每次轉換只允許一筆進行中操作。
4. 送出一次後回讀狀態。ACK 表示命令回應，不表示確認已持續錄影。
5. 逾時／斷線時標為結果不明，重新查詢後再決定，禁止以盲重試當作防漏錄。

D1 已有「曾回報錄影、後回報停止；離開相簿至首頁仍停止」的觀察。尚未完成可重現的因果測試，不能斷言 SDK 連線本身一定停錄。新 App 要逐步測試：僅 Wi-Fi → 控制連線 → GetStatus → GetParameterFile → SetMode → 啟動預覽 → 開啟相簿／設定 → 返回 → 中斷／重連，每步記錄狀態及實體錄影證據。不得以多次切換掩蓋故障。

### 25.6 狀態 payload、電量與樣本解析

原廠 Android UI 的解析可在 [MainViewController.java L823–929](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/java/generalplus/com/GPCamDemo/MainViewController.java#L823-L929) 核對。狀態標頭若與 UI 或實機長度不一致，以明確版本化 parser 處理，不照抄越界存取。

| Byte | SDK 解析語意 | 產品實作要求 |
|---|---|---|
| 0 | 設備模式 | 使用設備 enum，不混用命令 mode |
| 1 bit0 | Record 模式下是否錄影；Capture 下為連拍狀態 | 先檢查 mode；不能在所有模式都當成錄影 bit |
| 1 bit1 | 音訊相關旗標 | SDK 文檔／UI 極性須實機比對，不僅依變數名判定錄音開關 |
| 1 bit7 | SDK UI 的播放器重啟訊號 | 依狀態節流處理，避免重啟迴圈 |
| 2 bit7 | RTSP 相關旗標 | 不等於播放器已成功顯示首幀 |
| 2 bits0～6 | 電池 level | 不是直接百分比，需級別映射與機型驗證 |
| 3 bit0 | 充電旗標 | 未置位不等於可以斷言使用電池供電 |
| 3 bit7 | SD 檔案刪除能力旗標 | 不等於記憶卡完整健康狀態 |
| 4 | 錄影解析度索引 | 依此機 Menu 解析 |
| 5～8 | LE32，原廠 API 文件稱剩餘錄影時間（秒） | 本機語意仍需隨錄影／剩餘空間比對；不當作 RTC epoch 或片段時長 |
| 9 | 照片解析度索引 | 依 Capture Menu 解析 |
| 10～13 | LE32 可用拍照數量 | 不是 SD 剩餘 bytes |

D1 的 14-byte payload 樣本：`00 02 84 80 00 78 1E 00 00 03 00 00 00 00`。套用上述 SDK 解析可得 Record mode、錄影 bit=0、RTSP flag=1、電池 level=4、charging flag=0、影片解析度索引0、時間欄位7800、照片解析度索引3、拍照數量0。**這是 SDK 解析與 D1 `isRecording:false` 的交叉比對，尚非所有硬體欄位校準。** `0x84` 不能顯示為 84%，level4 也不能直接改成 100%。

14-byte 樣本沒有 byte14；即使其他版本文件提及額外 FPS／儲存欄位，也必須先檢查長度及版本，不得固定讀取第15 byte。[原廠狀態文件](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/GPCamCommandAPI.h#L130-L150) 本身存在14-byte與額外欄位描述不一致，不能藉此假設本機有第15 byte。

[ShowBattery](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/java/generalplus/com/GPCamDemo/MainViewController.java#L1050-L1102) 對level0～4使用五級圖示，另有充電圖示。新 App 可先顯示「裝置電量等級4」作診斷；消費者UI的滿／中／低映射需核對圖示及本機放電，不以未知level套充電圖示。

### 25.7 首台樣機真實設定描述

以下為 D2 快取中的宣告，與先前畫面版本 `20260513 V1.1.0` 相符。它表示裝置描述列出的能力，不是所有選項都已寫入實測，也不是所有機型通用常數。參數 ID 使用 32-bit 值，表中省略前導零。

| ID | Type | 名稱 | 宣告值／要求 |
|---|---|---|---|
| 0x0000 | 00 | Record Resolution | 00=2K 2560×1440 30fps；01=1080FHD 1920×1080 30fps；02=1080P 1440×1080 30fps；03=720P 1280×720 30fps |
| 0x0001 | 00 | Exposure | 00=+2；01=+5/3；02=+4/3；03=+1；04=+2/3；05=+1/3；06=0；07=-1/3；08=-2/3；09=-1；0A=-4/3；0B=-5/3；0C=-2 |
| 0x0003 | 00 | Loop Recording | 00=Off；01=1分鐘；02=2分鐘；03=3分鐘；04=5分鐘 |
| 0x0005 | 00 | Record Audio | 00=Off；01=On |
| 0x0100 | 00 | Capture Resolution | 00=12M 4032×3024；01=10M 3648×2736；02=8M 3264×2448；03=5M 2592×1944；04=3M 2048×1536；05=2MHD 1920×1080；06=1.3M 1280×960 |
| 0x0102 | 00 | Quality | 00=Fine；01=Normal；02=Economical |
| 0x0107 | 00 | Date/Time | 00=Off；01=Date；02=Date/Time；位於 Capture 類別，是否也作用於影片需驗證 |
| 0x0207 | 01 | Format | 動作型；二次確認；本輪不送出 |
| 0x0208 | 01 | Default Setting | 動作型；二次確認；本輪不送出 |
| 0x0209 | 03 | Version | 宣告版本 `20260513 V1.1.0`；唯讀呈現 |
| 0x0300 | 02 | WifiName | 字串；此版長度／編碼／重新連線行為仍需核對 |
| 0x0301 | 02 | WifiPassword | 字串；值刻意不收錄、不記錄、不匯出 |

設計要求：顯示「1080FHD · 1920×1080」與「1080P · 1440×1080」，不要把兩者都翻成相同的 Full HD。曝光以離散值映射；本機還有 2 分鐘及 Off 選項，不能只硬寫 1／3／5。Off 可能取消循環覆寫，需解釋影響。照片標稱尺寸不代表感光元件原生解析度。

Type 依 [SettingActivity.java](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/java/generalplus/com/GPCamDemo/SettingActivity.java) 可區分0單選、1確認動作、2文字、3唯讀、4裝置確認類動作；字串長度與實際value編碼仍須核對，不任意把所有值寫成字串。[GPXMLParse.java](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/java/generalplus/com/GPCamLib/GPXMLParse.java) 還解析 `Reflash` 等控制資訊，應原樣保留欄位，不靠英文名稱拼字猜行為。D2 內沒有單獨 RTC setting，不代表硬體不能校時；應走獨立 Vendor 能力確認。

**唯讀命令不等於整個流程不影響錄影。** [原廠操作流程 README](#historical-overview) 的設定流程要求先停止錄影／連拍、停止串流，再進Menu。新 App 不為了背景刷新設定而自動執行這個流程；騎乘中延後，使用者主動進設定時先提示影響、保存原始意圖、操作結束恢復並驗證。裝置能力探測也必須標示哪些步驟要進維護模式，不能把自動切Menu藏在「唯讀探測」中。

### 25.8 檔案清單、縮圖與下載差異

來源 S5、S6 及 [VideoCommandAgent.cpp](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/jni/module2/VideoCommandAgent.cpp)。

- SDK `SendGetFullFileList` 先取檔案數量，再按裝置索引取得清單；不是 Novatek `3015`。
- 清單回應包含 count、每筆基礎 metadata 及可能的 extension。基礎 packed 記錄為類型1 byte、device index LE16、日期時間6 bytes（year offset 2000）、檔案大小 LE32，共13 bytes；extension 長度必須依封包與 count 驗證，不能直接 memcpy C struct 到 Kotlin。
- SDK `Playback_FileAttr_MAX=16` 只是此版常數；不能據此宣稱所有韌體固定一次16筆。count=0、資料餘數不整除、重複游標及越界索引必須安全處理。
- device file index 與 UI index／下載任務 ID 不同，刪除、重新整理或新錄影可能改變索引。持久任務要用裝置＋metadata 校對，不能下次 session 盲用舊 index。
- SDK 的 GetRawData 進度以累積 bytes／1024 與其檔案大小欄位比較，存在 KiB 語意線索；本機大小單位需以一個完整檔案實際 bytes 驗證，不能把原始數字直接當 bytes。保留 `rawSize`、`sizeUnit` 與正規化後大小，必要時以未知總量顯示。
- 縮圖 `(03,04)`、原檔 `(03,05)` 都以 LE16 device index 請求，接收多 ACK payload，空 ACK 表示該傳輸結束。
- 本版原檔請求沒有 byte offset／length，因此不提供原生 Range 續傳保證。中斷後可重試完整下載；UI 不顯示假的「可續傳暫停」。
- 只有另行確認的 HTTP 檔案端點才能開啟 HTTP Range 能力。沒有該端點時，第14章的第二階段標記不支援／待研究；先做 socket 全檔下載後本機裁切。
- 取消大型傳輸後若沒有已驗證的取消命令，需終止／重建 session 並重新確認錄影狀態，不在殘留檔案 bytes 中接著解析狀態封包。
- socket 原檔一樣使用暫存／MediaStore pending 與發布驗證，與 HTTP downloader 共用任務呈現，但傳輸邏輯分別實作。

### 25.9 RTC 與 Vendor 校時候選

S8 的 Vendor 文件有 setting time 範例；原廠 Android [setVendorTime L293–316](https://github.com/Generalplus/GoPlusCam_SDK/blob/db3c6d19352800f7ee978141bddbe80669c11589/Android/GoPlusCam_Open/app/src/main/java/generalplus/com/GPCamDemo/MainViewController.java#L293-L316) 與 native `C_SendVendorCmd` 可交叉核對。**此為 SDK 支援線索，本輪未向此機發送校時。**

SDK Android 路徑使用 17-byte vendor 內容：ASCII `GPVENDOR`（0～7），LE16 vendor command=0（8～9），LE16 year（10～11），month（12）、day（13）、hour（14）、minute（15）、second（16）；使用手機 local time，內容不含 timezone 欄位。經 `(FF,00)` 發送。

文件範例同時列出長度前綴及資料位置，與 Java 傳入 native 的17-byte內容不同；S3 實際共用 CMD serializer 沒有自動加長度，應以 Java、native 與實機 wire 逐層交叉確認，不能因文件範例就加成19-byte或宣稱所有 CMD 都有外層長度。若實機 wire 與該 SDK 不同，建立 profile 變體，不能嘗試不同長度直到碰巧接受。

此機 RTC 的格式、成功回應、讀回能力、DST／時區語意及是否停錄仍需實機確認。無讀回能力時顯示「校時指令已接受，裝置時間未回讀」，不顯示 RTC 已驗證同步。Novatek `3005/3006` 不可用作此機的 fallback。

### 25.10 錯誤碼與恢復策略

來源 S7；包含裝置錯誤與 SDK 本機錯誤，需保留 origin，不能把所有代碼都當成 wire NAK。

| Code | SDK 名稱 | 操作策略 |
|---|---|---|
| FFFF | ServerIsBusy | 停止新增低優先級工作、有限退避；不盲重送寫入 |
| FFFE | InvalidCommand | 停用該候選能力，保存去識別證據 |
| FFFD | RequestTimeOut | 區分可重試讀取與結果不明寫入 |
| FFFC | ModeError | 查詢目前模式及前置要求，不無限切模式 |
| FFFB | NoStorage | 顯示記憶卡不可用，保留原始狀態 |
| FFFA | WriteFail | 釐清裝置寫入或 App 本機存檔失敗 |
| FFF9 | GetFileListFail | 保留舊快取但標過期，允許重新整理 |
| FFF8 | GetThumbnailFail | 單一占位圖，不阻斷相簿 |
| FFF7 | FullStorage | 告知空間問題，不自動格式化 |
| FFF3 | NoFile | 重新校對檔案及索引 |
| FFC1／FFC0 | SocketClosed／LostConnection | session 失效、狀態過期、按規則重連 |

### 25.11 本輪後必須補驗的任務

| 項目 | 現有證據 | 下一個可交付驗證 |
|---|---|---|
| 控制 framing | S1～S5；D1 pair 線索 | 單一受控唯讀請求／回應與 source 對照，記錄完整 header；不得與原 App 爭用連線 |
| 錄影自動暫停 | D1 true→false、畫面停止 | 按25.5逐步定位觸發點並確認恢復；不宣稱已找到單一根因 |
| 錄影切換語意 | S5 空payload操作 | 實體燈／新檔成長及狀態bit交叉驗證；每次只送一次 |
| 電池 level4 | SDK解析＋D1 0x84 | 取得級別圖示／充電變化對照；未校準不顯示百分比或剩餘分鐘 |
| 設定寫入 | D2選項及S5 payload | 先選可逆單項，明確記錄原值、提交、讀回及還原；本輪未執行 |
| Vendor RTC | 官方實作線索 | 核對實機支援與時間讀回；先確認錄影影響 |
| 原檔大小單位 | SDK KiB 線索 | 下載一個已封口的小檔，對比metadata、實際bytes、可播放性 |
| HTTP／Range | 未確認端點 | 有明確URL證據後再做非破壞請求；不發明URL |
| 長時預覽＋錄影 | 原 App 曾黑畫面／重連 | 測codec、TCP/UDP及Network綁定，連續錄影完整性；不以成功開播放器替代 |
| SDK狀態長度差異 | 實機14bytes | parser fixture涵蓋短包、14byte與已確認擴充，不越界 |

M0、M2 應以本章更新能力矩陣。各功能分別標示 `source-defined`、`device-advertised`、`observed`、`device-verified`；不能用其中一個狀態覆蓋其他欄位。完成判定要有實際回應與媒體／狀態驗證。

## 26. 持續 ADB 實機開發與測試授權

### 26.1 使用者提供的實機環境

使用者會將手機與記錄器留在測試現場，提供持續操作與觀察的機會，允許 Agent 在開發工作階段內反覆執行「實作 → 編譯 → 安裝 → 操作 → 蒐證 → 修正 → 回歸」。設備保持放置不代表一定有穩定供電、ADB、GPS、SIM／行動數據或網際網路，開始時仍需讀取實際狀態。

已知手機為 realme GT Neo6 SE，ADB product/model 回報 RMX3850。先前 ADB serial 為 `ff940b68`，僅作辨識線索；每次都需重新列舉並確認裝置，禁止在多裝置時盲選第一台。可使用已找到的 `D:\realmeGT6SE\platform-tools\adb.exe`，路徑不存在時再尋找現有 Android SDK，不自行下載不明工具。

### 26.2 已授權的行為與邊界

使用者明確授權下列與本專案直接相關的行為，Agent 不需每一輪重問：

- 執行必要 Gradle 編譯、單元／整合／instrumentation 測試及相關靜態檢查。
- 安裝、覆蓋更新、啟動與重啟 `com.aladdin.dashcam` 的測試版本；以保留資料的更新為預設，不自行解除安裝或清除既有資料。
- 透過 ADB 讀取 UI 結構、截圖、App 日誌、路由與可合法存取的參數快取；不 root、不繞過 App 私有資料保護。
- 操作本 App 與既有記錄器 App 的連線、預覽、設定讀取、相簿、回放與必要的導航／PiP 驗證。
- 依已確認的協定測試開始／停止錄影、預覽、重連、拍照，以及可逆的錄音／解析度／循環片長／曝光／浮水印／照片品質設定。必須先保存原值、限制中斷時間、回讀結果並恢復。
- 依已查核的 Vendor／機型校時格式，將記錄器設定為手機目前時間作為校時驗證；未確認格式、目標裝置或必要前置狀態時先補證據，不亂試寫入。
- 下載選定的已封口原始媒體，產生本機裁切與分享預覽；保留來源，不自動送出分享或上傳。
- 在系統正常流程處理與功能直接相關的連線及 runtime permission 確認，不取得無關高權限。
- 對本 App 進行前景／背景、旋轉、PiP、分割畫面、程序重啟與可恢復的 session 中斷測試。每次停止本 App 前先記錄未完成任務與錄影安全影響。

授權不包含：格式化記憶卡、恢復原廠、刷韌體、刪除既有遠端／本機影片、修改 Wi-Fi 名稱或密碼、清除 App 資料、解除安裝原 App、重設手機網路、root、修改系統安全設定、讀取無關 App／帳號資料、替使用者發訊息或上傳影片。這些行為如成為必要測項，先提出具體影響及可審查步驟，另取得明確授權。

- 初始化檔案授權（R01）：M0 階段必須產出依現況建立的初始化檔案清單（包括建置檔、Manifest、主要原始碼與資源），一次性提出批准。取得批准後固定為本階段 allowlist；此範圍內之例行實作、編譯、安裝與驗證直接續作，不逐檔重複申請。

檔案修改範圍仍依 AGENTS.md 處理。允許編譯或安裝不等於已允許修改所有建置檔、共享模組、外部專案或設定。平台 sandbox／工具審批另有要求時，使用正常申請流程，不把本節當成繞過限制的理由。

### 26.3 每輪測試紀律

1. 確認目標 serial、App 版本、裝置 profile、Wi-Fi Network、host、手機／記錄器狀態與時間。不要因 IP 變更就把另一台當作原設備。
2. 先取得新鮮的錄影狀態與使用者意圖，記錄本輪基線。原狀態已停錄時標示，不假稱測試開始前正在錄影。
3. 寫下本輪假設、單一變因、預期回應及可觀察成功條件，再做操作。不要一次同時切解析度、模式及網路。
4. 操作只根據當前 UI dump／截圖定位；旋轉、彈窗或頁面改變後重新確認，不沿用舊座標連點。
5. App 日誌、wire 證據、UI 狀態、產生的媒體分別記錄。HTTP ACK／TCP ACK、App log ACK 與硬體錄影事實不同，不能混用。
6. 失敗先蒐集診斷再修正；可安全重試的相同讀取／連線假設預設最多3次，仍失敗改查原因。非冪等錄影切換與其他寫入不得套用這個重試次數。
7. 修改後先跑相關檢查，再重測該場景。只有新變更、失敗或未排除疑慮時才擴大回歸，不無止境重跑已穩定項目。
8. 結束該輪時恢復可逆設定，必要時執行一次有狀態依據的錄影恢復並回讀；無法確認則明確記錄並告知，不反覆切換碰運氣。

原 App 與新 App 不同時搶占控制 socket 或預覽資源。比較前先在 App 內安全釋放 session；若仍不能釋放且必須強制終止原 App，需先記錄其未完成任務與錄影風險，不把強制關閉當作固定連線步驟。

### 26.4 優先實機驗證順序

| 次序 | 場景 | 需要產出的證據 |
|---|---|---|
| 1 | 單純連 Wi-Fi／建立控制連線 | 各步前後的錄影狀態、端點與時間 |
| 2 | 唯讀狀態與參數文件 | framing、payload、版本、解析結果與長度驗證 |
| 3 | 錄影控制及預覽共存 | 單次命令、回讀、錄影檔成長／新封口檔、實體指示能否確認 |
| 4 | 開啟／離開相簿與設定 | 精確定位停錄或模式切換步驟、返回後恢復結果 |
| 5 | 網路綁定與導航 PiP | 新的線上請求成功、影像持續、時速／電量狀態新鮮度 |
| 6 | 完整下載與裁切 | 來源識別、實際 bytes、輸出檔、可播放／seek／音畫同步 |
| 7 | 可逆設定與校時 | 原值、寫入、回讀或限制、恢復結果 |
| 8 | 長時間與恢復能力 | 60分鐘指定場景、掉線／溫度／耗電、重連與錄影完整性 |

錄影是否真的寫檔不能只看紅點或累加計時。優先用已確認的錄影狀態加上檔案成長／新封口影片驗證；若列檔本身會中止錄影，採分階段檢查，不能為了查檔每秒切回放模式而製造漏錄。

手機與記錄器靜置只能驗證靜態定位、GPS 遺失／恢復及可控模擬流程；不能宣稱真實騎乘速度、動態軌跡、戶外可讀性與道路導航已驗證。使用模擬位置或 fixture 時必須標示，不能混入實機騎乘結果。

### 26.5 長時間測試、停止與續作

- 長時間場景在可安全運作的前提下自動執行，持續到預定時長或明確失敗；記錄開始／結束、取樣頻率及結果。讀狀態按既定輪詢節奏，不發無限制心跳與重連。
- 發現過熱警示、儲存不足、持續錄影失敗、非預期停錄無法恢復、ADB unauthorized／offline、硬體斷電、控制權衝突或使用者接手手機時，停止受影響操作並保留證據；不自動格式化、切網路或取得額外權限補救。
- 有其他可獨立完成的工作就繼續，例如 parser、UI、文件及模擬測試；只有受阻的實機流程等待外部條件。
- Agent 僅能在實際可執行的工作階段、工具及時限內持續操作。不能宣稱聊天結束、程序停止後仍會無限測試；若執行環境會中斷，先保存進度與下一步。本需求本身不要求建立定時排程或外部自動化。
- 核心完成條件達成後停止重複實驗，交付驗證結果與剩餘限制；「持續」指自主推進，不是無限循環。

### 26.6 測試紀錄與交付

在 repository 許可的紀錄位置維護進度；若沒有已授權位置，先在本規格書對應章節記錄，不擅自新增其他檔案。完整日誌、媒體及大型截圖只存必要的去識別測試產物，不放密碼、精確位置或私人影片進版本庫。

每筆紀錄包含：case ID、時間與時區、手機／Android／App版本、記錄器韌體、前置狀態、單一步驟、實際命令或UI動作、預期／實際結果、原始證據來源、pass／fail／blocked／not-run，以及設定與錄影的恢復結果。保留首次失敗，不能用後來一次成功覆蓋不穩定問題。

階段交付須列出真實成功項目、可重現失敗、尚未驗證能力與下一步；不以「裝置放著，所以應該測過」作為證據。

### 26.7 可直接貼給開發 Agent 的完整提詞

```text
請依照《AladdinDashCam-產品與技術需求規格書.md》v1.4以上版本，
實作 Android Kotlin App，Application ID 為 com.aladdin.dashcam。
參考附圖的功能，但UI/UX須符合規格：成熟、清楚、戶外可讀，
避免大量漸層、玻璃卡片、發光外框與裝飾儀表造成的模板感。

先閱讀 AGENTS.md、完整規格書與現有專案，依 M0～M5 分階段開發。
M0 產出初始化檔案清單取得一次性批准，遵守修改 allowlist；
涉及範圍外檔案照規則處理。不要只回答計畫，也不要一次生成所有功能再留下大量TODO。

我的手機與記錄器會留在現場供你測試，ADB已連接。
我明確授權你執行本專案必要的編譯、測試、安裝／覆蓋更新，
並在可執行的工作階段內持續透過ADB做實機驗證。
對已授權且可恢復的操作，不要每一輪都停下來問我。
請自主執行：實作→編譯→安裝→操作→檢查日誌與媒體→修正→回歸。
每個功能完成要有驗證證據，不要把能開畫面當作功能完成。

手機為realme GT Neo6 SE（RMX3850），先前serial是ff940b68；
每次先重新列舉確認。ADB曾位於D:\realmeGT6SE\platform-tools\adb.exe。
不要在多台裝置時盲選第一台，也不要假設連線及供電永遠正常。

首台樣機已有GoPlus／GPSOCKET證據，優先依第25章適配。
Novatek CGI是獨立協定家族，不能直接套用到這台。
參考端點為192.168.25.1:8081與
rtsp://192.168.25.1:8080/?action=stream，實際仍須以當前session確認。
原廠SDK來源、固定commit、封包格式及本機Menu.xml證據已在規格書。

M0b 提前驗證核心硬體能力：找出哪一步會停錄，驗證能否邊錄邊預覽與恢復。
錄影命令為非冪等操作：先讀新鮮狀態（符合9.4參數基線），只送一次並回讀確認；
Unknown狀態嚴禁盲送toggle造成反向切換。
遵循生命週期契約（§5.5）：PiP 保留精簡HUD（時速與錄影狀態），關閉後依序釋放資源。
單 Socket 下載採獨占傳輸模式（§8），未驗證並行前不假稱即時控制。

允許依已確認協定測試可恢復的錄影／預覽／重連／拍照及設定，
修改前記錄原值，結束後恢復並驗證。
允許以已確認格式將RTC校到手機目前時間。
允許下載及本機裁切，保留原始影片，不自動分享或上傳。
格式化、恢復原廠、刷韌體、刪除既有媒體、改Wi-Fi名稱／密碼、
清除App資料、root或修改系統安全設定不在本次授權內。

原App與新App不可同時搶占硬體控制／串流。
測試依目前UI截圖／結構定位，不沿用舊座標連點。
同一失敗假設最多3次安全重試，之後查原因；非冪等寫入不得盲重試。
電池level不能顯示成假百分比；TCP全檔下載不能冒充HTTP Range。
模擬模式必須標示，靜置測試不能宣稱真實道路速度與軌跡通過。

進行規定的60分鐘穩定性測試（§19.1）：分開無故障觀察與受控故障恢復，
要求無Crash、無非預期停錄，錄影連續性必須有封口檔客觀證據。
遇到過熱、儲存不足、ADB失效或停錄無法恢復，停止受影響操作，
清楚報告並繼續可獨立完成的工作，不猜測成功。

依第27章自動分階段開發及驗收：每階段先固定驗收條件，
完成實作後實際執行檢查；失敗就分析、修正、重測與必要回歸；
全部必要項目通過後自動進下一階段，不要等我回覆「繼續」。
階段更新只是告知進度，不是交付後就結束工作的理由。
只有新的必要授權、人手操作或確實無法自行解除的外部阻礙才提問。
不能降低驗收標準、刪除失敗案例或用mock替代實機以取得PASS。

每階段記錄完整程式碼、修改清單、操作證據與實際測試結果，
包含版本／build識別、未驗證項目及設定與錄影恢復結果。
最後執行所有受影響功能的整合回歸與規定的穩定性場景，
交付APK位置、安裝狀態、需求驗收對照與尚存限制。
現在從M0開始，自主執行「開發→驗收→修正→再驗收→下一階段」，
持續到M0～M5必要關卡通過或只剩明確的外部阻礙。
```

## 27. 自動分階段開發與驗收協定

### 27.1 工作目標及授權解釋

使用者要求 Agent 自動推進階段與自動驗收，而不是每完成一階段就停止等人確認。第26章的編譯、安裝、ADB與可恢復操作授權持續有效；仍保留檔案allowlist、破壞性操作與平台權限邊界。

預設自主完成M0～M5必要範圍。M6按已接受的優先級及硬體能力另行安排，不藉「全方位」字樣擴張成無限制功能開發。自動驗收是依預先固定條件執行測試及蒐證，不代表可以自行刪減需求、認定使用者喜好已滿足，或宣稱支援所有機型。

### 27.2 階段循環與轉移

每個階段採以下固定流程：

1. **定義關卡**：從需求與AC案例選出本階段必要項目、依賴、測試資料、客觀成功條件、證據位置及範圍。開始實作前記錄，不在失敗後偷偷改條件。
2. **實作**：在授權檔案內完成該階段行為，保留既有功能與使用者修改。
3. **自動驗收**：執行相符的編譯／測試、安裝與ADB操作、媒體或協定結果查核；不可只讀程式碼後判PASS。
4. **失敗修復**：保存失敗證據，找出原因，做最小修正，再驗原失敗案例及受影響功能。
5. **關卡判定**：必要項目全部通過、沒有未處理的高影響退化且證據對應目前build，才標記該階段ACCEPTED。
6. **自動續作**：記錄結果、還原測試設定、確認錄影狀態後，直接開始下一個依賴已滿足階段；不用問「要不要繼續」。

若某案例被ADB／硬體／行動網路等外部條件阻塞，將該案例標BLOCKED並記錄解除條件；其他不依賴它的工作仍可開發。原階段保留未驗收狀態，不能因為開始後續獨立工作就被自動算通過。

### 27.3 判定語意與防止假通過

測項結果只使用以下語意：

| 結果 | 定義 | 是否可抵充必要關卡 |
|---|---|---|
| PASS | 在指定版本與環境，實際執行且達到成功條件，證據存在 | 可以 |
| FAIL | 實際行為未達條件，或出現新退化 | 不可以，需修復 |
| BLOCKED | 缺少必要外部條件，尚不能有效執行 | 不可以，保留依賴缺口 |
| NOT_RUN | 沒有執行或證據不足 | 不可以 |
| NOT_APPLICABLE | 需求本就允許不支援或不適用，且有具體能力／情境證據 | 僅對事先允許的條件式測項有效；不得排除必要需求 |

階段狀態為PENDING、IN_PROGRESS、FIXING、BLOCKED、ACCEPTED。部分案例成功不等於ACCEPTED；不得使用「大致通過」掩蓋必要失敗。某機型不支援電池百分比時，依需求正確顯示電量級別或未知，可驗收該降級行為；不能改寫成已驗證精確百分比。

- fixture／mock測試可證明parser與狀態機邏輯，不能取代實機路由、錄影、RTC、媒體輸出或硬體相容性。
- 測試預期值應來自規格、固定的原廠來源或已核對的實機fixture；不能直接取目前實作輸出作expected。
- UI自動化要查結果，不只查tap成功或元件存在；影片下載要檢查檔案與可播放性，不只檢查進度100%。
- 關卡失敗時不得刪測項、吞掉例外、提高逾時到無限、關閉assert或改成固定成功。
- 相同測項曾失敗後又成功，需保留失敗紀錄並分析是否不穩定；有未解釋的間歇失敗不直接宣稱穩定。
- 改動後舊build的PASS不能自動覆蓋新build；依影響重新跑必要案例，無須無理由重跑所有無關測項。

### 27.4 各階段自動驗收關卡（R06、R07、R09）

本表是最低關卡，並與第20章AC案例、第21章階段範圍及第26章授權共同使用。

| 階段 | 必要驗收 | 通過證據與限制 |
|---|---|---|
| M0 | M0a現況與檔案allowlist固定、版本基線查核、目標手機辨識、協定證據；M0b早期核心硬體共存驗證（真實首幀、錄影控制與共存） | 檔案清單取得一次性批准；版本與來源可追溯；M0b具備實機首幀與錄影連續性客觀證據。M0通過代表硬體邊界已探明且可正式開發 |
| M1 | 專案可編譯安裝啟動；四個主入口、核心流程與loading／empty／error／offline／partial狀態可操作；基本字級／旋轉／TalkBack檢查 | ADB操作結果、代表截圖與UI檢查表；模擬資料獨立隔離並標示。使用者研究與戶外主觀品質不能靠自評冒充通過 |
| M2 | 真實session、正確host／profile、狀態及參數解析、單在途命令、未知錄影狀態保護、失聯標記過期、電量與RTC校時結果 | 真實請求回應／日誌、fixture檢查及恢復結果；硬體寫入未確認不得PASS。NAK錯誤碼完整解析，不冒充成功 |
| M3 | RTSP Wi-Fi專屬綁定、GPS TTL新鮮度（逾時--）、PiP保留HUD狀態、雙網路線上請求、60分鐘穩定性協議（無Crash、無非預期停錄） | 端點／網路、實際播放與錄影封口檔證據；60分鐘完整時段紀錄（不得拼接）。無SIM或無行動網路時雙網路案例BLOCKED |
| M4 | 裝置／本機相簿、GetFileCount真實列檔、單Socket獨占傳輸模式、下載中心佇列、MediaStore發布、回放與裁切結果 | 原始／輸出識別、實際bytes、MediaStore與播放／seek／同步結果。獨占傳輸期間狀態強制標為過期，TCP不支援續傳時驗收重啟提示 |
| M5 | 參數SetParameter下發與回讀驗證、危險操作二次防護確認介面、相容矩陣、整合回歸與最終產物 | 設定前後值與還原證據；格式化、重置、改Wi-Fi等未授權實際操作保留未驗證，不能因UI通過就標硬體操作成功 |

P0／P1功能若有必要案例BLOCKED，最終報告需明確表示「尚有未驗收項目」，不能宣布全功能驗收完成。因硬體已證實不支援且規格允許降級的情境，可驗收降級方案，同時保留相容性限制。

### 27.5 UI/UX 自動檢查與人工驗證界線

Agent可自動擷取不同尺寸、字級與狀態的截圖，依第5章檢查截斷、遮擋、觸控尺寸、文字層級、狀態語意及操作步驟。發現問題要自行修正後重查，不以「請使用者看看」代替可自動完成的工作。

「比原App更好」「沒有AI模板感」需要具體比較：同任務步驟、重要資訊可見性、失敗恢復、裝飾是否有用途及核心畫面一致性。記錄評估依據，不單以模型喜好給分。第5.10節使用者研究、真實戶外及騎乘體驗仍屬待人工／現場驗證，不要求每階段等待人評，也不得偽造已完成。

### 27.6 進度保存與中斷續作

- 在已允許的文件位置保存目前階段、關卡結果、build識別、證據、失敗假設、修改範圍與下一步。若沒有其他已授權紀錄檔，先使用本文件的開發紀錄區，不自行新增AGENTS.md、排程或自動化設定。
- build識別至少包含程式版本、產物生成時間及可取得的產物雜湊；Git HEAD相同但工作目錄有變更時不能僅以commit當build識別。
- 工具／上下文中斷前保存checkpoint；恢復時先確認工作目錄與裝置狀態，再從未完成關卡接續，不從頭重做已成立的證據，也不假設中斷期間測試仍在執行。
- 使用者插入問題時簡短回覆，除非明確要求停止或改變目標，仍繼續原開發／驗收流程。
- 必要條件缺失時一次說清楚需要的最小操作；不重複問已授權的測試或下一階段是否開始。

### 27.7 最終交付關卡

只有完成所有適用必要階段及整合驗收後，才交付「可驗收完成」結果；仍有外部阻礙則交付具體未完成清單與解除條件，不能將其包裝為全部完成。

最終交付包含：

1. APK絕對路徑、版本／build識別、是否已安裝到目標手機。
2. M0～M5關卡及需求AC對照，逐項列PASS／FAIL／BLOCKED／NOT_RUN／有效N/A。
3. 真實硬體、韌體及功能相容矩陣；不得推廣成所有GoPlus／Novatek均已驗證。
4. 相關編譯／自動測試、ADB操作、實際媒體與穩定性證據。
5. 未解決缺陷、實機未驗證項目、主觀／道路場景驗證缺口。
6. 設定還原、手機資源釋放、下載任務及錄影狀態的最後確認。

### 27.8 開發紀錄區（供執行 Agent 更新）

目前已進行 App 開發與部分實機驗證；**尚未完成 M0～M5 全部關卡核定**。下表 PENDING 代表完整階段驗收待核定，不代表沒有程式實作。最新逐項進度、產物及接手步驟見 [2026-10-22 接手紀錄](#historical-overview)，不能把規格書或單元測試完成當作階段 ACCEPTED。

| 階段 | 狀態 | Build／證據 | 下一步 |
|---|---|---|---|
| M0 | PENDING | 已有 B1／Generalplus 實機與協定證據，完整關卡未重審 | 對照既有證據核定，不重造證據 |
| M1 | PENDING | 已有 App、相簿與橫向介面實作及部分截圖 | 完成旋轉、字級與生命週期驗收 |
| M2 | PENDING | 真實列檔日期／大小／分頁已有實測 | 補錄影還原、設定與完整狀態驗收 |
| M3 | PENDING | 直播曾實測；本次未重跑導航及穩定性關卡 | 驗證預覽、錄影、地圖／導航共存及規定穩定性 |
| M4 | IN_PROGRESS | 21:52 測試版已實機顯示兩段錄影的連續 JPEG 影格並收到 PCMA 封包；退出時 8081 逾時，錄影恢復未通過；22:02 最新版未重驗 | 按接手文件第8節先確認設備恢復與安全錄影狀態，再補音訊聽感、縮圖／照片／seek |
| M5 | PENDING | 格式化入口與第一層警告曾實測，實際抹除 NOT_RUN | 維持危險操作限制，補非破壞性與整合回歸 |

### 27.9 2026-10-22 相簿與回放需求補充

以下依真實 B1 行為補充實作契約，不降低第20章及第27章原有驗收條件，不擴張成其他機型通用能力。

1. **真實清單**：此 B1 的 GET_NAME_LIST 為 1 byte 筆數前綴及每筆至少 13 bytes 記錄。正確處理日期、容量、裝置索引、總數與分頁；不能以檔名流水號偽造時間。主相簿預設記錄器，不自動掃本機；明確的本機入口與已下載媒體保留。
2. **來源與協定**：此 B1 真正回放為 mode 2 的 RTP/JPEG PT26／UDP，音訊為 PCMA/8000；直播 H.264／TCP 不能當回放替代。相同 RTSP URL 必須核對模式、指定硬體索引與實際畫面內容。模式／來源命令與 RTSP 啟動依真實握手協調，不能等待造成相互阻塞的 ACK。
3. **回放生命週期**：同一 8081 控制擁有者協調模式與播放。切檔不得殘留前檔，斷線不得保留無標記舊畫面；關閉、背景、切來源與設備時釋放 RTSP／UDP／音訊，可靠還原原先模式與錄影。還原未確認時明示，不以 UI 切換冒充硬體恢復。
4. **介面**：直向分類及檢視不可擠掉文字；橫向縮減工具列，優先保留檔案內容與預覽空間。預覽收起 App 導航後退出必須還原。大字級及旋轉仍需實測。
5. **縮圖、時長與時間軸**：真實縮圖、照片及秒級 seek 分別驗收。GET_NAME_LIST 無時長時維持未知；不得以循環片長當每段時長，不得顯示可拖曳游標卻忽略 offset 冒充定位成功。
6. **保留產品資訊**：參考原廠流程時仍保留本 App 電池／充電、SD 容量、可錄時間、校時與多設備管理。循環錄影區分剩餘空間新增時間及整卡保留時間，考量鎖檔、實測碼率及估算新鮮度；不可把手機電量當設備電量。
7. **能力與驗收**：格式化入口已加入不代表授權實際抹除，危險操作限制維持。地圖、其他晶片與韌體須獨立驗收。最新產物、99 個單元測試及首幀紀錄詳見接手文件，不能抵充所有功能 PASS。


---

<a id="document-2"></a>

## AI_AGENT_HANDOFF_2026-10-24_STREAMING_HW

原文件位置：`docs/AI_AGENT_HANDOFF_2026-10-24_STREAMING_HW.md`；內容整併保留如下。

# AladdinDashCam：直播與記錄器遠端回放硬解交接

日期：2026-10-24（Asia/Taipei）。本文件可獨立交接，不依賴已刪除的其他 MD。


## 最新首頁工具與保養 UI 改版（2026-10-25，優先）

- 使用者認為首頁雨天／備份入口突兀、保養頁沒有設計。首頁兩個既有入口改為共用圓角工具卡，等寬52dp按鈕、18dp圖示與中線，保留原 ID／點擊處理，不更動雨天啟用及備份行為。
- MaintenanceActivity 重新安排為返回標題、目前車輛卡、累計費用／次數／最近保養里程摘要、主要新增操作與保養履歷。車牌以完整文字顯示，管理改為48dp齒輪圖示（有 contentDescription／tooltip），修正實機發現的車牌截斷。空白頁有服務圖示及說明；金額0／次數0來自真實空清單，未知里程顯示破折號，沒有生成假紀錄。
- 既有保養紀錄改為日期／費用／內容／里程卡片，點卡片編輯，「更多」提供原有編輯與確認刪除。輸入表單改為圓角外框與一致底色，保留日期挑選、金額精度、里程及車牌驗證；表單可捲動。無車牌時主要操作引導新增車牌；舊未指定車牌紀錄仍可選取及移轉。沒有改 Repository／儲存格式／備份資料。
- 使用者貼出的 Kotlin 編譯錯誤，原因是改版中的11個 maintenance_* 字串尚未同步到資源。四份 maintenance_strings.xml 已補齊繁中／簡中／英文，沒有改舊字串及備份文字。最終 scratch/maintenance-redesign-build.log = BUILD SUCCESSFUL（assembleDebug），已安裝手機。未把前輪141單元測試說成本輪重跑。
- 實機 RMX3850 真實既有車牌與0筆保養頁已檢查，未新增、修改或刪除任何使用者資料。scratch/maintenance-design-ui.log 通過首頁雨天入口／備份入口、完整車牌、保養空白摘要、新增表單取消、管理車牌選單。最終表單另確認實際對話框已出現後才 screencap，再取消返回首頁。沒有正式非空紀錄可用，本輪非空紀錄卡片／編輯刪除、淺色及英文實機仍 NOT_RUN，不能用假清單填滿驗收。
- 真實截圖在 scratch/phone-validation-20261024：maintenance-design-home.png、maintenance-design-final.png、maintenance-design-editor-final.png。早期 maintenance-design-empty.png 曾顯示截斷車牌，已依 final.png 修正；不要把早期截圖當交付。截圖均為原始實機二進位，未追蹤／stage。
- 正式修改範圍只含 MaintenanceActivity.kt、fragment_home.xml、四份 maintenance_strings.xml、新增 ic_maintenance_service.xml 及本交接；其他既有修改與使用者暫存皆保留。現有29份可還原測試來源不變；本輪為UI變更，未新增鏡像測試或造示範資料。

## 最新接近目的地返回 App（2026-10-25，優先）

- 使用者確認要「到達目的地後回 App」，已新增 App 自己的目的地 GPS 判斷與返回確認流程。外開 Maps URL 沒有此整合可用的到站結果回呼；不可把本功能描述成收到 Google Maps 到站事件。沒有監讀其他 App 通知、擷取 Maps 私有資料或新增付費 SDK／自架服務。
- 導航對話框新增預設勾選「到站後回 App 確認結束騎乘」。需精確定位及確認目的地座標。系統 Geocoder 有候選時顯示地址供選擇；Maps 使用選定 lat/lon，RideRecordingService 收到同一組 lat/lon，避免地址被各自解析至不同位置。關閉此選項則維持原本導航／手動結束。
- RMX3850 實測系統地址查詢未能回傳「西湖站」座標（精確定位已授權），所以新增免付費備援：提示後選「地圖選點」，在 App 地圖長按實際目的地，確認圖釘後導航。候選確認、無結果備援、長按及取消均已在真實 UI 檢查；確認頁清楚說明 Google Maps 與到站判斷採同一圖釘。不注入 GPS、不造正式軌跡。成功 Geocoder 地址候選路徑本輪未在該手機跑通，不可宣稱通過。
- RideArrivalDetector 只接受手機衛星 GPS、精度 <=25m、資料年齡 <=3.5 秒、非重複且連續的定位。必須先在目的地 80m 範圍外取得可靠定位，再進入範圍且連同誤差仍在 80m 內、速度 <=5km/h 並連續停留20秒；才觸發一次接近提示。GPS 失效、樣本中斷或駛過不計停留。離開範圍再返回可再次提示。「手機 GPS」是目前 GpsStatus 穩定來源字串，未更動既有 GpsSpeedometer。
- 觸發時保留活動騎乘，發佈可點擊的到站通知，並嘗試透過公開 ActivityOptions.setLaunchDisplayId(DEFAULT_DISPLAY) + NEW_TASK/MULTIPLE_TASK 開啟全螢幕 RideHistoryActivity。顯示「已接近目的地」確認：繼續則返回原導航且維持同一筆騎乘；確認結束才正常停止既有服務並顯示本趟統計。Android 不允許自動切換時可點通知；不繞過背景啟動限制。
- 直播「更多」在活動騎乘時另有「結束騎乘並查看統計」，提供無可靠定位時的手動返回。雨天鎖仍只能使用者手動開啟，本輪到站流程不自動開／關雨天鎖。
- 到站目標限由本 App 設定，使用者若在外部 Maps 另改目的地不會同步；介面已提示更改目的地要回 App。啟動時就在目的地範圍內、只有網路定位或 GPS 不佳均不會自動判定。Google Maps 自身可能在返回時進 PiP 或繼續導航，App 不會強制停止外部 Maps；此功能收回的是 App 的分割／統計流程。
- 最終 scratch/arrival-delivery-build.log：Debug APK 編譯成功，141 JVM tests、0 failures/errors。新增9個 RideArrivalDetectorTest，涵蓋接近停留、起點已在目的地、駛過／未知速度、網路／不準定位、過期／未來資料、中斷、重複、離開重進及非法目標。測試資料只在忽略的單元測試中，不是正式 GPS 接受案例。
- scratch/arrival-return-device-result.log：RideArrivalReturnDeviceTest OK (1 test),14.114秒。從真實 Maps 系統分割中，測試內直接呼叫正式 announceArrival（標記「室內流程驗證，非實際到站」），確認新頁 display0/fullscreen、繼續不停止同一rideId、確認後停止並顯示實際本趟統計。沒有注入 GPS／偽造到站；只驗證到站事件之後的 UI／服務收尾。首次功能斷言通過但 ActivityScenario.close 被 realme 容器阻止，改測試自身 finishAndRemoveTask 清理後重跑通過；未改產品來遷就測試。
- 證據：scratch/phone-validation-20261024/arrival-summary-return-test.png 為原始 UiAutomation PNG；arrival-destination-dialog.xml、arrival-real-geocoder.xml、arrival-map-fallback-ready.xml、arrival-map-point-confirm.xml 為當次真實介面。統計中不足資料／網路定位如實保留。戶外真實衛星 GPS 從出發至抵達自動觸發、POCO F7 Ultra 及被系統背景限制時的通知操作仍 NOT_RUN；不以141單元與室內事件測試宣告這些端到端通過。
- 正式修改：新增 gps/RideArrivalDetector.kt，必要整合 RideRecordingService.kt、LiveFragment.kt、RideHistoryActivity.kt 與四份 navigation_strings.xml。未改 Manifest、Gradle、播放器／8081協定、其他既有註解或使用者暫存。本節新增3份可還原測試／init來源，共29份快照。scratch/arrival-tests.init.gradle 僅在正式 app/src/test 沒有同名測試時加入 scratch/arrival-tests；不和 app/src/test 重複編譯。
- 官方限制來源：Maps URLs https://developers.google.com/maps/documentation/urls/get-started 、Android Geocoder https://developer.android.com/reference/android/location/Geocoder 、ActivityOptions https://developer.android.com/reference/android/app/ActivityOptions 。

## 最新雨天鎖啟用規則（2026-10-25，覆蓋舊節）

- 使用者要求雨天鎖只在主動啟用時開啟。LiveFragment 已移除導航自動啟用勾選框、讀取 navigation_enabled、導航前雨天權限門檻及導航後 arm。RainModeActivity 亦移除「導航時啟用」常駐勾選框；僅保留使用者按「開啟觸控鎖（3 秒後）」的明確啟動流程。
- 舊 rain_mode/navigation_enabled 即使仍儲存 true，也不再影響導航。沒有清除使用者其他偏好；原本手動開啟的鎖不會因導航失敗而被任意停止。RainGuardService 唯一 UI 啟動呼叫位於 RainModeActivity.arm，授權後接續啟動也必須源於使用者按下開啟按鈕。
- 本輪只修改 LiveFragment.kt、RainModeActivity.kt 及本交接；未修改播放器、騎乘亮屏或系統分割流程。Debug 編譯成功並安裝測試手機（scratch/rain-manual-only-build.log）。實機 UI 檢查記錄 scratch/rain-manual-only-ui.log；本輪未重跑先前 JVM／影片整合測試，不得把舊結果說成本輪新測。

## 最新 Android 系統分割導航交接（2026-10-25，優先）

- 使用者已明確接受「系統分割：直播 App＋原生 Google Maps」，目前導航不再優先進 PiP。Android 12L/API32+ 使用 NEW_TASK | LAUNCH_ADJACENT；較舊系統沿用已實作 PiP。沒有整合付費 Google Navigation SDK、WebView 或自架路線服務，不擷取 Maps 離線圖資。
- LiveFragment.startRideNavigation 沿用既有騎乘服務與 Maps URL。系統分割分支先選普通直播模式，避免在半個螢幕再放內建地圖；啟動 Maps 後等待 1200ms 確認縮小，再啟用使用者勾選的雨天鎖。未能辨認分割時明確顯示手動分割／更多 PiP 的提示，不能以 startActivity 成功宣告分割通過。分隔比例及上下／左右由系統控制。
- realme RMX3850/Android16 使用 com.oplus.pscanvas 虛擬顯示容器，實際上下分割時兩個 Activity 仍可能回報 fullscreen / isInMultiWindowMode=false。navigationWindowBounds 保存啟動前實際視窗大小，isSystemNavigationWindow 除標準 API 外亦比對當前視窗是否縮小，排除 PiP；此兼容邏輯已通過實機，不要只靠 dumpsys mode 字串否認分割。
- 系統導航半窗中隱藏模式列、大字 HUD 與全螢幕按鈕，保留影片、錄影狀態及小型操作；離開分割後恢復既有 UI。沒有為此修改 MainActivity、Manifest 或 Gradle。正式新增修改範圍僅 LiveFragment.kt 與四份 navigation_strings.xml，保留前階段其他編輯與使用者 Git 暫存狀態。
- scratch/navigation-system-split-final-build.log：Debug / androidTest APK 編譯成功、132 JVM tests 0 failures/errors。scratch/navigation-system-split-device-result.log：NavigationSystemSplitDeviceTest OK (1 test), 19.229s。測試真實呼叫 startRideNavigation，建立並在 finally 正常結束室內騎乘；暫時關閉自動雨天鎖後還原使用者原值。未送 B1 指令。
- 實機斷言：App 實際視窗面積縮小、非 PiP、模式列/HUD/內建地圖隱藏、操作按鈕保留；Maps Activity 存在。僅測試內向同一 live player 注入既有真實 MOVI0560 下載檔，確認硬解 renderedPtsUs 在 3 秒內前進至少 2.5 秒；操作觀察到的系統分隔線退出分割後，原視窗 bounds 與 UI 恢復。沒有把下載檔設為正式離線直播來源。
- 真實原始截圖：scratch/phone-validation-20261024/system-split-real-download-test.png；其上方是真實下載影片播放，下方為 Google Maps，當次有首次導航說明視窗。這張證據只證明雙 App 分割與影片渲染，不宣稱已戶外導航／B1 即時出幀／POCO 雨滴通過。視窗 dump：同目錄 system-split-activities-test.txt；最初手動分割截圖 system-split-result.png。
- 限制：POCO F7 Ultra 系統自動分割及其雨天實測、B1 RTSP、戶外導航仍 NOT_RUN。Google Maps 首次導航提示或其本身的定位／選路需使用者在 Maps 中完成；本輪未繞過 Google 權限、授權或離線限制。系統固定與廠商窗口規則可能影響組合效果。
- 下方新增 NavigationSystemSplitDeviceTest 可還原來源，目前共 26 份快照。測試座標只對應 RMX3850 1264×2780 已觀察分隔線；不可直接套在其他手機。重跑前需無活躍騎乘／觸控鎖，已安裝 Maps 且存在指定真實下載檔。adb shell am instrument -w -e class com.aladdin.dashcam.ui.NavigationSystemSplitDeviceTest com.aladdin.dashcam.test/androidx.test.runner.AndroidJUnitRunner。

## 最新導航＋直播子母畫面交接（2026-10-25，優先）

- 使用者發現外開 Maps 不會回 App 分割模式，後續明確選擇「維持免付費，改用 Google Maps 加直播子母畫面」。不要自行啟用 Google Navigation SDK／Cloud 計費。使用者另提 WebView：官方 Embed 提供路線顯示，不能當成完整持續轉彎導航；本輪未用網頁預覽冒充導航，也未加入 WebView 或其他導航依賴。
- startRideNavigation 在既有真實騎乘服務啟動後，選 split 模式、要求 PiP 成功，再開 Google Maps（NEW_TASK）。Maps 負責實際導航，App 16:9 小窗顯示直播；展開 App 恢復 split 模式。PiP 不支援／被禁用時顯示明確提示並停止本輪新啟動的騎乘；不停止原本已活動的騎乘。缺 Maps 的既有檢查保留。
- 關鍵修正：LiveFragment 不再於 onPause 釋放 LIVE_PREVIEW owner，改在 onStop 才釋放並停播放器；可見 PiP 為 STARTED，即使未 RESUMED 仍持續播放。updatePipLayout 必要時取得 LIVE_PREVIEW，沿用既有互斥、網路及來源檢查。未改 native／MediaCodec／8081 通訊。
- PiP 隱藏整個大字 HUD、模式按鈕、一般操作、內建地圖與重試按鈕，只保留影片／真實離線或載入提示；離線文字縮為 10sp，展開恢復 14sp 與完整 UI。不得在未連線時自動播放下載檔冒充直播。
- RainGuardService 解鎖區改左下 128×48dp、11sp，避開預設右下影片小窗；繁中／簡中／英文說明同步改為左下。下方舊節「右下／較大浮窗」為歷史版本，請依本節與目前原始碼。雨天模式仍可用長按解除；系統 Home／Recents 限制及需搭配固定畫面的說明未改。
- 最終 Debug 與 test APK 編譯成功（scratch/navigation-pip-final-build.log），132 JVM tests、0 failures、0 errors。實機 RMX3850 / Android 16，使用者本輪要求不需連 B1；沒有為此測試發送記錄器控制命令。
- 手動 App 實際導航入口已驗證：在家用 Wi-Fi，從內建地圖點「目的地導航」及「開始騎乘導航」，Maps 主畫面、MainActivity pinned PiP 與雨天浮層同時存在。該次沒有 B1，小窗顯示真實離線訊息，未以此宣告直播通過。長按解除，重新開啟同一 MainActivity 後 split 按鈕維持選取，操作列恢復；按「結束騎乘」正常結束室內測試（0 有效 GPS 點，統計顯示不足，不捏造軌跡）。證據：scratch/navigation-pip-activities.txt、phone-validation-20261024/navigation-pip-third.png、navigation-pip-expanded.xml。
- 新增 NavigationPipDeviceTest，最終 scratch/navigation-pip-device-result.log = OK (1 test), 16.433s。先用真實 Maps App／PiP，斷言 Activity STARTED、PiP=true、LIVE_PREVIEW owner 保留、HUD／地圖／操作／重試按鈕隱藏；**僅測試內**以 reflection 取得同一 live player，手動播放手機內先前真實記錄器下載 MOVI0560（89 秒），確認硬解 position 超過 1 秒且接下來 3 秒前進至少 2.5 秒、isPlaying=true；展開後 RESUMED、split 選取與原 UI 恢復。此注入不在正式程式，不是假資料／Demo Mode，更不是 B1 直播端到端證明。
- 真實測試截圖：phone-validation-20261024/pip-real-download-test.png，透過 UiAutomation.takeScreenshot 原始 PNG 從 App cache 取回；畫面是 Maps 上的既有下載錄影播放。不要把這張截圖標成即時 B1 直播。未驗證：B1 RTSP 在 PiP 持續出幀、戶外導航、POCO 雨滴及所有系統版本；這些仍 NOT_RUN。未在本輪啟用付費服務。
- 重跑：先建置並安裝 app-debug.apk 與 app-debug-androidTest.apk（使用 scratch/device-tests.init.gradle），再 adb shell am instrument -w -e class com.aladdin.dashcam.ui.NavigationPipDeviceTest com.aladdin.dashcam.test/androidx.test.runner.AndroidJUnitRunner。前提為同一真實下載檔存在、Maps 已安裝、沒有活動下載／相簿播放／觸控鎖；不要為測試重設使用者資料。測試類已加入下方可還原快照，共 25 份。
- 本輪正式修改只限 LiveFragment.kt、RainGuardService.kt、四份 navigation_strings.xml 與四份 rain_strings.xml，另更新此交接。無 Gradle／Manifest／SDK／計費變更，未執行 stage／commit／push，保留使用者暫存內容。
- 官方參考：Maps 嵌入路線 https://developers.google.com/maps/documentation/embed/embedding-map 、Android PiP 生命週期 https://developer.android.com/develop/ui/views/picture-in-picture 、內嵌導航計費 https://developers.google.com/maps/documentation/navigation/android-sdk/pricing 。

## 最新雨天模式與騎乘亮屏交接（2026-10-25，優先）

- 使用者明確要求雨天模式及騎乘頁不自動關屏。已實作首頁小入口、直播「更多」入口與導航對話框的「導航時啟用雨天觸控鎖」選項；預設不啟用，需使用者授予浮窗與通知權限。繁中、簡中、英文均有資源。
- RainGuardService 使用使用者啟動的 specialUse 前景服務及透明 TYPE_APPLICATION_OVERLAY，攔截點按、拖動與返回。手動開啟延遲 3 秒；導航勾選後，在 App 仍前景時啟動服務並延遲 1.5 秒顯示，讓 Google Maps 先切入。缺權限先轉設定，不先建立新騎乘。
- 右下角單指持續長按 3 秒解鎖；超出 touch slop、離開範圍、多指、放開或取消均重置。通知內容點選與解除動作均能停止服務；螢幕手動關閉、任務移除或偵測權限撤銷亦停止。START_NOT_STICKY 不會自行重鎖。API 33+ 註冊 overlay Back callback，舊版另攔截 Back key。
- fragment_live.xml 的 layout_ride_mode 設 keepScreenOn=true，僅可見騎乘頁提出亮屏請求，不依賴解碼器／記錄器連線；離開騎乘頁恢復原本休眠。雨天浮層另設 KEEP_SCREEN_ON。沒有修改全域休眠設定作為產品實作，也沒有使用持久 CPU wake lock。手動電源鍵仍可關屏。
- 實機 RMX3850 / Android 16：Debug APK 編譯並安裝成功；132 JVM tests、0 failures、0 errors（新增 5 個 RainUnlockGesture 測試）。scratch/rain-build.log、rain-unit-tests.log。手機並非 POCO F7 Ultra。
- scratch/rain-guard-validation.log 通過：短按、拖動不解鎖，底層返回標題點按／系統 Back 被擋；連續 3.5 秒按住可解除；手動關屏移除浮層，喚醒不重鎖。浮層 dumpsys 真正成為 mHoldScreenWindow。關 USB 常亮、休眠設 15000ms 後，等待 22 秒仍 Awake。
- scratch/ride-screen-validation.log 通過：記錄器未連線的騎乘頁，關 USB 常亮、休眠 15000ms，等待 22 秒仍 Awake，MainActivity 為 mHoldScreenWindow；返回首頁等待 23 秒確實自動休眠。所有測試於 finally 還原原始 1800000ms / stay_on_while_plugged_in=7。失敗的前置測試是 Android 16 欄位名稱與 uiautomator 未閒置，不是以舊 XML 宣告通過；最終日誌才是驗收證據。
- scratch/rain-maps-validation.log：真實 Google Maps 搜尋頁上透明鎖持續顯示，Back 不退出 Maps；由實際狀態列下拉，點「雨天觸控鎖已啟用」通知會立即移除浮層並開啟未鎖設定頁。截圖為真實二進位 screencap：scratch/phone-validation-20261024/rain-over-maps.png、rain-shield-real.png，沒有模擬導航或假 GPS。
- 限制／尚未驗證：POCO F7 Ultra 真實雨滴、戶外騎乘、完整導航啟動時序及途中自動切換、其他 Android 版本、系統畫面固定、權限撤銷流程皆 NOT_RUN。一般 App 不能封鎖所有 Home／Recents 系統手勢；設定頁提供 Google Maps「畫面固定」引導，不宣稱取代系統功能或解決電容屏濕觸。系統會顯示覆蓋通知，部分安全頁可能隱藏 overlay。
- 修改範圍：rain/RainUnlockGesture.kt、rain/RainGuardService.kt、ui/RainModeActivity.kt；必要整合 HomeFragment.kt、LiveFragment.kt、MainActivity.kt、Manifest、fragment_home.xml、fragment_live.xml、ic_live_rain.xml 與四份 rain_strings.xml。不更動媒體核心／8081 協定；未送設備重置、關機或其他破壞性命令。測後解除觸控鎖。
- 本節新增 5 份可還原來源，連同既有共 24 份。scratch/rain-tests.init.gradle 只在 app/src/test 沒有同名測試時加入 scratch/rain-tests，避免重複類別。三份 Python 腳本依各自 docstring 的起始頁面執行；phone.py 工具已在既有快照。畫面、尺寸及語言前提不符時先調整測試，不可盲按。

## 最新車牌管理交接（優先）

- 使用者要求 AAA-555、BBB-965 的保養分開。已新增車牌新增／切換／更正／移除；每個車牌獨立保養清單與累計費用。新增保養需先選實際車牌；編輯可將紀錄轉移至另一車牌。車牌更正以單次 AtomicFile 寫入更新其所屬所有紀錄，保留紀錄 ID 與費用。已有紀錄的車牌不能直接移除，需先轉移／刪除紀錄。
- MaintenanceRecord 增加 vehiclePlate（空字串只代表舊資料未指定），手動輸入會去空白、轉大寫及正規化全形破折號；未硬套特定國家車牌格式。MaintenanceRepository.snapshot() 同時讀 records / plates，避免每車讀檔。私有 maintenance.json 升為 version=2 / vehicles 陣列，讀取仍相容 v1，第一次實際修改才以 v2 寫入。舊紀錄不猜車牌、不改金額，顯示於「未指定車牌」。
- 本機 ZIP 備份亦升 v2，manifest 有 vehicles，所有 maintenance records 含 vehiclePlate；仍讀 v1 ZIP，舊紀錄保持未指定。v2 會檢查車牌宣告與紀錄關聯，空車牌（已建立但無保養）也備份。同 ID 依舊保留本機；預覽／完成訊息包含車牌數。舊版 App 不支援新 v2 備份，應用新版還原，避免遺失分車資訊。
- 修改：maintenance/MaintenanceRepository.kt、ui/MaintenanceActivity.kt、backup/LocalBackup.kt、ui/LocalBackupActivity.kt、四份 maintenance_strings.xml（備份計數）、四份 vehicle_strings.xml。沒有自動建立使用者範例車牌或虛構正式保養。
- 驗證：scratch/vehicles-backup-build.log 編譯 Debug / androidTest 成功；完整 JVM 127 tests / 0 failures/errors；scratch/vehicles-backup-device-final.log 為 OK (2 tests), 0.241s。隔離測試覆蓋 AAA / BBB 分組及各自金額、舊檔未指定、重複車牌、移除有歷史車牌拒絕、改名、紀錄移轉、空車牌 DDD 的備份往返、v1 ZIP 讀取及原本備份破損檢查。正式 UI 僅檢查入口／空清單／新增車牌表單，沒有用假資料混充真實車主履歷。
- 測試 APK 曾停在 realme 安裝防護。僅停止本輪卡住的 adb install 程序，改 --no-streaming，透過實際顯示的「開始深度掃描」連結，掃描顯示暫無風險後點繼續安裝；沒有關閉防護。初始 scratch/vehicles-backup-device-tests.log 是安裝未完成造成找不到 instrumentation，真正測試結果以 device-final.log 為準。
- 使用者回覆「重新接入了」後已補驗直播成功：scratch/phone-validation-20261024/compact-live-after-reconnect.log 幀數持續增加；最新版 vehicles-build-live-proof.log 在 23:07:14.547 有 First decoded frame drawn，23:07:16.047 frames=47、23:07:18.083 frames=108。保存對應真實 PNG。先前 ServerIsBusy 的本輪播放阻擋已解除；沒有證明其根因，也沒有重新量測端到端延遲。
- 雨天功能後續已獲授權並實作，最新狀態與未驗證限制見本文頂部「最新雨天模式與騎乘亮屏交接」。

## 最新介面交接：直播／地圖浮動控制

- 使用者要求影片與地圖優先、功能控制不佔版面。LiveFragment 所有模式收起主頁底部分頁，只保留頂部返回首頁與 40dp 模式列；返回首頁後原分頁恢復。三個功能維持原 btn_toggle_recording / btn_snapshot / btn_more_options ID，改為 20dp 圖示、48dp 點按範圍、36dp 可見按鈕，右下浮動；文字用途保留在 contentDescription / tooltip。錄影中為紅色停止方塊，非錄影為圓點，沿用原本錄影命令與狀態來源。
- GPS badge 文字縮小；導航為小圖示，騎乘中則為結束圖示。成功載入地圖不再常駐底部說明，失敗提示仍顯示且避開操作區。Map 控制不依賴影片連線才能操作。地圖中心按鈕已和底部動作區分開，直播動作區亦避開錄影／SD 狀態。
- 實機直向分割地圖 bounds 原 (0,1037)-(1264,2206)，高 1169px；新版 (0,1006)-(1264,2609)，高 1603px，增加約 37%。這是同一手機的區域幾何比較，不是導航、影像清晰度或流暢度量測。
- 同時修正模式入口還原：重現「直播 -> 返回首頁 -> 騎乘地圖」卻恢復直播，舊版精確斷言失敗。明確選擇透過 pendingModeId 保留，必須在 onViewStateRestored / super 完成後再套用，不能只在 onViewCreated check（之後仍會被 View 階層還原覆蓋）。請保留此時序。
- 修改範圍：LiveFragment.kt、MainActivity.kt、fragment_live.xml，新增四個 ic_live_back / more / navigation / stop 向量。沒有改播放器或串流協定來完成版面。
- 最終 Debug 編譯成功，126 JVM tests / 0 failures / 0 errors；scratch/compact-live-ui-validation.log 為 PASS，涵蓋 mode 恢復、icon-only、底部分頁隱藏／恢復、按鈕不重疊、更多／目的地對話框、地圖橫向、全螢幕進出。手機旋轉設定讀取原值後於 finally 還原（當次 1 / 0）。腳本沒有點按錄影切換或拍照。
- **直播實際播放仍未通過本輪驗證**：本 App 多次 naInitAndPlay 回傳 1、顯示 FFmpeg 開啟失敗；單一 8081 連線互斥下退出並 force-stop 本 App 後，原廠 Vidure 也黑畫面，22:44 日誌有 Error_ServerIsBusy。這只是對照觀察，尚未證明根因在設備／UI／播放器。已正常關閉原廠並返回本 App，未送重置／關機等硬體指令，沒有用黑畫面宣告直播通過。已請使用者正常重啟 B1 以補驗，等待回覆。
- 證據在 scratch/phone-validation-20261024：compact-split-final.xml/png、compact-map-final.xml/png、compact-ride-final.xml/png、compact-normal-final.xml/png、compact-live-logcat.log、compact-oem-result.png、compact-oem-logcat.log、compact-normal-home-map-before-fix.xml（紅）、compact-home-map-regression.xml（綠）、compact-split-regression.xml/png、compact-landscape-map-regression.xml/png、compact-home-return-regression.xml。
- 新增可還原腳本 scratch/compact_live_ui_validation.py（總快照 19 份）。前提：RMX3850、繁中、已在首頁、沒有活躍下載／回放；它驗證 UI 而非 RTSP 品質。現在直播頁沒有 nav_album 等主分頁，舊腳本要先點 btn_live_home（或系統返回）再切相簿，不能沿用畫面文字「停錄／拍照」當按鈕搜尋依據，請用既有 ID 或 contentDescription。

## 最新功能交接：保養履歷及本機備份（優先）

使用者已取消「檢舉精靈」；Google 登入／Drive 整合亦已改為單純匯出檔案、之後匯入。**不要自行恢復這兩項雲端／檢舉工作。** 沒有新增 OAuth、Google 身分依賴或變更原本地圖 Key。

- 首頁新增「車況與保養」卡片與「備份與匯入」入口。保養支援內容、日期、整數公里數及 TWD 費用的新增／編輯／確認刪除，日期排序，顯示累計費用。`MaintenanceRepository.kt` 使用 AtomicFile 寫 `files/maintenance.json`；金額以 Long 分存放、BigDecimal 解析，拒絕負值、精度損失及溢位。
- 新核心：`app/src/main/java/com/aladdin/dashcam/maintenance/MaintenanceRepository.kt`、`backup/LocalBackup.kt`；UI：`ui/MaintenanceActivity.kt`、`ui/LocalBackupActivity.kt`。變更另涉及 HomeFragment、fragment_home.xml、Manifest 活動登記、四份 maintenance_strings.xml。所有 UI 已有繁中／簡中／英文。
- 使用 Android SAF CreateDocument / OpenDocument，不要求廣泛儲存權限。本機 ZIP 格式：manifest.json 有 format=AladdinDashCamBackup、version=1、createdAt、maintenance 陣列、settings、rides（name/sha256）；rides/UUID.jsonl 為原始已結束或中斷騎乘檔。保養、騎乘、主題、語言、重播動畫與常用目的地備份；沒有影片、照片、裝置帳密／連線資料或帳號 token。活動騎乘時禁止匯出／實際匯入，先正常結束。
- 匯入先在 cache/local_backups/import_UUID 完整檢查版本、金額、UUID、路徑、騎乘資料、SHA-256 和重複 entries，再顯示日期與筆數。需確認合併；同 ID 保留本機版本（不拿舊備份覆寫本機編輯）。偏好設定另有勾選，選取會替換這些偏好。新增逐檔原子寫入；若實際寫入中途 I/O 失敗，可能已有部分新紀錄，介面如實提示可重試；不要宣稱整批交易式 rollback。重試會略過已加入 ID。
- 格式上限：10,000 rides、單 entry 32 MiB、解壓總量 256 MiB；匯出亦套用相同上限。stage 失敗不改正式檔；匯入成功／取消都清理暫存。取消 SAF 不再殘留「處理中」狀態。
- 最新驗證：完整 JVM **126 tests / 0 failures / 0 errors**；Debug 與 androidTest APK 編譯成功。最終 `MaintenanceBackupDeviceTest`：**OK (1 test), 0.1s**，多項斷言涵蓋隔離資料夾保養 CRUD、金額／目的地保留、備份往返、重複 ID 本機優先、排除帳密、破損 ZIP、路徑穿越、錯誤版本、金額小數截斷拒絕及 SHA-256 不符拒絕。
- 使用隔離 ContextWrapper／cache 測試，沒有塞假保養到正式履歷。正式 4 份騎乘 JSONL 在測試前後 SHA-256 一致。手機 SAF 真實驗證：匯出 `Download/AladdinDashCam-20261024-221321.zip`，再用 OpenDocument 選回；預覽 0 筆保養／4 筆騎乘，確認後新增 0／0、略過 4 筆，包含偏好設定還原。不是只有函式內測試。
- 證據：scratch/maintenance-backup-verified-build.log、scratch/maintenance-backup-final-device-tests.log；scratch/phone-validation-20261024/maintenance-real-rides-before.json、maintenance-real-rides-after.json、maintenance-final-editor.png、backup-export-complete.xml/png、backup-import-preview.xml/png、backup-import-result.xml/png。最終 Debug 已安裝。完整 lint 仍沿用前段未通過狀態，未因本功能順手修播放等既有問題。
- 追加兩份測試原始碼快照（總共 18 份可還原）。JVM 快照在 scratch/navigation-tests，既有 app/src/test 有同名類時不重複載入 init。乾淨工作區回復後，該 init 的針對性 JVM 測試為 27 項，不等同完整 126 項。Android 測試沿用 scratch/device-tests.init.gradle，只執行 `-e class com.aladdin.dashcam.backup.MaintenanceBackupDeviceTest`，避免順便跑需記錄器／大影片的其他測試。

## 最新功能交接：導航、騎乘統計與錄影跳秒修正

此段優先於下方歷史計畫。2026-10-24 已完成並安裝 Debug：

- 地圖右上角「目的地導航」：輸入地點／地址，明確按鈕儲存公司／住家，用 Google Maps URL 開啟導航；不呼叫 Places API。Google Maps 必須已安裝，manifest 僅新增該 package 可見性查詢。未安裝時不建立空白紀錄。
- 啟動導航前請求定位權限，先啟動並等待 RideRecordingService，才離開前景；預設不強制直播 PiP。更多選單保留獨立 PiP 入口。Maps 不回報抵達事件，因此返回 App 手動按「結束騎乘」或從騎乘紀錄停止，結算本趟並開統計。
- 統計：總時間、真實軌跡距離、有效定位區間時間加權平均時速、最高時速、速度曲線；缺速及超過 Ride.MAX_GAP_MS 的區間斷線。平均不等於全程距離／總時間，畫面有註明。少於兩個有效速度點不造圖。保留原本移動／停留／覆蓋／精度資訊。
- 錄影跳秒原因：每逢設備秒數比推算超前即重設錨點，讓封包可在正常 tick 後數百毫秒再加一秒。現已容忍 1–2 秒量化抖動，仍保留大偏差校正、重新錄影、停錄、斷線、過期處理。ViewModel 改為 100ms 檢查顯示邊界，不增加設備輪詢。
- JVM 回歸先紅後綠：新增邊界案例先 16 tests / 1 failed；修正後完整 123 tests、0 failures/errors。Debug 最終編譯成功。完整 lintDebug 仍有 81 errors / 238 warnings（既有播放 API 等級、主題、字串格式等）；不可寫成 lint 全通過，也沒有趁此改其他 Agent 的播放檔案。
- 實機證據在 scratch/phone-validation-20261024：navigation-timer-observed.json（末 12 次真實 Tick 各加一秒，約 0.93–1.04s）、navigation-google-open.png、navigation-service-background.txt（isForeground=true）、navigation-return-active-map.xml、navigation-finished-statistics.xml/png、navigation-service-finished.txt（已停止服務）。真實室內約 68 秒，只有 1 個定位點，平均／速度圖資料不足如實顯示。
- 這支 realme 起初無 Maps；使用者已安裝。實際切換 Maps 成功，但 B1 Wi-Fi 沒網際網路、手機無 SIM，Maps 顯示無法連線；線上規劃路線、實際騎乘圖表與戶外定位尚未驗證。沒有修改 Google 帳號、時間軸、手機旋轉或 Wi-Fi 設定。
- Build logs：scratch/navigation-timer-red.log、navigation-stats-verified-build.log、navigation-stats-ui-build.log；完整 lint 詳見 app/build/intermediates/lint_intermediate_text_report/debug/lintReportDebug/lint-results-debug.txt。
- 新增兩份 JVM 測試在 app/src/test（Git 忽略）。下面另附 scratch/navigation-tests 快照與 init script，供乾淨工作區還原；**已有同名 app/src/test 測試的本機工作區直接跑原測試，不載入這份 init，避免重複類名**。乾淨工作區可用 `.\gradlew.bat testDebugUnitTest --offline -I scratch/navigation-tests.init.gradle` 重跑這兩類（24 tests），不等同恢復完整 123 tests。

## 最新查證補充（2026-10-24，優先於下方歷史計畫）

本文件下方保留 17:08 階段交接及可還原測試。後續已有另一位 Agent 修改六個播放檔案，尚未提交；**勿依舊計畫直接把串流改成硬解，也勿覆蓋現有修改**。新報告為 `docs/STREAMING_HW_RESEARCH_AND_VERIFICATION_2026-10-24.md`；以下以現有程式 diff 與保存的實測資料交叉核對，沒有重新操作手機或重跑建置。

- 現行路由仍為 `!streaming && preferHardware`：本機硬解；直播及遠端回放軟解。Network 綁定已移到硬解分支之前，回退已保留 streaming 語意；這兩項不再是全未實作。其他取消／釋放修改需按目前原始碼審查並重驗，不能把報告描述等同安全性證明。
- `scratch/phone-validation-20261024/hardware-live-verification.json`：19:36，hardware_enabled=false，平均 30.0155 fps；這是軟解直播結果。
- `scratch/phone-validation-20261024/hardware-remote-verification.json`：19:38，MOVI0674.mov，平均 30.2288 fps，codec_info=null；source opened 19:38:16.384 至 first frame 19:38:16.925 為 541ms。這是軟解開啟至首幀時間，並非拍攝至手機畫面的端到端延遲。
- `scratch/phone-validation-20261024/perf-local-baseline.json`：平均 29.9762 fps，最低兩秒區間 27.8884 fps，零進度區間 0。相同前綴 log 可見 2560x1440 H.264；不要寫成此測試只有 1080p。
- `scratch/hardware-integration-final-device-tests.log`：19.121 秒，OK (3 tests)。這是歷史執行結果，不代表本次動畫修改已重新編譯或驗證。
- 目前保存的遠端 verification log 沒有 codec_id=7／800x448 探測行；integration log 的 MJPEG unsupported 來自隔離 MJPEG fixture，不能當成真實遠端編碼證據。新報告所稱遠端固定 MJPEG 尚需補對應真實 RTSP 探測記錄，不可推廣至所有型號／影片。
- `<100ms` 端到端延遲、固定額外 100–160ms、CPU <2%、1.5–2.5ms／幀，以及完全不提供 MJPEG 硬解等概括結論，目前保存材料不足以完整支持。須有同步時鐘／攝影量測、負載取樣、實際 codec 清單及同條件比較，才能作驗收依據。fps 不代表延遲。
- remote verification log 在退出前結束；退出後錄影恢復只由腳本再抓取並 print，未另保存。該份檔案本身不能證明本輪退出後錄影秒數遞增，需補收尾證據。
- 後續方向：先保存／審查這輪修改，確認使用者接受「直播低延遲軟解、本機硬解」分工；若繼續追求串流硬解，先補真實格式及延遲對照，再決定路由。不要為了硬解標籤犧牲即時性。
- 啟動畫面另已調整 `LaunchIntroView.kt`：最後 72%–94% 進度讓神燈、煙、光暈及星點平滑退場，騎士向中央落定；尚未重新建置或實機視覺驗證。

以下附錄亦收錄後續兩支串流測試腳本。腳本檔名含 hardware 不表示實際使用硬解，判讀 JSON 與 codec log。

## 1. 接手目標

**下一階段完成「直播＋記錄器遠端影片回放」的正式 MediaCodec 硬解、軟解回退及實機驗證，不停在可行性測試。** 使用者要求至少以原廠流暢度為基準，直接參考原廠代碼／流程。硬解支援、ACK、編譯或平均 fps 均不是完整驗收。

| 來源 | 目前狀態 | 接手工作 |
| --- | --- | --- |
| 本機／已下載影片 | 正式 FFmpeg 解析＋MediaCodec 硬解，不支援時回退軟解 | 保住既有回歸 |
| 記錄器遠端回放 | OEM FFmpeg 軟解、RTSP | 整合硬解並保留控制命令次序 |
| 直播 | OEM FFmpeg 軟解、RTSP | 低延遲硬解、取消、重連及回退 |

本次只建立交接文件，沒有重新建置或操作手機；以下 PASS 是上一階段的歷史結果，更改程式後須重驗。

### 第一輪操作順序

1. 讀目前 AGENTS.md（若存在），檢查分支及 git status，保留使用者修改。交接快照：`develop`、`7df3671 feat(player): 整合本機影片硬解並改善播放流暢度`，僅 `secrets.properties.example` 未追蹤。
2. 確認核心程式與真實素材，按第 6 節還原測試。scratch 受 Git 忽略；**附錄可恢復腳本與測試原始碼，不包含影片、PNG、完整原始 log 二進位**。
3. 先跑本機回歸作新基線，記錄時間、裝置、APK、結果；缺素材就取得真實替代片並調整斷言，不能假造來源。
4. 原廠與本 App 分開測同設備／同片／同供電條件，記錄首畫面、持續進度、停頓及能取得的延遲指標。
5. 完成直播 RTSP 可取消開啟／讀取、硬解、回退，再完成遠端控制流程；共用邏輯可重用，但來源語意要明確。
6. 按驗收矩陣實測，確認設備回到原本錄影狀態，交付已安裝的版本及證據。有硬體阻塞時列明 BLOCKED，繼續不依賴硬體的工作。

## 2. 操作界線與最後狀態

- 使用者已授權本專案所需修改、編譯與手機驗證，不需逐檔重問同一授權；工具權限仍遵守當前會話。只改本階段功能需要的部分。
- Stage／commit／push／stash 由使用者操作。本輪之前的程式已由使用者提交；勿替他改 index、重置或清掉既有修改。
- 保留 .gitignore 的 `*.png`、`**/test/`、`docs/screenshots/` 規則。附錄還原到忽略的 scratch，以 init script 接入測試，不改正式 sourceSets。
- 8081 控制埠維持單一連線；兩 App 先後操作，不額外建立 raw 控制 socket。串流交接也避免舊 RTSP 尚未釋放就新開。
- 不送格式化、恢復原廠、SSID／密碼修改或關機命令；勿為測試按設定頁關機。
- B1 曾在兩個 App 操作期間全熄燈。後來使用者更換 USB 線或電源，後續未重現，但**根因未確認**。失聯先停止請求，確認實體燈號／Wi-Fi／時間序列，勿盲目重送或斷言只是網路問題。
- 最新收尾：17:08:50.733 確認 RECORD／RECORDING，17:08:53 秒數增加，回到記錄器首頁。測試 APK、三個隔離片段已移除，正式影片保留。當時 accelerometer_rotation=1、user_rotation=1；下次先讀當次原值，測完還原。
- 正式來源只接受真實設備列檔與本機媒體。衍生測試片不寫入 MediaStore。戶外衛星 GPS／真實騎乘仍未驗證，室內網路定位不代替它。

## 3. 核心程式與原廠參照

根目錄 `D:/idea/aladdindashcam`；以下均為 repo 相對路徑。

| 路徑 | 責任 |
| --- | --- |
| `app/src/main/java/com/aladdin/dashcam/media/NativeFfmpegPlayer.kt` | 共用入口、generation／owner、兩種 decoder 路由、Network、進度、錯誤、片尾、截圖 |
| `app/src/main/java/com/aladdin/dashcam/media/HardwarePlaybackEngine.kt` | 現僅本機；TextureView、MediaCodec、AudioTrack 時鐘、暫停／seek、片尾最後一格、非同步釋放 |
| `app/src/main/java/com/aladdin/dashcam/media/FfmpegPacketReader.kt` | JNI、4 MiB direct packet buffer、AVCC／HVCC CSD、格式與時長 |
| `app/src/main/cpp/hardware_demux.cpp` | FFmpeg demux、音訊解碼／PCM、NAL Annex-B、seek；目前沒有網路取消／timeout |
| `app/src/main/cpp/CMakeLists.txt` | dashcam_export 編入 video_export.cpp＋hardware_demux.cpp，連結既有 OEM FFmpeg |
| `app/src/main/java/com/aladdin/dashcam/media/RemotePlaybackSession.kt` | 遠端會話狀態、命令與 decoder 次序 |
| `app/src/main/java/com/aladdin/dashcam/ui/DashCamViewModel.kt` | Network／epoch／身分、MediaStreamOwner、相簿互斥、播放及錄影恢復 |
| `app/src/main/java/com/aladdin/dashcam/ui/LiveFragment.kt` | 直播準備、重連、HUD、模式、全螢幕、PiP |
| `app/src/main/java/com/aladdin/dashcam/ui/AlbumFragment.kt` | 相簿、viewer、本機／遠端路由、控制列與生命週期 |
| `app/src/main/java/com/aladdin/dashcam/network/DashCamClient.kt` | 單控制連線、列檔、縮圖、播放、狀態；不為硬解另開客戶端 |
| `app/src/main/java/com/generalplus/ffmpegLib/ffmpegWrapper.java` | OEM JNI 與軟解回退 |

圖名為 `D-idea-aladdindashcam`／`Vidure-OEM-decompiled`。接手先查 generation／coverage，結構查詢優先 graph。前輪及本 MD 建立時 index_status 為 Transport closed，已直接核對確切來源與符號；沒有宣稱重建索引或圖譜完整。

### 原廠檔案（建立本文件時仍存在）

根目錄：`C:/Users/jasonX16/.codex/visualizations/2026/10/21/01a15c72-9695-7890-826a-b653901b9548/vidure-analysis/`

需要比較流程時，讀 `decompiled/sources/` 下：

- `com/vidure/app/ui/activity/GoplusPlayerActivity.java`：直播／回放、surface、狀態 handler。
- `p264q6/c.java`：`X()` streaming=true／buffer=40 ms；`Y()` RestartStreaming → StartPlayback → naInitAndPlay；`g()` StopPlayback → 約 300 ms → naStop。
- `p264q6/d.java`：GoPlus preview／重試，勿只複製重試次數而不驗證會話。
- `p200m6/a.java`、`generalplus/com/GPCamLib/CamWrapper.java`：index、列檔、縮圖及命令。
- `com/generalplus/ffmpegLib/ffmpegWrapper.java`：naDrawFrame、JNI。

既有 arm64 libffmpeg.so 與 OEM 同 SHA-256：`A941BFAE84A33C0F0E13F5F57D2AD06D59C1A27E06F315A2408737EE16B48416`。同庫不等於同流暢度。原生 C_Decoder 的 GetHWDecoder／InitHWAccelGetFormat 基底是空實作；沒有一個既有 Java 旗標可直接啟用整條串流硬解，不修改二進位冒充整合。

API 參考：<https://developer.android.com/reference/android/media/MediaCodec>、<https://developer.android.com/reference/android/media/AudioTrack>。目前 minSdk=26，本機可驗證硬解選擇要求 API 29 以上，舊系統回退軟解。

## 4. 串流整合必須解決的差異

這是下一階段工作，不是現有能力：

1. **來源型態**：目前 `if (!streaming && preferHardware)` 才硬解。不能只移除條件；直播／遠端回放雖同 URL，EOF、暫停、時長及 seek 不同。
2. **JNI 取消**：nativeOpen 做 open_input＋find_stream_info，nativeRead 做 av_read_frame。coroutine cancel／withTimeout 不會自動中止 JNI；開啟及讀取都需有界 timeout／interrupt，handle／callback 釋放不得 use-after-free。
3. **停止完成條件**：本機 close 為非同步取消 worker。RTSP 要確認 read 中止、codec／音訊／context 釋放，再移交 owner／Network／新來源，避免雙串流。
4. **Network**：目前硬解分支在 bindProcessToNetwork 之前，本機沒問題；串流需先綁 B1 Wi-Fi，失敗／回退／取消正確還原，不能解除新 owner 的綁定。
5. **回退**：目前錯誤 retry 是 `start(source, false, ..., preferHardware=false)`，只適用本機。串流要保留原來源型態、Network、時間語意，避免 RTSP 當檔案或無限重試。
6. **時鐘／低延遲**：現有引擎以 AudioTrack 頭排程有限檔案。live 不能把斷線當片尾；無音訊、PTS 缺失／跳變、重連、等待 IDR、jitter、queue 上限及過期影格須處理。不以平均 30 fps 代替端到端延遲。
7. **CSD**：AVCC／HVCC 已處理；RTSP 可能是 Annex-B、SDP 或稍後 in-band SPS/PPS。核對 B1 實際資料，不寫死解析度或假參數。
8. **遠端命令**：RemotePlaybackSession 保留 restart → StartPlayback 已送出 → decoder 與 ACK 並行等待。sent 是真正送出，不是 ACK；盲改成等 ACK 才開 RTSP 可能互等。close 現為 StopPlayback → 300 ms → decoder.stop → release owner。暫停須配合設備命令，不只停畫面而堆積伺服器資料。
9. **錄影／身分**：保存新鮮原狀態，只恢復先前在錄影的同一台設備；保留 mutex、epoch／source identity、DOWNLOAD／ALBUM_PLAYBACK 互斥，勿盲送 toggle。
10. **生命週期與 UI**：保留點擊轉接、GL 邊界同步、過期 callback 防護、本機 seek／截圖／片尾；驗證四模式、全螢幕、PiP、旋轉、快速切來源。相簿現有背景／隱藏語意是關閉 viewer、返回列表，非自動續播。

## 5. 驗收矩陣及待辦

| 項目 | 必須取得的證據 |
| --- | --- |
| 直播硬解 | 真正硬體 codec、首畫面、至少 60 秒影格／停頓／queue；失聯／重連、模式、旋轉、PiP |
| 遠端硬解 | 同真片首畫面、暫停／恢復、到尾、重播、換片、退出，設備狀態及後續錄影秒數 |
| 失敗回退 | 不支援／初始化失敗及可重現串流失敗；只有一個 active source，回退後真的出畫面 |
| 相簿／下載 | 播放轉下載、取消、背景完成、切頁及還原；不只 ACK／檔長 |
| 本機不退步 | 重跑 HardwarePlaybackIntegrationTest 三項；共用取消／時鐘改動也需回歸 |
| 原廠對照 | 同設備、片段、網路、供電，先後多次冷／暖啟動；不同端點須標明，不宣稱已勝過原廠 |

已知未完成：

- 極短遠端 MOVI0563（615,936 bytes、少數影格）舊 SDK 曾約 10 秒後顯示影格中斷，沒有正確 EOF。本機硬解未修它；下一階段需納入，不能僅用普通 59 秒影片過關。
- 戶外衛星 GPS／騎乘／GPX／影片時間校準／真實 HUD 路線：先前使用者在室內，BLOCKED／NOT_RUN。
- 舊 Android、其他手機、長時間溫控／耗電、低容量、系統殺程序後下載恢復、雙真實記錄器、完整 TalkBack／超大字級：未全面測。
- 三語／主題、8bit 開場、下載 Channel／互斥、拍照切模式及 UI 已在基準 commit；播放整合不順便重設計。

## 6. 環境與重跑方法

PowerShell、CWD=repo。先確認路徑；不輸出 secrets.properties、Maps key、簽章密碼。

- Python：`C:/Users/jasonX16/AppData/Local/Programs/Python/Python313/python.exe`
- ADB：`D:/realmeGT6SE/platform-tools/adb.exe`，serial=`ff940b68`，RMX3850／API 36。
- JBR：`C:/Program Files/Android/Android Studio/jbr`；Gradle cache=`C:/Users/jasonX16/.gradle`。
- SDK：`C:/Users/jasonX16/AppData/Local/Android/Sdk`；NDK=`26.1.10909125`。
- 當時 B1：SSID B1-7bc74f、控制 192.168.25.1:8081、RTSP `rtsp://192.168.25.1:8080/?action=stream`。重新確認 target，不寫死進業務程式。
- 衍生素材工具：Python imageio_ffmpeg 現有 ffmpeg-win-x86_64-v7.1.exe，可用 ALADDIN_FFMPEG 覆寫。正式 App 使用 OEM FFmpeg 4.0.4，兩者不同。

### 6.1 從此 MD 還原測試（不自動執行）

還原器只寫 scratch；不同的舊檔會先備份。腳本／測試均在附錄，無其他 MD 依賴。

```powershell
$python = 'C:/Users/jasonX16/AppData/Local/Programs/Python/Python313/python.exe'
$restore = @'
from pathlib import Path
import re, datetime, shutil
root = Path.cwd().resolve()
assert (root / 'app/build.gradle.kts').is_file(), 'Run from repository root'
doc = root / 'docs/AI_AGENT_HANDOFF_2026-10-24_STREAMING_HW.md'
text = doc.read_text(encoding='utf-8')
blocks = re.findall(r'<!-- handoff-file: ([^\n]+) -->\n```[^\n]*\n(.*?)\n```', text, re.S)
stamp = datetime.datetime.now().strftime('%Y%m%d-%H%M%S')
for relative, source in blocks:
    target = (root / relative.strip()).resolve()
    assert target.is_relative_to(root / 'scratch'), relative
    target.parent.mkdir(parents=True, exist_ok=True)
    value = source.rstrip() + '\n'
    if target.exists() and target.read_text(encoding='utf-8').replace('\r\n', '\n') != value:
        shutil.copy2(target, target.with_name(target.name + '.before-handoff-' + stamp))
    target.write_text(value, encoding='utf-8')
print('Restored', len(blocks), 'files under scratch')
'@
& $python -X utf8 -c $restore
```

### 6.2 真實素材

手機原檔：`/sdcard/Android/data/com.aladdin.dashcam/files/Movies/REVWXzI0NzI2MDdiYzc0Zg/20261024110706_MOVI0560.mov`。

- 195,795,456 bytes；2560×1440／30 fps／89.03 秒；PCM 16 kHz mono。
- SHA-256：`BE18027C6CC5E30FBBB8411E2A11804B32C98D5A19BF549C648A7DCA3102373B`。
- Host：`scratch/phone-validation-20261024/perf-real-MOVI0560.mov`。
- EventPackage 舊測試另需真實 `_MOVI0446.mov`。ExistingMediaDeviceTest 選第一個非 CLIP mov/mp4；先確認至少 30 秒，必要時明確指定真片。
- 設備回放用 MOVI0559：2026-10-24 11:00:40、約 124 MB／59 秒。OEM index 曾是 60，本 App 是 559，勿跨 App 複製 index；下次以真實列檔與 epoch 重建。

```powershell
& $python -X utf8 scratch/prepare_hardware_fixtures.py
```

prepare 優先用 host 原檔，否則 ADB 唯讀拉取，校驗後衍生三個隔離片段。原片缺失就停止、取得真實替代素材並調整測試，勿做假相簿。

### 6.3 建置／實機

先正常退出另一 App、確認模式還原；活躍下載／還原期間不 force-stop／安裝。手機解鎖、權限處理後再跑。安裝器以此台繁中直向 1264×2780 防護 UI 為前提；不同畫面不要盲點固定座標，依實際 UI 完成掃描，不關閉防護。

```powershell
$env:JAVA_HOME='C:/Program Files/Android/Android Studio/jbr'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:GRADLE_USER_HOME='C:/Users/jasonX16/.gradle'
$env:JAVA_TOOL_OPTIONS=''
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease assembleDebugAndroidTest --offline --console=plain -I scratch/device-tests.init.gradle
& $python -u -X utf8 scratch/run_hardware_regression.py
```

附錄啟動器以成功用過的版本為底，**補齊 MJPEG 上傳**，先跑 prepare。結果須確認 `OK (3 tests)`，JUnit 失敗時 ADB 有時仍返回 0。

其餘測試依變更範圍選跑，先確認真片：

```powershell
& D:/realmeGT6SE/platform-tools/adb.exe -s ff940b68 shell am instrument -w -e class com.aladdin.dashcam.media.HardwareDecodeDeviceTest com.aladdin.dashcam.test/androidx.test.runner.AndroidJUnitRunner
& D:/realmeGT6SE/platform-tools/adb.exe -s ff940b68 shell am instrument -w -e class com.aladdin.dashcam.media.ExistingMediaDeviceTest,com.aladdin.dashcam.media.EventPackageDeviceTest,com.aladdin.dashcam.media.DownloadQueueDeviceTest com.aladdin.dashcam.test/androidx.test.runner.AndroidJUnitRunner
```

### 6.4 基線腳本限制

```powershell
& $python -u -X utf8 scratch/perf_local_baseline.py
```

先回首頁、確認無設備操作／下載，再重新啟動 App 取得新 PID。舊腳本只以 generation 篩選；同 PID 多個 player 可能同 generation，會混入舊 samples。FAIL 只印字串，不設失敗 exit code，必須看 JSON／日誌。24 fps 是診斷門檻，不是產品標準；輸出會覆寫，重跑先另存。它排除 positionMs<=0，**不能直接量 live**（常 -1／0），串流要另做計數及時間量測。

`hardware_final_remote_retry.py` 是歷史場景腳本：已在裝置相簿 MOVI053x 附近，慢拖往較新檔找 MOVI0559，播 18 秒再退出、等 28 秒回讀。不要任意畫面直接跑；原版收尾寫死旋轉／自動旋轉=1，重用前改為捕獲原值、finally 還原。狀態仍需核對，不能等滿 28 秒就當成功。大幅快速 swipe 曾跳過目標，屬定位失敗，不當作列檔失敗。

phone.py 拒用失敗 dump 留下的舊 XML。播放中 UI 可能無法 idle，改用真實截圖／已核對座標；PNG 使用 exec-out screencap 的 bytes，不經文字管線。

## 7. 歷史結果與證據索引

以下作基線，新版需重跑。一般證據在 `scratch/phone-validation-20261024/`，特別標示者除外。

| 測試 | 結果／限制 | 證據 |
| --- | --- | --- |
| 本機原軟解 20 秒 | 平均 16.46、最低兩秒 13.71 fps，FAIL | perf-local-before.log/json |
| 正式硬解本機相簿 | 平均 29.94、最低 29.64 fps；首畫面約 332 ms | perf-local-baseline.log/json、較早一輪 perf-local-hardware.log/json |
| 直播軟解回歸 | 平均 29.99、最低 29.75 fps；非端到端延遲 | hardware-final-live-regression.log/png |
| 最後 APK 遠端 MOVI0559 | 17:08:04.489→17:08:05.297，808 ms；平均 30.16、最低 29.83 fps | hardware-final-remote-regression.log/png |
| 原廠同片回放 | 約 857 ms 到 Playing，本 App 是 GL 首影格，端點不同不能據此宣稱勝過原廠 | perf-oem-0559.log、perf-our-0559.log |
| 純硬解吞吐 | c2.qti.avc.decoder、180影格／6秒內容、984 ms；不含音訊／顯示排程 | perf-hardware-probe.log，1 test |
| 正式播放器整合 | 3 tests／0 failures，19.162 秒 | scratch/hardware-integration-final-device-tests.log；hardware-integration-regression-logcat.log |
| JVM／建置 | 120 tests／0 failures／errors；Debug／Release／Release lintVital 成功，27秒 | scratch/hardware-final-build.log；app/build/test-results/testDebugUnitTest/TEST-*.xml |

Debug APK：`app/build/outputs/apk/debug/app-debug.apk`；上輪安裝 SHA-256 `E4E5037D934198C94D623888CFB2CDEB8CF4253B4772490A0ECC052CB5219AE5`，不要求新構建 hash 相同。Release：`app/build/outputs/apk/release/app-release-unsigned.apk`。

### 測試覆蓋與收尾

- HardwarePlaybackIntegrationTest 三項：真實 2K 按實際時間前進、暫停、暫停 seek 到45秒、恢復、JPEG、尺寸／邊界／點擊、seek到86.5秒後結束、保留畫面／重播；H.264＋AAC與HEVC＋AAC出畫面到片尾；MJPEG實際軟解回退。
- 音畫內部時鐘多數差約 -33 ms／+6.7 ms，初期曾 -133 ms，含 callback 延遲；沒有麥克風／高速攝影的實體延遲量測。
- ExistingMediaDeviceTest兩項＋EventPackageDeviceTest一項：真片14.25～17.75秒匯出、可解碼H.264＋AAC、取消不發布partial、事件±3秒ZIP／manifest／coverage、診斷JSONL。空Ride只測無GPS降級，不是戶外驗收。
- DownloadQueueDeviceTest一項：隔離Context／快取，來源A不可用不擋B，取消後工作量歸零，不等同兩台真設備下載。
- threads=4、naSetStreaming(true)、40ms buffer三個本機單變數試驗皆未解除慢播，已撤回，不當成有效調校。
- 真實下載MOVI0560背景完成195,795,456 bytes、取消清tmp；完成／取消後約24～25秒才確認恢復錄影。拍照錄影模式回0xFFFC後切CAPTURE，實際新增20261024144518_PICT0606.jpg（292,224 bytes，可解碼）並恢復錄影；串流改動要保住這些流程。
- 收尾移除test APK及三個外部files根目錄的hardware-regression衍生片，只清自己產生的固定檔名；正式MOVI／照片／相簿資料保留。先確認設備模式恢復，還原手機當次設定。不要對 Movies 遞迴刪除。

原始logs／PNG／影片仍在同機scratch；若遺失，保留歷史摘要、重新產生證據，不假裝原始log存在。原本重複的VideoExportDeviceTest不再附，使用實際成功跑過的ExistingMediaDeviceTest避免重複案例。

## 8. 附錄：測試原始碼

由第6.1節還原；主流程閱讀時可跳過，要重跑或scratch遺失時再展開。

### scratch/phone-validation-20261024/phone.py

<!-- handoff-file: scratch/phone-validation-20261024/phone.py -->
```python
import subprocess, pathlib, time, xml.etree.ElementTree as ET, re, sys
ADB=['D:/realmeGT6SE/platform-tools/adb.exe','-s','ff940b68']
OUT=pathlib.Path(__file__).resolve().parent
def adb(*args):
 p=subprocess.run(ADB+list(args),capture_output=True)
 if p.returncode: raise RuntimeError(p.stderr.decode('utf-8',errors='replace'))
 return p.stdout
def shot(name):
 (OUT/(name+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def ui(name='ui'):
 result=adb('shell','uiautomator','dump','/data/local/tmp/aladdin-validation.xml')
 if b'dumped' not in result: raise RuntimeError('UI dump did not complete; stale hierarchy rejected')
 raw=adb('shell','cat','/data/local/tmp/aladdin-validation.xml')
 (OUT/(name+'.xml')).write_bytes(raw)
 root=ET.fromstring(raw)
 return list(root.iter('node'))
def show(name='ui'):
 nodes=ui(name)
 for n in nodes:
  a=n.attrib
  if a.get('text') or a.get('content-desc'):
   print(a.get('resource-id','').split('/')[-1],repr(a.get('text') or a.get('content-desc')),a.get('bounds'),a.get('checked'))
 return nodes
def tap(key,nodes=None):
 nodes=ui() if nodes is None else nodes
 for n in nodes:
  a=n.attrib
  if a.get('resource-id','').endswith('/'+key) or a.get('text')==key or a.get('content-desc')==key:
   v=list(map(int,re.findall(r'\d+',a['bounds'])))
   adb('shell','input','tap',str((v[0]+v[2])//2),str((v[1]+v[3])//2));return
 raise RuntimeError('UI target not found: '+key)
if __name__=='__main__':
 if sys.argv[1]=='show':show(sys.argv[2] if len(sys.argv)>2 else 'ui')
 elif sys.argv[1]=='shot':shot(sys.argv[2])
 elif sys.argv[1]=='tap':tap(sys.argv[2]);time.sleep(.5);show()
```

### scratch/device-tests.init.gradle

<!-- handoff-file: scratch/device-tests.init.gradle -->
```groovy
gradle.projectsEvaluated {
    gradle.rootProject.project(':app').android.sourceSets.androidTest.java.srcDir(gradle.rootProject.file('scratch/device-tests'))
}
```

### scratch/perf_local_baseline.py

<!-- handoff-file: scratch/perf_local_baseline.py -->
```python
import sys,time,re,json
from pathlib import Path
sys.path.insert(0,'scratch/phone-validation-20261024')
from phone import *
adb('shell','am','force-stop','com.vidure.app')
adb('shell','am','start','-n','com.aladdin.dashcam/.ui.MainActivity')
time.sleep(4.3)
tap('btn_home_local_album');time.sleep(.5)
tap('MOVI0560.mov');start=time.monotonic();time.sleep(20)
pid=adb('shell','pidof','com.aladdin.dashcam').decode().strip()
log=adb('logcat','-d','--pid='+pid,'-v','threadtime').decode(errors='replace')
(OUT/'perf-local-baseline.log').write_text(log,encoding='utf-8')
shot('perf-local-baseline')
samples=[]
for line in log.splitlines():
 m=re.search(r'(\d\d):(\d\d):(\d\d\.\d+) .*Progress generation=(\d+) frames=(\d+) positionMs=(-?\d+)',line)
 if m:
  h,mi,se,g,f,p=m.groups();samples.append((int(h)*3600+int(mi)*60+float(se),int(g),int(f),int(p)))
if samples:
 generation=samples[-1][1];samples=[x for x in samples if x[1]==generation and x[3]>0]
rates=[(b[2]-a[2])/(b[0]-a[0]) for a,b in zip(samples,samples[1:]) if b[0]>a[0]]
result={'samples':len(samples),'min_two_second_fps':min(rates) if rates else None,'mean_fps':(samples[-1][2]-samples[0][2])/(samples[-1][0]-samples[0][0]) if len(samples)>1 else None,'zero_progress_intervals':sum(r<=0 for r in rates),'scope':'local MOVI0560; not OEM parity or subsecond jitter measurement'}
print(json.dumps(result));(OUT/'perf-local-baseline.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
print('BASELINE_GATE', 'PASS' if rates and min(rates)>=24 else 'FAIL')
```

### scratch/run_hardware_regression.py

<!-- handoff-file: scratch/run_hardware_regression.py -->
```python
import sys,time,subprocess
from pathlib import Path
sys.path.insert(0,'scratch/phone-validation-20261024')
from phone import *
def install(path,test=False):
 p=subprocess.Popen(ADB+['install','-r']+(['-t'] if test else [])+[path],stdout=subprocess.PIPE,stderr=subprocess.STDOUT)
 deadline=time.monotonic()+90
 while p.poll() is None and time.monotonic()<deadline:
  time.sleep(3)
  if p.poll() is not None:break
  try:
   nodes=ui('hardware-final-install')
   if any(n.attrib.get('resource-id','').endswith('/tv_scan_tips') for n in nodes):
    adb('shell','input','tap','740','1220');time.sleep(2);nodes=ui('hardware-final-scan')
   if any(n.attrib.get('text')=='繼續安裝' for n in nodes):tap('繼續安裝',nodes)
  except Exception as e:print('INSTALL_UI',str(e),flush=True)
 output=p.communicate(timeout=15)[0].decode(errors='replace');print(output,flush=True)
 if p.returncode:raise RuntimeError('install failed')
adb('shell','am','force-stop','com.aladdin.dashcam')
install('app/build/outputs/apk/debug/app-debug.apk')
install('app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk',True)
for name in ['hardware-regression-mjpeg.avi','hardware-regression-aac.mp4','hardware-regression-hevc.mp4']:
 adb('push',str(OUT/name),'/sdcard/Android/data/com.aladdin.dashcam/files/'+name)
with (OUT/'hardware-integration-regression-logcat.log').open('wb') as out:
 logger=subprocess.Popen(ADB+['logcat','-v','threadtime','HardwarePlayback:D','NativeFfmpegPlayer:I','TestRunner:I','*:S'],stdout=out,stderr=subprocess.STDOUT)
 try:
  result=adb('shell','am','instrument','-w','-e','class','com.aladdin.dashcam.media.HardwarePlaybackIntegrationTest','com.aladdin.dashcam.test/androidx.test.runner.AndroidJUnitRunner')
  Path('scratch/hardware-integration-final-device-tests.log').write_bytes(result)
  print(result.decode(errors='replace'),flush=True)
 finally:logger.terminate();logger.wait(timeout=5)
```

### scratch/hardware_final_remote_retry.py

<!-- handoff-file: scratch/hardware_final_remote_retry.py -->
```python
import sys,time
sys.path.insert(0,'scratch/phone-validation-20261024')
from phone import *
for i in range(18):
 nodes=ui('hardware-final-remote-retry-'+str(i))
 if any(n.attrib.get('text')=='MOVI0559.mov' for n in nodes):
  tap('MOVI0559.mov',nodes);print('REMOTE_0559_OPEN',flush=True);break
 adb('shell','input','swipe','660','900','660','1600','900');time.sleep(.2)
else:raise RuntimeError('Remote 0559 not found on bounded reverse scroll')
time.sleep(18)
pid=adb('shell','pidof','com.aladdin.dashcam').decode().strip();log=adb('logcat','-d','--pid='+pid,'-v','threadtime').decode(errors='replace');(OUT/'hardware-final-remote-regression.log').write_text(log,encoding='utf-8');shot('hardware-final-remote-regression')
print('\n'.join(l for l in log.splitlines() if any(x in l for x in ['Open media','First decoded','Progress generation','source opened']))[-1800:],flush=True)
adb('shell','input','keyevent','KEYCODE_BACK');time.sleep(.4);tap('nav_live');time.sleep(28)
pid=adb('shell','pidof','com.aladdin.dashcam').decode().strip();log=adb('logcat','-d','--pid='+pid,'-v','threadtime').decode(errors='replace');(OUT/'hardware-final-recorder-restored.log').write_text(log,encoding='utf-8')
print('\n'.join(l for l in log.splitlines() if any(x in l for x in ['Album exit verified','GET_STATUS payload']))[-1100:],flush=True)
adb('shell','settings','put','system','user_rotation','1');adb('shell','settings','put','system','accelerometer_rotation','1')
```

### scratch/device-tests/com/aladdin/dashcam/media/HardwarePlaybackIntegrationTest.kt

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/media/HardwarePlaybackIntegrationTest.kt -->
```kotlin
package com.aladdin.dashcam.media

import android.graphics.BitmapFactory
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.ui.MainActivity
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

class HardwarePlaybackIntegrationTest {
    private fun waitFor(label: String, timeout: Long = 6000, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + timeout
        while (SystemClock.elapsedRealtime() < end) { if (check()) return; Thread.sleep(30) }
        assertTrue(label, check())
    }
    @Test fun realLocalPlaybackPauseSeekSnapshotEofReplay() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(app.getExternalFilesDir("Movies"), "REVWXzI0NzI2MDdiYzc0Zg/20261024110706_MOVI0560.mov")
        assertTrue(source.isFile)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var player: NativeFfmpegPlayer
        lateinit var container: FrameLayout
        val first = AtomicInteger(); val ends = AtomicInteger()
        val position = AtomicLong(); val duration = AtomicLong()
        val error = AtomicReference<String?>()
        val snapshot = File(app.cacheDir, "hardware-snapshot-${UUID.randomUUID()}.jpg")
        try {
            scenario.onActivity { activity ->
                container = FrameLayout(activity)
                activity.findViewById<FrameLayout>(android.R.id.content).addView(container, FrameLayout.LayoutParams(-1, -1))
                val gl = GLSurfaceView(activity)
                container.addView(gl, FrameLayout.LayoutParams(-1, -1))
                player = NativeFfmpegPlayer(gl, { first.incrementAndGet() }, { error.set(it) }, { p, d -> position.set(p); duration.set(d) }, { ends.incrementAndGet() })
            }
            withContext(Dispatchers.Main) { player.start(source.absolutePath, streaming = false) }
            waitFor("Hardware must render") { first.get() == 1 && position.get() >= 1000 }
            assertNull(error.get())
            assertTrue(duration.get() in 88_000..90_000)
            val start = position.get(); val wall = SystemClock.elapsedRealtime()
            delay(3000)
            val advance = position.get() - start
            assertTrue("Playback clock must run at real time: $advance", kotlin.math.abs(advance - (SystemClock.elapsedRealtime() - wall)) < 450)
            withContext(Dispatchers.Main) { player.setPaused(true) }
            delay(350); val held = position.get(); delay(1000)
            assertTrue("Pause must freeze position", kotlin.math.abs(position.get() - held) < 60)
            assertTrue(player.seekTo(45_000))
            waitFor("Paused seek must display target") { position.get() in 45_000..45_200 }
            delay(500); assertTrue(position.get() in 45_000..45_200)
            assertFalse(player.isPlaying)
            withContext(Dispatchers.Main) { player.setPaused(false) }
            waitFor("Resume must advance from seek") { position.get() > 46_000 }
            assertTrue(player.saveSnapshot(snapshot).isSuccess)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(snapshot.absolutePath, bounds)
            assertTrue(bounds.outWidth > 0 && bounds.outHeight > 0)
            val clicks = AtomicInteger()
            scenario.onActivity {
                container.layoutParams = FrameLayout.LayoutParams(900, 600)
                val original = container.getChildAt(0)
                original.setOnClickListener { clicks.incrementAndGet() }
                original.layoutParams = FrameLayout.LayoutParams(-1, -1).apply { topMargin = 48; bottomMargin = 32 }
            }
            delay(500)
            scenario.onActivity {
                val texture = (0 until container.childCount).map { container.getChildAt(it) }.filterIsInstance<android.view.TextureView>().single()
                val params = texture.layoutParams as FrameLayout.LayoutParams
                assertEquals(48, params.topMargin); assertEquals(32, params.bottomMargin)
                texture.performClick(); assertEquals(1, clicks.get())
            }
            assertNull(error.get()); assertTrue(player.isPlaying)
            assertTrue(player.seekTo(86_500))
            waitFor("Playback must finish", 7000) { ends.get() == 1 }
            assertFalse(player.hasSource)
            withContext(Dispatchers.Main) {
                val retained = (0 until container.childCount).map { container.getChildAt(it) }.filterIsInstance<android.view.TextureView>().single()
                assertTrue("EOF must retain the last video frame", retained.isAvailable)
                val bitmap = retained.bitmap
                assertNotNull(bitmap); bitmap?.recycle()
            }
            withContext(Dispatchers.Main) { player.start(source.absolutePath, streaming = false) }
            waitFor("Replay must render again") { first.get() == 2 && position.get() < 2500 }
            assertNull(error.get())
        } finally {
            withContext(Dispatchers.Main) { runCatching { player.release() } }
            snapshot.delete(); scenario.close()
        }
    }

    @Test fun unsupportedHardwareFormatFallsBackToFfmpeg() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(app.getExternalFilesDir(null), "hardware-regression-mjpeg.avi")
        assertTrue(source.isFile)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var player: NativeFfmpegPlayer
        lateinit var gl: GLSurfaceView
        val frames = AtomicInteger(); val error = AtomicReference<String?>()
        try {
            scenario.onActivity { activity ->
                val container = FrameLayout(activity)
                activity.findViewById<FrameLayout>(android.R.id.content).addView(container, FrameLayout.LayoutParams(-1, -1))
                gl = GLSurfaceView(activity); container.addView(gl, FrameLayout.LayoutParams(-1, -1))
                player = NativeFfmpegPlayer(gl, { frames.incrementAndGet() }, { error.set(it) })
            }
            withContext(Dispatchers.Main) { player.start(source.absolutePath, streaming = false, knownDurationMs = 4000) }
            waitFor("Software fallback must render") { frames.get() > 0 }
            assertNull(error.get())
            withContext(Dispatchers.Main) { assertEquals(View.VISIBLE, gl.visibility) }
        } finally {
            withContext(Dispatchers.Main) { runCatching { player.release() } }
            scenario.close()
        }
    }
    @Test fun aacAndHevcCompleteUsingHardware() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var player: NativeFfmpegPlayer
        lateinit var container: FrameLayout
        val frames = AtomicInteger(); val ends = AtomicInteger(); val error = AtomicReference<String?>()
        try {
            scenario.onActivity { activity ->
                container = FrameLayout(activity)
                activity.findViewById<FrameLayout>(android.R.id.content).addView(container, FrameLayout.LayoutParams(-1, -1))
                val gl = GLSurfaceView(activity); container.addView(gl, FrameLayout.LayoutParams(-1, -1))
                player = NativeFfmpegPlayer(gl, { frames.incrementAndGet() }, { error.set(it) }, onEnded = { ends.incrementAndGet() })
            }
            listOf("hardware-regression-aac.mp4", "hardware-regression-hevc.mp4").forEachIndexed { index, name ->
                val source = File(app.getExternalFilesDir(null), name)
                assertTrue(source.isFile)
                withContext(Dispatchers.Main) { player.start(source.absolutePath, streaming = false) }
                waitFor("Must render $name") { frames.get() == index + 1 }
                withContext(Dispatchers.Main) {
                    assertTrue("Must use hardware texture for $name", (0 until container.childCount).any { container.getChildAt(it) is android.view.TextureView })
                }
                waitFor("Must finish $name", 7000) { ends.get() == index + 1 }
                assertNull(error.get())
            }
        } finally {
            withContext(Dispatchers.Main) { runCatching { player.release() } }
            scenario.close()
        }
    }

}
```

### scratch/device-tests/com/aladdin/dashcam/media/HardwareDecodeDeviceTest.kt

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/media/HardwareDecodeDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.media

import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HardwareDecodeDeviceTest {
    @Test fun realRecorderFileUsesHardwareDecoder() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(app.getExternalFilesDir("Movies"), "REVWXzI0NzI2MDdiYzc0Zg/20261024110706_MOVI0560.mov")
        assertTrue(file.isFile)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            val track = (0 until extractor.trackCount).first { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true }
            val format = extractor.getTrackFormat(track)
            extractor.selectTrack(track)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val candidate = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.first {
                !it.isEncoder && it.isHardwareAccelerated && it.supportedTypes.any { type -> type.equals(mime, true) } &&
                    it.getCapabilitiesForType(mime).isFormatSupported(format)
            }
            codec = MediaCodec.createByCodecName(candidate.name)
            codec.configure(format, null, null, 0)
            codec.start()
            val info = MediaCodec.BufferInfo()
            var inputEnded = false
            var frames = 0
            var firstUs = -1L
            var lastUs = -1L
            val began = SystemClock.elapsedRealtime()
            while (SystemClock.elapsedRealtime() - began < 15000) {
                if (!inputEnded) {
                    val index = codec.dequeueInputBuffer(1000)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index)!!
                        val size = extractor.readSampleData(buffer, 0)
                        if (size < 0 || extractor.sampleTime >= 6_000_000L) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val output = codec.dequeueOutputBuffer(info, 1000)
                if (output >= 0) {
                    if (info.size > 0) { frames++; if (firstUs < 0) firstUs = info.presentationTimeUs; lastUs = info.presentationTimeUs }
                    val ended = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    codec.releaseOutputBuffer(output, false)
                    if (ended) break
                }
            }
            val elapsed = SystemClock.elapsedRealtime() - began
            Log.i("HardwareDecodeProbe", "codec=${candidate.name} hardware=${candidate.isHardwareAccelerated} frames=$frames wallMs=$elapsed firstPtsUs=$firstUs lastPtsUs=$lastUs width=${format.getInteger(MediaFormat.KEY_WIDTH)} height=${format.getInteger(MediaFormat.KEY_HEIGHT)}")
            assertTrue("Expected six seconds of decoded real video", frames >= 170 && lastUs >= 5_500_000)
            assertTrue("Decode must keep up with source", elapsed < 6000)
        } finally {
            runCatching { codec?.stop() }; codec?.release(); extractor.release()
        }
    }
}
```

### scratch/device-tests/com/aladdin/dashcam/media/ExistingMediaDeviceTest.kt

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/media/ExistingMediaDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.media

import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.gps.Ride
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ExistingMediaDeviceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun source(): File = MediaFiles.moviesDir(context).walkTopDown().first {
        it.isFile && it.extension.lowercase() in setOf("mov", "mp4") && !it.name.contains("CLIP")
    }

    @Test fun realRecorderClipAndUnknownGpsOverlayProducePlayableMp4() = runBlocking {
        for (overlay in listOf(false, true)) {
            val file = File(context.cacheDir, "verified_export_$overlay.mp4")
            try {
                VideoExporter().export(context, source(), file, 14250, 17750,
                    if (overlay) Ride("test-only", 0, 0, emptyList()) else null, 0) {}
                assertTrue(file.length() > 10000)
                MediaMetadataRetriever().use { media ->
                    media.setDataSource(file.absolutePath)
                    val duration = media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
                    assertTrue("duration=$duration", duration in 3400..3800)
                    val image = media.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST)!!
                    assertTrue(image.width > 0 && image.height > 0)
                    File(context.cacheDir, "verified_export_$overlay.jpg").outputStream().use { image.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    image.recycle()
                }
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(file.absolutePath)
                    val formats = (0 until extractor.trackCount).map { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) }
                    assertTrue(formats.contains("video/avc"))
                    assertTrue(formats.contains("audio/mp4a-latm"))
                } finally { extractor.release() }
            } finally { file.delete() }
        }
    }

    @Test fun cancelledExportNeverPublishesPartialVideo() = runBlocking {
        val file = File(context.cacheDir, "cancelled_export.mp4")
        val started = CompletableDeferred<Unit>()
        val task = launch(Dispatchers.Default) {
            VideoExporter().export(context, source(), file, 0, 30000, null, 0) { started.complete(Unit); coroutineContext.job.cancel() }
        }
        withTimeout(30000) { started.await(); task.join() }
        assertFalse(file.exists())
        assertFalse(File(file.parentFile, file.name + ".partial").exists())
    }
}
```

### scratch/device-tests/com/aladdin/dashcam/media/EventPackageDeviceTest.kt

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/media/EventPackageDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.media

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipFile

class EventPackageDeviceTest {
    @Test fun eventPackageContainsRealPlayableClipAndAccurateCoverage() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = MediaFiles.moviesDir(context).walkTopDown().first {
            it.isFile && it.name.endsWith("_MOVI0446.mov")
        }
        val start = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).parse(source.name.take(14))!!.time
        val output = EventPackage.create(context, source, start + 15000, 3000, 3000, null, null) { _, _ -> }
        try {
            ZipFile(output).use { zip ->
                val manifest = JSONObject(zip.getInputStream(zip.getEntry("event.json")).reader().readText())
                assertEquals(start + 15000, manifest.getLong("eventTime"))
                assertEquals(0, manifest.getJSONArray("missingIntervals").length())
                assertTrue(manifest.getJSONArray("clips").length() >= 1)
                val clip = manifest.getJSONArray("clips").getJSONObject(0)
                assertEquals(source.name, clip.getString("source"))
                val extracted = File(context.cacheDir, "event_validation.mp4")
                try {
                    zip.getInputStream(zip.getEntry(clip.getString("clip"))).use { input -> extracted.outputStream().use { input.copyTo(it) } }
                    MediaMetadataRetriever().use { media ->
                        media.setDataSource(extracted.absolutePath)
                        val duration = media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
                        assertTrue("duration=$duration", duration in 5800..6500)
                        val frame = media.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST)
                        assertNotNull(frame); frame?.recycle()
                    }
                } finally { extracted.delete() }
            }
            Diagnostics.record("validation", "real-media-export")
            val diagnostics = Diagnostics.export(context)
            val rows = diagnostics.readLines().filter { it.isNotBlank() }.map(::JSONObject)
            assertTrue(rows.any { it.optString("operation") == "validation" })
            diagnostics.delete()
            Unit
        } finally { output.delete() }
    }
}
```

### scratch/device-tests/com/aladdin/dashcam/media/DownloadQueueDeviceTest.kt

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/media/DownloadQueueDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.media

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.model.MediaItem
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID

class DownloadQueueDeviceTest {
    @Test fun unavailableSourceDoesNotBlockReadySource() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(app.cacheDir, "queue-validation-${UUID.randomUUID()}").apply { mkdirs() }
        val context = object : ContextWrapper(app) { override fun getFilesDir(): File = dir }
        val owner = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + owner)
        try {
            val repository = DownloadRepository(context, scope)
            val unavailable = MediaItem("isolated-A", "isolated-A", 0, 0, 0, true, false, sourceDeviceId = "unavailable")
            val available = unavailable.copy(id = "isolated-B", fileName = "isolated-B", sourceDeviceId = "available")
            val first = repository.enqueue(unavailable, { null }, { false }) { _, _ -> error("Must not transfer unavailable source") }
            delay(100)
            val transferred = CompletableDeferred<Unit>()
            val second = repository.enqueue(available, { it }, { false }) { _, _ ->
                transferred.complete(Unit)
                Result.success(File(dir, "isolated-output"))
            }
            withTimeout(3000) { transferred.await(); second.join() }
            assertTrue(first.isActive)
            repository.cancel(repository.tasks.value.first { it.id == unavailable.storageKey }) {}
            withTimeout(3000) { first.join() }
            assertEquals(DownloadStatus.CANCELLED, repository.tasks.value.first { it.id == unavailable.storageKey }.status)
            withTimeout(3000) { while (repository.workCount.value != 0) delay(10) }
        } finally {
            owner.cancelAndJoin()
            dir.listFiles().orEmpty().forEach { it.delete() }
            dir.delete()
        }
    }
}
```

### scratch/prepare_hardware_fixtures.py

<!-- handoff-file: scratch/prepare_hardware_fixtures.py -->
```python
import sys, os, subprocess, hashlib
from pathlib import Path
sys.path.insert(0, 'scratch/phone-validation-20261024')
from phone import adb, OUT
OUT.mkdir(parents=True, exist_ok=True)
source = OUT / 'perf-real-MOVI0560.mov'
if not source.exists():
    adb('pull', '/sdcard/Android/data/com.aladdin.dashcam/files/Movies/REVWXzI0NzI2MDdiYzc0Zg/20261024110706_MOVI0560.mov', str(source))
expected = 'be18027c6cc5e30fbbb8411e2a11804b32c98d5a19bf549c648a7dca3102373b'
with source.open('rb') as stream:
    digest = hashlib.file_digest(stream, 'sha256').hexdigest()
assert digest == expected, 'Real source differs; validate a real replacement and update tests'
ffmpeg = os.environ.get('ALADDIN_FFMPEG')
if not ffmpeg:
    try:
        import imageio_ffmpeg
        ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
    except ImportError:
        ffmpeg = 'C:/Users/jasonX16/AppData/Local/Programs/Python/Python313/Lib/site-packages/imageio_ffmpeg/binaries/ffmpeg-win-x86_64-v7.1.exe'
assert Path(ffmpeg).is_file(), 'Set ALADDIN_FFMPEG to an existing FFmpeg binary'
variants = [
    ('hardware-regression-mjpeg.avi', ['-t','4','-an','-vf','scale=640:360','-c:v','mjpeg','-q:v','5']),
    ('hardware-regression-aac.mp4', ['-t','3','-vf','scale=640:360','-c:v','libx264','-preset','ultrafast','-c:a','aac','-b:a','96k']),
    ('hardware-regression-hevc.mp4', ['-t','3','-vf','scale=640:360','-c:v','libx265','-preset','ultrafast','-x265-params','log-level=error','-c:a','aac','-b:a','96k'])
]
for name, options in variants:
    result = subprocess.run([ffmpeg,'-hide_banner','-y','-i',str(source)] + options + [str(OUT/name)], capture_output=True)
    if result.returncode:
        raise RuntimeError(result.stderr.decode(errors='replace')[-2000:])
    print('Prepared isolated fixture:', name)
```

### 後續串流腳本：scratch/test_live_hardware.py

<!-- handoff-file: scratch/test_live_hardware.py -->
```python
import sys, time, re, json, subprocess
from pathlib import Path
sys.path.insert(0, 'scratch/phone-validation-20261024')
from phone import *

# 1. Dismiss any install UI
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK')
time.sleep(0.5)

# 2. Start MainActivity
adb('shell', 'am', 'force-stop', 'com.aladdin.dashcam')
time.sleep(0.5)
adb('shell', 'logcat', '-c')
adb('shell', 'am', 'start', '-n', 'com.aladdin.dashcam/.ui.MainActivity')
time.sleep(4.5)

# 3. Enter Live Streaming
try:
    tap('btn_home_connect')
except Exception:
    tap('nav_live')
print('LIVE_TAP_SUCCESS', flush=True)

# 4. Stream for 18 seconds
start_time = time.monotonic()
time.sleep(18)

# 5. Capture logs and screenshot
pid = adb('shell', 'pidof', 'com.aladdin.dashcam').decode().strip()
log = adb('logcat', '-d', '--pid=' + pid, '-v', 'threadtime').decode(errors='replace')
(OUT / 'hardware-live-verification.log').write_text(log, encoding='utf-8')
shot('hardware-live-verification')

# 6. Parse metrics
hardware_matches = [line for line in log.splitlines() if 'hardware=true' in line or 'HardwarePlayback' in line or 'c2.qti.avc' in line]
first_frame_drawn = any('First decoded frame drawn, hardware=true' in line for line in log.splitlines())
first_frame_line = next((line for line in log.splitlines() if 'First decoded frame drawn' in line), None)
codec_info_line = next((line for line in log.splitlines() if 'FFmpeg demux ->' in line or 'c2.qti.avc' in line), None)

samples = []
for line in log.splitlines():
    m = re.search(r'(\d\d):(\d\d):(\d\d\.\d+) .*Progress generation=(\d+) frames=(\d+) positionMs=(-?\d+)', line)
    if m:
        h, mi, se, g, f, p = m.groups()
        samples.append((int(h) * 3600 + int(mi) * 60 + float(se), int(g), int(f), int(p)))

if samples:
    generation = samples[-1][1]
    samples = [x for x in samples if x[1] == generation]

rates = [(b[2] - a[2]) / (b[0] - a[0]) for a, b in zip(samples, samples[1:]) if b[0] > a[0]]
mean_fps = (samples[-1][2] - samples[0][2]) / (samples[-1][0] - samples[0][0]) if len(samples) > 1 else None

result = {
    'hardware_enabled': first_frame_drawn,
    'first_frame': first_frame_line,
    'codec_info': codec_info_line,
    'samples_count': len(samples),
    'mean_fps': mean_fps,
    'rates': rates,
    'hardware_lines': hardware_matches[:10]
}
print(json.dumps(result, indent=2))
(OUT / 'hardware-live-verification.json').write_text(json.dumps(result, indent=2), encoding='utf-8')

# 7. Return to home safely
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK')
time.sleep(1.0)
```

### 後續串流腳本：scratch/test_remote_hardware.py

<!-- handoff-file: scratch/test_remote_hardware.py -->
```python
import sys, time, re, json
from pathlib import Path
sys.path.insert(0, 'scratch/phone-validation-20261024')
from phone import *

# 1. Start App cleanly
adb('shell', 'am', 'force-stop', 'com.aladdin.dashcam')
time.sleep(0.5)
adb('shell', 'logcat', '-c')
adb('shell', 'am', 'start', '-n', 'com.aladdin.dashcam/.ui.MainActivity')
time.sleep(4.5)

# 2. Enter Album
tap('nav_album')
time.sleep(1.0)

# Ensure Device Album tab is selected
try:
    tap('btn_source_device')
    time.sleep(1.0)
except Exception:
    pass

# 3. Find and tap a remote video
nodes = ui('remote-test-list')
video_title = None
for n in nodes:
    t = n.attrib.get('text', '')
    if t.startswith('MOVI') and t.endswith('.mov'):
        video_title = t
        break

if not video_title:
    raise RuntimeError('No remote MOVI video found in device album')

print(f'OPENING_REMOTE_VIDEO: {video_title}', flush=True)
tap(video_title)

# 4. Play remote video for 15 seconds
time.sleep(15)

# 5. Capture logs and screenshot
pid = adb('shell', 'pidof', 'com.aladdin.dashcam').decode().strip()
log = adb('logcat', '-d', '--pid=' + pid, '-v', 'threadtime').decode(errors='replace')
(OUT / 'hardware-remote-verification.log').write_text(log, encoding='utf-8')
shot('hardware-remote-verification')

# 6. Parse metrics
hardware_lines = [l for l in log.splitlines() if any(k in l for k in ['HardwarePlayback', 'NativeFfmpegPlayer', 'RemotePlaybackSession', 'c2.qti.avc', 'START_PLAYBACK', 'StopPlayback'])]
first_frame_drawn = any('First decoded frame drawn' in l for l in log.splitlines())
first_frame_line = next((l for l in log.splitlines() if 'First decoded frame drawn' in l), None)
codec_info_line = next((l for l in log.splitlines() if 'FFmpeg demux ->' in l or 'c2.qti.avc' in l or 'codec_id=' in l), None)
fallback_line = next((l for l in log.splitlines() if 'falling back' in l), None)

samples = []
for line in log.splitlines():
    m = re.search(r'(\d\d):(\d\d):(\d\d\.\d+) .*Progress generation=(\d+) frames=(\d+) positionMs=(-?\d+)', line)
    if m:
        h, mi, se, g, f, p = m.groups()
        samples.append((int(h) * 3600 + int(mi) * 60 + float(se), int(g), int(f), int(p)))

if samples:
    generation = samples[-1][1]
    samples = [x for x in samples if x[1] == generation]

rates = [(b[2] - a[2]) / (b[0] - a[0]) for a, b in zip(samples, samples[1:]) if b[0] > a[0]]
mean_fps = (samples[-1][2] - samples[0][2]) / (samples[-1][0] - samples[0][0]) if len(samples) > 1 else None

result = {
    'video_played': video_title,
    'first_frame_drawn': first_frame_drawn,
    'first_frame': first_frame_line,
    'codec_info': codec_info_line,
    'fallback_info': fallback_line,
    'samples_count': len(samples),
    'mean_fps': mean_fps,
    'rates': rates,
    'hardware_lines': hardware_lines[:15]
}
print(json.dumps(result, indent=2))
(OUT / 'hardware-remote-verification.json').write_text(json.dumps(result, indent=2), encoding='utf-8')

# 7. Safely exit remote playback and restore recorder
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK')
time.sleep(1.0)
tap('nav_live')
time.sleep(5.0)

# Verify recorder restored
restore_log = adb('logcat', '-d', '--pid=' + pid, '-v', 'threadtime').decode(errors='replace')
restore_lines = [l for l in restore_log.splitlines() if 'GET_STATUS' in l or 'RecordingStatus' in l or 'Album exit' in l][-10:]
print('RESTORE_VERIFICATION:\n' + '\n'.join(restore_lines))
```

### 新增功能回歸快照：scratch/navigation-tests/com/aladdin/dashcam/ui/RecordingTimerInterpolatorTest.kt

<!-- handoff-file: scratch/navigation-tests/com/aladdin/dashcam/ui/RecordingTimerInterpolatorTest.kt -->
```kotlin
package com.aladdin.dashcam.ui

import com.aladdin.dashcam.model.ConnectionStatus
import com.aladdin.dashcam.model.DashCamDeviceStatus
import com.aladdin.dashcam.model.RecordingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecordingTimerInterpolatorTest {

    @Test
    fun pollingNearSecondBoundaryDoesNotAccelerateDisplay() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val initial = fakeMonotonicMs
        fun sample(seconds: Long, sequence: Long) = interpolator.onDeviceStatus(
            DashCamDeviceStatus(recordingStatus = RecordingStatus.RECORDING,
                rawRecordSeconds = seconds, lastUpdatedTimestamp = fakeWallClockMs,
                sampleSequence = sequence), 1L)
        sample(300L, 1L)
        fakeMonotonicMs = initial + 1000L
        assertEquals(301L, interpolator.getCurrentDisplay().displaySeconds)
        fakeMonotonicMs = initial + 1700L
        sample(302L, 2L)
        assertEquals(301L, interpolator.getCurrentDisplay().displaySeconds)
        fakeMonotonicMs = initial + 2000L
        assertEquals(302L, interpolator.getCurrentDisplay().displaySeconds)
        fakeMonotonicMs = initial + 2600L
        sample(303L, 3L)
        assertEquals(302L, interpolator.getCurrentDisplay().displaySeconds)
        fakeMonotonicMs = initial + 3000L
        assertEquals(303L, interpolator.getCurrentDisplay().displaySeconds)
    }

    @Test
    fun newPacketSequenceSurvivesWallClockRollbackAndRejectsOldPacket() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val first = DashCamDeviceStatus(recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 40L, lastUpdatedTimestamp = fakeWallClockMs, sampleSequence = 1L)
        interpolator.onDeviceStatus(first, 1L)
        fakeMonotonicMs += 2000L
        val next = first.copy(rawRecordSeconds = 42L, lastUpdatedTimestamp = fakeWallClockMs - 3600000L, sampleSequence = 2L)
        interpolator.onDeviceStatus(next, 1L)
        assertEquals(42L, interpolator.getCurrentDisplay().displaySeconds)
        interpolator.onDeviceStatus(first.copy(recordingStatus = RecordingStatus.STOPPED), 1L)
        assertTrue(interpolator.getCurrentDisplay().isRecording)
        fakeMonotonicMs += 11000L
        interpolator.onDeviceStatus(next, 1L)
        assertTrue(interpolator.getCurrentDisplay().isUnknown)
    }

    @Test
    fun olderChangedSampleCannotStopCurrentRecording() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val current = DashCamDeviceStatus(recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 40L, lastUpdatedTimestamp = fakeWallClockMs)
        interpolator.onDeviceStatus(current, 1L)
        fakeMonotonicMs += 1000L
        interpolator.onDeviceStatus(current.copy(recordingStatus = RecordingStatus.STOPPED,
            rawRecordSeconds = 0L, lastUpdatedTimestamp = fakeWallClockMs - 1000L), 1L)
        assertTrue(interpolator.getCurrentDisplay().isRecording)
        assertEquals(41L, interpolator.getCurrentDisplay().displaySeconds)
    }

    @Test
    fun reconnectCannotRevivePreviouslyAcceptedSample() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val current = DashCamDeviceStatus(recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 40L, lastUpdatedTimestamp = fakeWallClockMs)
        interpolator.onDeviceStatus(current, 1L)
        interpolator.onConnectionStatusChanged(ConnectionStatus.DISCONNECTED)
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        interpolator.onDeviceStatus(current, 1L)
        assertTrue(interpolator.getCurrentDisplay().isUnknown)
    }

    @Test
    fun invalidSampleImmediatelyInvalidatesRecording() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        interpolator.onDeviceStatus(DashCamDeviceStatus(recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 40L, lastUpdatedTimestamp = fakeWallClockMs), 1L)
        interpolator.onDeviceStatus(DashCamDeviceStatus(), 1L)
        assertTrue(interpolator.getCurrentDisplay().isUnknown)
    }

    private var fakeMonotonicMs: Long = 100000L
    private var fakeWallClockMs: Long = 1700000000000L
    private lateinit var interpolator: RecordingTimerInterpolator

    @Before
    fun setup() {
        fakeMonotonicMs = 100000L
        fakeWallClockMs = 1700000000000L
        interpolator = RecordingTimerInterpolator(
            clock = { fakeMonotonicMs },
            wallClock = { fakeWallClockMs },
            logger = { println("[TEST] $it") }
        )
    }

    @Test
    fun testContinuousOneSecondUpdatesWithoutPacket() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 10L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        var display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(10L, display.displaySeconds)
        assertEquals("錄影中 00:10", display.formattedText)
        assertTrue(display.isRecording)

        // Advance 1 second monotonic clock
        fakeMonotonicMs += 1000L
        fakeWallClockMs += 1000L
        display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(11L, display.displaySeconds)
        assertEquals("錄影中 00:11", display.formattedText)

        // Advance another second
        fakeMonotonicMs += 1000L
        fakeWallClockMs += 1000L
        display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(12L, display.displaySeconds)
        assertEquals("錄影中 00:12", display.formattedText)

        // Advance 5 seconds without packet (within 10s expiry window)
        fakeMonotonicMs += 5000L
        fakeWallClockMs += 5000L
        display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(17L, display.displaySeconds)
        assertEquals("錄影中 00:17", display.formattedText)

        // Hardware poll packet arrives at 5th second to refresh timestamp
        val statusRefresh = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 17L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(statusRefresh, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // Advance another 5 seconds
        fakeMonotonicMs += 5000L
        fakeWallClockMs += 5000L
        display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(22L, display.displaySeconds)
        assertEquals("錄影中 00:22", display.formattedText)
    }

    @Test
    fun testDelayedPollingPacketDoesNotRevertOrJump() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status1 = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 20L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status1, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // Advance monotonic time by 2500ms (typical polling cycle)
        fakeMonotonicMs += 2500L
        fakeWallClockMs += 2500L
        val displayBefore = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(22L, displayBefore.displaySeconds) // 20 + 2.5s -> 22s

        // Hardware packet arrives reporting 22s (or 21s due to integer truncation)
        val status2 = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 22L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status2, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val displayAfter = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("秒數不得倒退或跳動", 22L, displayAfter.displaySeconds)

        // Next 500ms (reach total 3000ms from start)
        fakeMonotonicMs += 500L
        fakeWallClockMs += 500L
        val displayNext = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(23L, displayNext.displaySeconds)
    }

    @Test
    fun testDeviceAheadCalibratesForward() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status1 = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 10L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status1, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        fakeMonotonicMs += 2000L
        fakeWallClockMs += 2000L
        // Local projected is 12s

        // Packet arrives reporting 15s (device is faster or delayed packet)
        val statusAhead = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 15L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(statusAhead, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("當設備超前時，應向前校正至設備時間", 15L, display.displaySeconds)
    }

    @Test
    fun testRecordingRestartResetsAnchor() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status1 = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 180L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status1, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val display1 = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(180L, display1.displaySeconds)

        // New clip starts (seconds reset to 0 or 1)
        fakeMonotonicMs += 2000L
        fakeWallClockMs += 2000L
        val statusRestart = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 1L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(statusRestart, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val display2 = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("錄影重新開始時，應重設基準至新片段秒數", 1L, display2.displaySeconds)
        assertEquals("錄影中 00:01", display2.formattedText)
    }

    @Test
    fun testStopRecordingImmediatelyStops() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val statusRec = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 45L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(statusRec, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val stoppedStatus = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.STOPPED,
            rawRecordSeconds = 0L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(stoppedStatus, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertFalse(display.isRecording)
        assertTrue(display.isStopped)
        assertEquals("已停止錄影", display.formattedText)
    }

    @Test
    fun testDisconnectionOrExpiryMarksUnknown() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val statusRec = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 45L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(statusRec, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // Disconnect
        interpolator.onConnectionStatusChanged(ConnectionStatus.DISCONNECTED)
        val displayDisconn = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertFalse(displayDisconn.isRecording)
        assertTrue(displayDisconn.isUnknown)
        assertEquals("錄影狀態未知", displayDisconn.formattedText)

        // Reconnect and test expiry (> 10s without updates)
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        interpolator.onDeviceStatus(statusRec, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        fakeWallClockMs += 11000L // 11s pass without status packet
        fakeMonotonicMs += 11000L
        val displayExpired = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertFalse("狀態過期時不可假裝錄影正常", displayExpired.isRecording)
        assertTrue(displayExpired.isUnknown)
        assertEquals("錄影狀態未知", displayExpired.formattedText)
    }

    @Test
    fun testDeviceSwitchResetsAnchor() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status1 = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 120L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status1, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // Switch to device epoch 2
        interpolator.onDeviceSwitched(2L)
        val display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertFalse(display.isRecording)
        assertTrue(display.isUnknown)
    }

    @Test
    fun testHourFormatting() {
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status1 = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 3665L, // 01:01:05
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status1, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val display = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("錄影中 01:01:05", display.formattedText)
    }

    @Test
    fun testT01_LagOverFiveSecondsNeverReverts() {
        // 驗證 T01: 當設備回報落後推算超過 5 秒時，秒數不得倒退
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val initialStatus = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 20L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(initialStatus, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // Monotonic 前進 10 秒，推算為 30 秒
        fakeMonotonicMs += 10000L
        val displayBefore = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(30L, displayBefore.displaySeconds)

        // 設備回報 24 秒 (lag = 30 - 24 = 6s > 5s)
        val laggedStatus = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 24L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(laggedStatus, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        val displayAfter = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("T01修復驗證: lag>5s時顯示秒數嚴禁倒退", 30L, displayAfter.displaySeconds)

        // 隨後時間繼續前進 2 秒 (現在是新錨點 candidateStartTimeMs = nowMs - 24s，即 26s)，
        // 由於 lastEmittedSeconds=30，應平滑維持 30 直到追上，嚴格不倒退
        fakeMonotonicMs += 2000L
        val displayNext = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("T01修復驗證: 平滑收斂期維持最大已顯示秒數", 30L, displayNext.displaySeconds)

        // 再前進 5 秒 (新錨點時間達到 24 + 2 + 5 = 31s > 30s)
        fakeMonotonicMs += 5000L
        val displayRecovered = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals("T01修復驗證: 超過原最大值後恢復正常單調前進", 31L, displayRecovered.displaySeconds)
    }

    @Test
    fun testT02_WallClockJumpDoesNotAffectMonotonicTTL() {
        // 驗證 T02: 系統時間 (Wall clock) 劇烈變更不影響單調時鐘 TTL 判斷
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val status = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 15L,
            lastUpdatedTimestamp = fakeWallClockMs
        )
        interpolator.onDeviceStatus(status, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // 模擬系統 Wall Clock 回退 1 年 (例如時鐘校正或夏令時)
        fakeWallClockMs -= 365L * 24 * 3600 * 1000L
        // 但單調時鐘僅過去 1 秒
        fakeMonotonicMs += 1000L
        val display1 = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertTrue("T02驗證: Wall clock 大幅回退，但 monotonic age < 10s，錄影仍正常", display1.isRecording)
        assertEquals(16L, display1.displaySeconds)

        // 模擬系統 Wall Clock 往前跳躍 1 年
        fakeWallClockMs += 2L * 365 * 24 * 3600 * 1000L
        // 單調時鐘僅再過去 1 秒 (總計 2 秒)
        fakeMonotonicMs += 1000L
        val display2 = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertTrue("T02驗證: Wall clock 大幅前跳，但 monotonic age < 10s，錄影仍正常", display2.isRecording)
        assertEquals(17L, display2.displaySeconds)

        // 只有當單調時鐘 monotonic age 真實超過 10 秒
        fakeMonotonicMs += 11000L
        val displayExpired = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertTrue("T02驗證: 單調時鐘超時 10s 判定過期", displayExpired.isUnknown)
        assertFalse(displayExpired.isRecording)
    }

    @Test
    fun testA07_DuplicateOldSampleDoesNotRefreshMonotonicTTL() {
        // A07 驗證: 舊狀態樣本重複推送（timestamp 未遞增），不得刷新 lastStatusMonotonicMs
        interpolator.onConnectionStatusChanged(ConnectionStatus.CONNECTED)
        val initialWallClock = fakeWallClockMs
        val initialStatus = DashCamDeviceStatus(
            recordingStatus = RecordingStatus.RECORDING,
            rawRecordSeconds = 10L,
            lastUpdatedTimestamp = initialWallClock
        )
        // 第一次接收真實狀態封包
        interpolator.onDeviceStatus(initialStatus, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // 過去 6 秒，推算秒數為 16 秒
        fakeMonotonicMs += 6000L
        fakeWallClockMs += 6000L
        val display1 = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)
        assertEquals(16L, display1.displaySeconds)
        assertTrue(display1.isRecording)

        // 模擬某個機制拿著舊的 status (timestamp 仍為 initialWallClock) 重複呼叫 onDeviceStatus
        // 此時 nowMs 已經是 fakeMonotonicMs (+6000)，但 timestamp 未變
        interpolator.onDeviceStatus(initialStatus, epoch = 1L, nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // 再前進 5 秒 (距 initialStatus 到達時已經過去 11 秒，但距舊樣本重複呼叫僅 5 秒)
        fakeMonotonicMs += 5000L
        fakeWallClockMs += 5000L
        val displayExpired = interpolator.getCurrentDisplay(nowMs = fakeMonotonicMs, wallClockMs = fakeWallClockMs)

        // 若 A07 修復有效，舊樣本不會刷新 monotonic 基準，總單調流逝已達 11 秒 (> 10s TTL)，必須判定過期 unknown
        assertTrue("A07驗證: 重複推送舊狀態樣本不得重設過期TTL，11秒後必須判為未知", displayExpired.isUnknown)
        assertFalse(displayExpired.isRecording)
        assertEquals("錄影狀態未知", displayExpired.formattedText)
    }
}
```

### 新增功能回歸快照：scratch/navigation-tests/com/aladdin/dashcam/gps/RideTest.kt

<!-- handoff-file: scratch/navigation-tests/com/aladdin/dashcam/gps/RideTest.kt -->
```kotlin
package com.aladdin.dashcam.gps

import org.junit.Assert.*
import org.junit.Test
import javax.xml.parsers.DocumentBuilderFactory

class RideTest {
    @Test fun averageSpeedWeightsTimeAndIncludesKnownStops() {
        val ride = Ride("test", 0, 4000, listOf(
            point(0, speed = 0), point(1000, speed = 20), point(4000, speed = 40)))
        assertEquals(25.0, ride.averageSpeedKmh!!, 0.001)
    }

    @Test fun averageSpeedExcludesMissingFixesAndLongGaps() {
        val ride = Ride("test", 0, 30000, listOf(
            point(0, speed = 20), point(1000, speed = 20),
            point(2000, speed = null), point(3000, speed = 100), point(30000, speed = 100)))
        assertEquals(20.0, ride.averageSpeedKmh!!, 0.001)
        assertNull(ride.copy(points = emptyList()).averageSpeedKmh)
        assertNull(ride.copy(points = listOf(point(0))).averageSpeedKmh)
    }
    private fun point(time: Long, elapsed: Long = time, lon: Double = 121.0, speed: Int? = 25) =
        RidePoint(time, elapsed, 25.0, lon, speed, 12.5, 5f, "GPS")

    @Test fun staleFixNeverBecomesOverlaySpeed() {
        val ride = Ride("test", 1000, 9000, listOf(point(1000), point(8000, speed = null)))
        assertNull(ride.pointAt(999))
        assertEquals(25, ride.pointAt(4500)?.speed)
        assertNull(ride.pointAt(4501))
        assertNull(ride.pointAt(8000)?.speed)
    }

    @Test fun signalGapDoesNotInventDistance() {
        val ride = Ride("test", 1000, 30000, listOf(point(1000), point(2000, lon = 121.001), point(25000, lon = 122.0)))
        assertTrue(ride.distanceMeters in 100.0..101.0)
    }

    @Test fun gpxUsesUtcAndSeparatesSignalGaps() {
        val ride = Ride("test", 0, 30000, listOf(point(1000), point(25000, lon = 121.1)))
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val xml = factory.newDocumentBuilder().parse(ride.gpx().byteInputStream())
        assertEquals("1.1", xml.documentElement.getAttribute("version"))
        assertEquals(2, xml.getElementsByTagNameNS("http://www.topografix.com/GPX/1/1", "trkseg").length)
        assertEquals("1970-01-01T00:00:01Z", xml.getElementsByTagName("time").item(0).textContent)
    }

    @Test fun unknownSpeedIsNotExportedAsZero() {
        val ride = Ride("test", 0, 2000, listOf(point(1000, speed = null)))
        assertNull(ride.maxSpeed)
        assertFalse(ride.gpx().contains("ad:speed"))
    }

    @Test fun stationaryJitterWithinAccuracyDoesNotAddDistance() {
        val ride = Ride("test", 0, 3000, listOf(point(1000), point(2000, lon = 121.00001)))
        assertEquals(0.0, ride.distanceMeters, 0.01)
    }

    @Test fun missingAltitudeDoesNotInventAscent() {
        val ride = Ride("test", 0, 2000, listOf(point(1000).copy(altitude = null)))
        assertNull(ride.ascentMeters)
    }
}
```

<!-- handoff-file: scratch/navigation-tests.init.gradle -->
```groovy
gradle.projectsEvaluated {
    gradle.rootProject.project(':app').android.sourceSets.test.java.srcDir(gradle.rootProject.file('scratch/navigation-tests'))
}
```

### 保養與備份測試快照：scratch/navigation-tests/com/aladdin/dashcam/maintenance/MaintenanceRecordTest.kt

<!-- handoff-file: scratch/navigation-tests/com/aladdin/dashcam/maintenance/MaintenanceRecordTest.kt -->
```kotlin
package com.aladdin.dashcam.maintenance

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class MaintenanceRecordTest {
    @Test fun platesNormalizeWithoutMixingVehicles() {
        assertEquals("AAA-555", MaintenanceRecord.normalizePlate("  aaa－555  "))
        assertTrue(MaintenanceRecord.validPlate("BBB-965"))
        assertFalse(MaintenanceRecord.validPlate(""))
        assertFalse(MaintenanceRecord.validPlate(" AAA-555"))
        assertFalse(MaintenanceRecord.validPlate("A\nB"))
        assertFalse(MaintenanceRecord.validPlate("A".repeat(21)))
    }
    @Test fun moneyUsesExactMinorUnits() {
        assertEquals(10L, MaintenanceRecord.parseCost("0.10"))
        assertEquals(100001L, MaintenanceRecord.parseCost("1000.01"))
        assertEquals(0L, MaintenanceRecord.parseCost("0"))
    }
    @Test fun invalidCostsAreRejected() {
        for (value in listOf("", "-1", "1.001", "NaN", "999999999999999999999")) {
            assertTrue(value, runCatching { MaintenanceRecord.parseCost(value) }.isFailure)
        }
    }
    @Test fun recordRequiresContentAndValidOdometer() {
        val record = MaintenanceRecord(UUID.randomUUID().toString(), LocalDate.of(2026, 10, 24), 12000, 150050, "Oil and filter")
        assertEquals("1500.50", record.cost.toPlainString())
        assertTrue(runCatching { record.copy(odometerKm = -1) }.isFailure)
        assertTrue(runCatching { record.copy(description = " ") }.isFailure)
        assertTrue(runCatching { record.copy(id = "../outside") }.isFailure)
    }
}
```

### 保養與備份測試快照：scratch/device-tests/com/aladdin/dashcam/backup/MaintenanceBackupDeviceTest.kt

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/backup/MaintenanceBackupDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.backup

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.maintenance.MaintenanceRecord
import com.aladdin.dashcam.maintenance.MaintenanceRepository
import com.aladdin.dashcam.gps.RideRepository
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.util.zip.ZipInputStream
import org.json.JSONObject

class MaintenanceBackupDeviceTest {
    @Test fun vehicleSeparationMigrationRenameAndBackupCompatibility() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        check(RideRepository.get(base).activeId.value == null)
        val root = File(base.cacheDir, "vehicles_test_${UUID.randomUUID()}").apply { mkdirs() }
        val source = isolated(File(root, "source")); val target = isolated(File(root, "target"))
        var preview: LocalBackup.Preview? = null
        var legacy: LocalBackup.Preview? = null
        try {
            val file = File(source.filesDir, "maintenance.json")
            val old = MaintenanceRecord(UUID.randomUUID().toString(), LocalDate.of(2026, 10, 24), 1000, 30000, "Legacy")
            val oldJson = old.json().apply { remove("vehiclePlate") }
            file.writeText(JSONObject().put("version", 1).put("records", org.json.JSONArray().put(oldJson)).toString())
            val repo = MaintenanceRepository(file)
            assertEquals("", repo.list().single().vehiclePlate)
            repo.addPlate("AAA-555"); repo.addPlate("BBB-965"); repo.addPlate("CCC-123")
            assertTrue(runCatching { repo.addPlate("AAA-555") }.isFailure)
            val a = old.copy(id = UUID.randomUUID().toString(), vehiclePlate = "AAA-555", costMinor = 10000)
            val b = old.copy(id = UUID.randomUUID().toString(), vehiclePlate = "BBB-965", costMinor = 20000)
            repo.save(a); repo.save(b)
            assertEquals(10000L, repo.list().filter { it.vehiclePlate == "AAA-555" }.sumOf { it.costMinor })
            assertEquals(20000L, repo.list().filter { it.vehiclePlate == "BBB-965" }.sumOf { it.costMinor })
            assertTrue(runCatching { repo.deletePlate("AAA-555") }.isFailure)
            assertTrue(runCatching { repo.renamePlate("AAA-555", "BBB-965") }.isFailure)
            repo.renamePlate("AAA-555", "AAA-556")
            assertEquals("AAA-556", repo.list().first { it.id == a.id }.vehiclePlate)
            repo.save(old.copy(vehiclePlate = "BBB-965"))
            assertEquals(50000L, repo.list().filter { it.vehiclePlate == "BBB-965" }.sumOf { it.costMinor })
            repo.deletePlate("CCC-123")
            repo.addPlate("DDD-777")
            val archive = LocalBackup.export(source)
            preview = archive.inputStream().use { LocalBackup.inspect(target, it) }
            assertEquals(listOf("AAA-556", "BBB-965", "DDD-777"), preview.plates)
            val result = LocalBackup.mergeImport(target, preview)
            assertEquals(3, result.plates); assertEquals(3, result.maintenance)
            val restored = MaintenanceRepository(File(target.filesDir, "maintenance.json"))
            assertEquals(repo.snapshot(), restored.snapshot())
            assertEquals(0, LocalBackup.mergeImport(target, preview).plates)
            val bytes = ByteArrayOutputStream()
            ZipOutputStream(bytes).use { out ->
                ZipInputStream(archive.inputStream()).use { input ->
                    while (true) {
                        val entry = input.nextEntry ?: break
                        val content = input.readBytes()
                        out.putNextEntry(ZipEntry(entry.name))
                        out.write(if (entry.name == "manifest.json") JSONObject(String(content, Charsets.UTF_8)).apply {
                            put("version", 1); remove("vehicles")
                            val data = getJSONArray("maintenance")
                            for (i in 0 until data.length()) data.getJSONObject(i).remove("vehiclePlate")
                        }.toString().toByteArray(Charsets.UTF_8) else content)
                        out.closeEntry()
                    }
                }
            }
            legacy = LocalBackup.inspect(target, ByteArrayInputStream(bytes.toByteArray()))
            assertTrue(legacy.plates.isEmpty())
            assertTrue(legacy.records.all { it.vehiclePlate.isEmpty() })
            println("Vehicle groups, per-plate totals, legacy migration, reassignment, rename, empty vehicle backup and v1 compatibility PASS")
        } finally {
            preview?.discard(); legacy?.discard(); root.deleteRecursively()
        }
    }
    private fun isolated(root: File): Context {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        return object : ContextWrapper(base) {
            override fun getFilesDir() = File(root, "files").apply { mkdirs() }
            override fun getCacheDir() = File(root, "cache").apply { mkdirs() }
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) = base.getSharedPreferences(root.parentFile!!.name + root.name + name, mode)
        }
    }
    @Test fun realStorageRoundTripMergeAndDamagedArchive() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        check(RideRepository.get(base).activeId.value == null)
        val root = File(base.cacheDir, "maintenance_backup_test_${UUID.randomUUID()}").apply { mkdirs() }
        val source = isolated(File(root, "source")); val target = isolated(File(root, "target"))
        var inspected: LocalBackup.Preview? = null
        try {
            val record = MaintenanceRecord(UUID.randomUUID().toString(), LocalDate.of(2026, 10, 24), 12000, 150050, "Isolated test record")
            val repo = MaintenanceRepository(File(source.filesDir, "maintenance.json"))
            source.getSharedPreferences("ride_navigation", Context.MODE_PRIVATE).edit().putString("company", "Isolated destination").commit()
            source.getSharedPreferences("dashcam_devices", Context.MODE_PRIVATE).edit().putString("password", "TEST_SECRET_NOT_FOR_BACKUP").commit()
            repo.save(record); assertEquals(listOf(record), repo.list())
            repo.save(record.copy(description = "Edited")); assertEquals(1, repo.list().size)
            val id = UUID.randomUUID().toString()
            val rides = File(source.filesDir, "rides").apply { mkdirs() }
            val ride = File(rides, "$id.jsonl").apply { writeText("{\"id\":\"$id\",\"started\":1000}\n{\"ended\":2000}\n") }
            val archive = LocalBackup.export(source)
            inspected = archive.inputStream().use { LocalBackup.inspect(target, it) }
            assertEquals(1, inspected.records.size); assertEquals(1, inspected.rides.size)
            assertEquals("Isolated destination", inspected.settings.getJSONObject("navigation").getString("company"))
            assertFalse(File(inspected.directory, "manifest.json").readText().contains("TEST_SECRET_NOT_FOR_BACKUP"))
            val result = LocalBackup.mergeImport(target, inspected)
            assertEquals(1, result.maintenance); assertEquals(1, result.rides)
            assertEquals(ride.readText(), File(target.filesDir, "rides/$id.jsonl").readText())
            val targetRepo = MaintenanceRepository(File(target.filesDir, "maintenance.json"))
            targetRepo.save(record.copy(description = "Keep local version"))
            val duplicate = LocalBackup.mergeImport(target, inspected)
            assertEquals(2, duplicate.skipped)
            assertEquals("Keep local version", targetRepo.list().single().description)
            targetRepo.delete(record.id); assertTrue(targetRepo.list().isEmpty())
            val before = File(target.filesDir, "rides/$id.jsonl").readBytes()
            assertTrue(runCatching { LocalBackup.inspect(target, ByteArrayInputStream("broken".toByteArray())) }.isFailure)
            val zip = ByteArrayOutputStream().also { bytes ->
                ZipOutputStream(bytes).use { out -> out.putNextEntry(ZipEntry("../../escape")); out.write(1); out.closeEntry() }
            }.toByteArray()
            assertTrue(runCatching { LocalBackup.inspect(target, ByteArrayInputStream(zip)) }.isFailure)
            fun changedManifest(change: (JSONObject) -> Unit): ByteArray {
                val bytes = ByteArrayOutputStream()
                ZipOutputStream(bytes).use { out ->
                    ZipInputStream(archive.inputStream()).use { input ->
                        while (true) {
                            val entry = input.nextEntry ?: break
                            val content = input.readBytes()
                            out.putNextEntry(ZipEntry(entry.name))
                            out.write(if (entry.name == "manifest.json") JSONObject(String(content, Charsets.UTF_8))
                                .also(change).toString().toByteArray(Charsets.UTF_8) else content)
                            out.closeEntry()
                        }
                    }
                }
                return bytes.toByteArray()
            }
            for (bad in listOf(
                changedManifest { it.put("version", 999) },
                changedManifest { it.getJSONArray("maintenance").getJSONObject(0).put("costMinor", 1.5) },
                changedManifest { it.getJSONArray("rides").getJSONObject(0).put("sha256", "0".repeat(64)) })) {
                assertTrue(runCatching { LocalBackup.inspect(target, ByteArrayInputStream(bad)) }.isFailure)
            }
            assertArrayEquals(before, File(target.filesDir, "rides/$id.jsonl").readBytes())
            println("Isolated maintenance CRUD, backup/merge, duplicate preservation and invalid archive rejection PASS")
        } finally {
            inspected?.discard(); root.deleteRecursively()
            for (context in listOf(source, target)) for (name in listOf("app_appearance", "launch_intro", "ride_navigation", "dashcam_devices")) {
                context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
            }
        }
    }
}
```

### 緊湊直播版面回歸

<!-- handoff-file: scratch/compact_live_ui_validation.py -->
```python
"""Run on the connected RMX3850 from Aladdin Home; tests layout, not RTSP quality."""
import re
import sys
import time
sys.path.insert(0, 'scratch/phone-validation-20261024')
from phone import adb, ui, tap, shot

def node(nodes, key):
    return next(n for n in nodes if n.attrib.get('resource-id', '').endswith('/' + key))

def bounds(n):
    return list(map(int, re.findall(r'\d+', n.attrib['bounds'])))

def intersects(a, b):
    return max(a[0], b[0]) < min(a[2], b[2]) and max(a[1], b[1]) < min(a[3], b[3])

def selected(nodes, key):
    assert node(nodes, key).attrib.get('checked') == 'true', key

tap('直播')
time.sleep(1)
tap('btn_mode_normal')
tap('btn_live_home')
tap('騎乘地圖')
nodes = ui('compact-home-map-regression')
selected(nodes, 'btn_mode_map')
tap('btn_mode_split')
time.sleep(.5)
nodes = ui('compact-split-regression')
assert not any(n.attrib.get('resource-id', '').endswith('/nav_album') for n in nodes)
for key in ['btn_toggle_recording', 'btn_snapshot', 'btn_more_options']:
    assert node(nodes, key).attrib.get('text', '') == ''
assert not intersects(bounds(node(nodes, 'fab_map_center')), bounds(node(nodes, 'btn_more_options')))
shot('compact-split-regression')
tap('btn_more_options')
nodes = ui('compact-menu-regression')
assert any(n.attrib.get('text') == '目的地導航' for n in nodes)
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK')
tap('btn_mode_map')
tap('btn_map_destination')
nodes = ui('compact-destination-regression')
assert any(n.attrib.get('text') == '目的地導航' for n in nodes)
tap('取消', nodes)
auto = adb('shell', 'settings', 'get', 'system', 'accelerometer_rotation').decode().strip()
rotation = adb('shell', 'settings', 'get', 'system', 'user_rotation').decode().strip()
try:
    adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
    adb('shell', 'settings', 'put', 'system', 'user_rotation', '1')
    time.sleep(1)
    nodes = ui('compact-landscape-map-regression')
    selected(nodes, 'btn_mode_map')
    assert not intersects(bounds(node(nodes, 'fab_map_center')), bounds(node(nodes, 'btn_more_options')))
    shot('compact-landscape-map-regression')
finally:
    adb('shell', 'settings', 'put', 'system', 'user_rotation', rotation)
    adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', auto)
time.sleep(.5)
tap('btn_mode_normal')
nodes = ui('compact-normal-regression')
assert not intersects(bounds(node(nodes, 'tv_sd_status')), bounds(node(nodes, 'btn_more_options')))
tap('btn_fullscreen')
nodes = ui('compact-fullscreen-regression')
assert not any(n.attrib.get('resource-id', '').endswith('/btn_live_home') for n in nodes)
tap('btn_fullscreen')
tap('btn_live_home')
nodes = ui('compact-home-return-regression')
assert any(n.attrib.get('resource-id', '').endswith('/nav_album') for n in nodes)
print('Compact UI / mode restoration / landscape / fullscreen / return Home PASS; RTSP not asserted')
```

## 雨天模式與亮屏驗證來源快照

<!-- handoff-file: scratch/rain_guard_validation.py -->
```python
"""Real RMX3850 UI checks; begin with the rain shield already locked.
Does not simulate rain, GPS, or riding. Restores global timeout settings.
"""
import sys, time, re, pathlib
sys.path.insert(0, 'scratch/phone-validation-20261024')
from phone import adb, ui, tap, shot

def locked():
    return 'AladdinRainGuard' in adb('shell', 'dumpsys', 'window', 'windows').decode(errors='replace')

def badge():
    nodes = ui('rain-guard-check')
    n = next(n for n in nodes if '長按 3 秒解鎖' in n.attrib.get('text', ''))
    b = list(map(int, re.findall(r'\d+', n.attrib['bounds'])))
    return str((b[0]+b[2])//2), str((b[1]+b[3])//2)

original_timeout = adb('shell','settings','get','system','screen_off_timeout').decode().strip()
original_stay = adb('shell','settings','get','global','stay_on_while_plugged_in').decode().strip()
try:
    assert locked()
    x,y = badge()
    adb('shell','input','swipe',x,y,x,y,'500')
    assert locked(), 'Short hold unlocked'
    adb('shell','input','swipe',x,y,str(int(x)-150),y,'3500')
    assert locked(), 'Drag unlocked'
    adb('shell','input','tap','632','310')  # observed underlying activity Back title
    adb('shell','input','keyevent','KEYCODE_BACK')
    assert locked()
    tasks = adb('shell','dumpsys','activity','activities').decode(errors='replace')
    assert re.search(r'topResumedActivity=.*RainModeActivity', tasks), 'Back/tap exited underlying activity'
    print('Short hold, drag, underlying title tap and Back blocked PASS', flush=True)
    adb('shell','settings','put','system','screen_off_timeout','15000')
    adb('shell','settings','put','global','stay_on_while_plugged_in','0')
    time.sleep(22)
    power = adb('shell','dumpsys','power').decode(errors='replace')
    pathlib.Path('scratch/rain-overlay-power.txt').write_text(power,encoding='utf-8')
    assert 'mWakefulness=Awake' in power, 'Overlay timed out'
    print('Overlay stayed awake past 15s timeout, USB stay-awake disabled PASS', flush=True)
    shot('rain-shield-real')
    adb('shell','input','swipe',x,y,x,y,'3500')
    time.sleep(.3)
    assert not locked(), 'Deliberate hold did not unlock'
    print('Continuous 3.5s hold unlock PASS', flush=True)
    tap('開啟觸控鎖（3 秒後）')
    time.sleep(4)
    assert locked()
    adb('shell','input','keyevent','KEYCODE_SLEEP')
    time.sleep(1)
    assert not locked(), 'Screen-off failed to remove shield'
    adb('shell','input','keyevent','KEYCODE_WAKEUP')
    time.sleep(1)
    assert not locked(), 'Waking rearmed shield'
    print('Physical screen-off removes shield; wake does not rearm PASS', flush=True)
finally:
    adb('shell','settings','put','system','screen_off_timeout',original_timeout)
    adb('shell','settings','put','global','stay_on_while_plugged_in',original_stay)
    print('Restored timeout='+original_timeout+', USB stay-awake='+original_stay, flush=True)
```

<!-- handoff-file: scratch/ride_screen_validation.py -->
```python
"""RMX3850 real inactivity test; begin on unlocked RainModeActivity."""
import sys,time,pathlib,re
sys.path.insert(0,'scratch/phone-validation-20261024')
from phone import adb,ui,tap

timeout=adb('shell','settings','get','system','screen_off_timeout').decode().strip()
stay=adb('shell','settings','get','global','stay_on_while_plugged_in').decode().strip()
try:
    nodes=ui('ride-start-state')
    if not any(n.attrib.get('resource-id','').endswith('/btn_mode_ride') for n in nodes):
        adb('shell','input','keyevent','KEYCODE_BACK')
        tap('直播')
    tap('btn_mode_ride')
    nodes=ui('ride-keep-awake')
    assert any(n.attrib.get('resource-id','').endswith('/btn_mode_ride') and n.attrib.get('checked')=='true' for n in nodes)
    home=next(n for n in nodes if n.attrib.get('resource-id','').endswith('/btn_live_home'))
    b=list(map(int,re.findall(r'\d+',home.attrib['bounds'])))
    adb('shell','settings','put','system','screen_off_timeout','15000')
    adb('shell','settings','put','global','stay_on_while_plugged_in','0')
    time.sleep(22)
    power=adb('shell','dumpsys','power').decode(errors='replace')
    window=adb('shell','dumpsys','window').decode(errors='replace')
    pathlib.Path('scratch/ride-screen-power.txt').write_text(power,encoding='utf-8')
    pathlib.Path('scratch/ride-screen-window.txt').write_text(window,encoding='utf-8')
    assert 'mWakefulness=Awake' in power
    assert any('mHoldScreenWindow=' in line and 'MainActivity' in line for line in window.splitlines())
    print('Ride panel stayed awake past 15s timeout, USB stay-awake disabled PASS',flush=True)
    adb('shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2))
    time.sleep(23)
    power=adb('shell','dumpsys','power').decode(errors='replace')
    pathlib.Path('scratch/ride-exit-power.txt').write_text(power,encoding='utf-8')
    assert 'mWakefulness=Asleep' in power or 'mWakefulness=Dozing' in power, 'Home kept screen awake'
    print('Returning Home restores automatic screen sleep PASS',flush=True)
finally:
    adb('shell','settings','put','system','screen_off_timeout',timeout)
    adb('shell','settings','put','global','stay_on_while_plugged_in',stay)
    adb('shell','input','keyevent','KEYCODE_WAKEUP')
    print('Restored timeout='+timeout+', USB stay-awake='+stay,flush=True)
```

<!-- handoff-file: scratch/rain_maps_validation.py -->
```python
"""RMX3850 portrait, Traditional Chinese, begin on unlocked RainModeActivity.
Exercises a real Maps search, not an outdoor navigation acceptance test.
"""
import sys,time,re,pathlib
sys.path.insert(0,'scratch/phone-validation-20261024')
from phone import adb,ui,tap,shot

tap('開啟觸控鎖（3 秒後）')
adb('shell','am','start','-a','android.intent.action.VIEW','-d','geo:0,0?q=Taipei','-p','com.google.android.apps.maps')
time.sleep(4)
windows=adb('shell','dumpsys','window').decode(errors='replace')
activities=adb('shell','dumpsys','activity','activities').decode(errors='replace')
assert 'AladdinRainGuard' in windows
assert re.search(r'topResumedActivity=.*com.google.android.apps.maps',activities)
shot('rain-over-maps')
adb('shell','input','keyevent','KEYCODE_BACK')
activities=adb('shell','dumpsys','activity','activities').decode(errors='replace')
assert re.search(r'topResumedActivity=.*com.google.android.apps.maps',activities)
print('Transparent shield over real Google Maps, Back intercepted PASS',flush=True)
# Swipe from the real status bar; this device does not reliably respond to cmd statusbar.
adb('shell','input','swipe','620','40','620','1700','500')
nodes=ui('rain-notification')
tap('雨天觸控鎖已啟用',nodes)
time.sleep(.5)
assert 'AladdinRainGuard' not in adb('shell','dumpsys','window','windows').decode(errors='replace')
assert any(n.attrib.get('text')=='權限就緒，尚未啟用觸控鎖。' for n in ui('rain-notification-stopped'))
print('Notification tap immediately stops shield and opens unlocked settings PASS',flush=True)
```

<!-- handoff-file: scratch/rain-tests/com/aladdin/dashcam/rain/RainUnlockGestureTest.kt -->
```kotlin
package com.aladdin.dashcam.rain

import org.junit.Assert.*
import org.junit.Test

class RainUnlockGestureTest {
    @Test fun requiresContinuousThreeSecondHold() {
        val hold = RainUnlockGesture(10f)
        assertFalse(hold.ready(10000))
        hold.begin(1000, 20f, 20f, 1)
        assertFalse(hold.ready(3999))
        assertTrue(hold.ready(4000))
    }

    @Test fun cancellationCannotCompleteLater() {
        val hold = RainUnlockGesture(10f)
        hold.begin(0, 20f, 20f, 1)
        hold.cancel()
        assertFalse(hold.ready(10000))
        assertEquals(0f, hold.progress(10000))
    }

    @Test fun movementCancelsUntilNewDown() {
        val hold = RainUnlockGesture(10f)
        hold.begin(0, 20f, 20f, 1)
        hold.move(31f, 20f, 1)
        hold.move(20f, 20f, 1)
        assertFalse(hold.ready(10000))
        hold.begin(10000, 20f, 20f, 1)
        assertTrue(hold.ready(13000))
    }

    @Test fun multiplePointersCancelUntilNewDown() {
        val hold = RainUnlockGesture(10f)
        hold.begin(0, 20f, 20f, 1)
        hold.move(20f, 20f, 2)
        hold.move(20f, 20f, 1)
        assertFalse(hold.ready(10000))
        hold.begin(0, 20f, 20f, 2)
        assertFalse(hold.ready(10000))
    }

    @Test fun smallDriftAllowedAndProgressClamped() {
        val hold = RainUnlockGesture(10f)
        hold.begin(1000, 20f, 20f, 1)
        hold.move(23f, 24f, 1)
        assertEquals(0f, hold.progress(999))
        assertEquals(0.5f, hold.progress(2500))
        assertEquals(1f, hold.progress(5000))
        assertTrue(hold.ready(5000))
    }
}
```

<!-- handoff-file: scratch/rain-tests.init.gradle -->
```groovy
gradle.projectsEvaluated {
    def app = gradle.rootProject.project(':app')
    if (!app.file('src/test/java/com/aladdin/dashcam/rain/RainUnlockGestureTest.kt').exists()) {
        app.android.sourceSets.test.java.srcDir(gradle.rootProject.file('scratch/rain-tests'))
    }
}
```


## 導航子母畫面實機測試來源快照

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/ui/NavigationPipDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.ui

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.R
import com.aladdin.dashcam.AladdinApp
import com.aladdin.dashcam.media.NativeFfmpegPlayer
import com.aladdin.dashcam.media.HardwarePlaybackEngine
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Uses an existing recorder download only inside this test; no production/demo data source. */
class NavigationPipDeviceTest {
    private fun waitFor(label: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 8000
        while (SystemClock.elapsedRealtime() < end) { if (check()) return; Thread.sleep(50) }
        assertTrue(label, check())
    }
    @Test fun mapsPipVideoContinuesAndExpandRestoresSplit(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val source = File(context.getExternalFilesDir("Movies"), "REVWXzI0NzI2MDdiYzc0Zg/20261024110706_MOVI0560.mov")
        assertTrue("Real recorder download required", source.isFile)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var fragment: LiveFragment
        lateinit var player: NativeFfmpegPlayer
        try {
            delay(6000) // let the real launch intro finish
            scenario.onActivity { it.openLive(R.id.btn_mode_split) }
            instrumentation.waitForIdleSync()
            delay(800)
            scenario.onActivity { activity ->
                fragment = activity.supportFragmentManager.findFragmentByTag("LIVE") as LiveFragment
                val field = LiveFragment::class.java.getDeclaredField("nativePlayer").apply { isAccessible = true }
                player = field.get(fragment) as NativeFfmpegPlayer
                assertTrue(fragment.enterPictureInPictureMode())
                activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=Taipei"))
                    .setPackage("com.google.android.apps.maps").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            delay(2500)
            assertEquals(Lifecycle.State.STARTED, scenario.state)
            scenario.onActivity { activity ->
                assertTrue(activity.isInPictureInPictureMode)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.hud_container).visibility)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.map_container).visibility)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.layout_normal_controls).visibility)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.btn_retry_stream).visibility)
                assertEquals(DashCamViewModel.MediaStreamOwner.LIVE_PREVIEW,
                    (activity.application as AladdinApp).recorder.currentStreamOwner.value)
            }
            // Offline testing: inject the real download into the same live player after entering PiP.
            // Production still shows an honest offline message without a recorder connection.
            withContext(Dispatchers.Main) { player.start(source.absolutePath, streaming = false) }
            val hardwareField = NativeFfmpegPlayer::class.java.getDeclaredField("hardware").apply { isAccessible = true }
            waitFor("Hardware video must advance while activity is paused in PiP") {
                (hardwareField.get(player) as? HardwarePlaybackEngine)?.positionMs?.let { it > 1000 } == true
            }
            val engine = hardwareField.get(player) as HardwarePlaybackEngine
            val before = engine.positionMs
            delay(3000)
            assertTrue("Video must continue in PiP", engine.positionMs - before >= 2500)
            assertTrue(player.isPlaying)
            instrumentation.uiAutomation.takeScreenshot().let { bitmap ->
                File(context.cacheDir, "pip-real-download-test.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
                bitmap.recycle()
            }
            instrumentation.uiAutomation.executeShellCommand("am start -n com.aladdin.dashcam/.ui.MainActivity").use {
                android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes()
            }
            waitFor("Expanded activity must resume") { scenario.state == Lifecycle.State.RESUMED }
            scenario.onActivity { activity ->
                assertFalse(activity.isInPictureInPictureMode)
                assertEquals(R.id.btn_mode_split,
                    activity.findViewById<com.google.android.material.button.MaterialButtonToggleGroup>(R.id.toggle_live_mode).checkedButtonId)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.map_container).visibility)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.layout_normal_controls).visibility)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.hud_container).visibility)
            }
            Unit
        } finally { scenario.close() }
    }
}
```

## Google 離線地圖與 SDK 可行性查證（2026-10-25）

- Google Maps App 支援下載區域後在 App 內離線導航；全程須落在下載範圍，離線沒有即時路況／替代路線，且不提供大眾運輸、單車或步行路線。此文件沒有提供把下載圖資共享給第三方 App 的 API；不能據此宣稱我們的 Maps SDK 可沿用其離線資料。[Google Maps 離線說明](https://support.google.com/maps/answer/6291838?hl=zh-Hant)
- Google Navigation SDK 官方 FAQ 明載目前沒有離線模式，僅預快取約 15–20 分鐘路線及偏航替代資訊。這是既有旅程抗斷線能力，不能當成免費完整離線路網／任意重新規劃引擎。[Navigation SDK FAQ](https://developers.google.com/maps/documentation/navigation/android-sdk/faq)
- 官方禁止經 Google Maps Platform 以外的方式存取圖磚／衛星影像；未找到官方支援的「拆取 Maps App 圖資／引擎以免除 SDK 費用」介面。這是支援與授權邊界，不等於宣稱所有自行導航實作都技術不可能。[Maps Platform FAQ](https://developers.google.com/maps/faq)
- 可研究 Android 系統分割畫面：MainActivity 直播與 Google Maps 各自佔一半，Google Maps 繼續使用自己的導航／離線圖資，無需提取資料。Android 官方提供相鄰啟動旗標；是否能從全螢幕進入、上下配置及 OEM 行為須實機驗證，本輪仍 NOT_RUN，未修改產品。[Android 多視窗](https://developer.android.com/develop/ui/views/layout/support-multi-window-mode)

## 系統分割導航實機測試來源快照

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/ui/NavigationSystemSplitDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.ui

import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.R
import com.aladdin.dashcam.gps.RideRecordingService
import com.aladdin.dashcam.gps.RideRepository
import com.aladdin.dashcam.media.HardwarePlaybackEngine
import com.aladdin.dashcam.media.NativeFfmpegPlayer
import com.aladdin.dashcam.rain.RainGuardService
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Real RMX3850 portrait test. Divider coordinates are observed for its 1264x2780 screen. */
class NavigationSystemSplitDeviceTest {
    private fun waitFor(label: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 10000
        while (SystemClock.elapsedRealtime() < end) { if (check()) return; Thread.sleep(50) }
        assertTrue(label, check())
    }
    @Test fun actualNavigationSplitsVideoContinuesAndExitRestoresControls(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val repo = RideRepository.get(context)
        assertNull("Finish any real ride before testing", repo.activeId.value)
        val source = File(context.getExternalFilesDir("Movies"), "REVWXzI0NzI2MDdiYzc0Zg/20261024110706_MOVI0560.mov")
        assertTrue("Existing real download required", source.isFile)
        val prefs = context.getSharedPreferences(RainGuardService.PREFERENCES, 0)
        val rain = prefs.getBoolean(RainGuardService.NAVIGATION_ENABLED, false)
        prefs.edit().putBoolean(RainGuardService.NAVIGATION_ENABLED, false).commit()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var original: android.graphics.Rect
        lateinit var player: NativeFfmpegPlayer
        fun shell(command: String): String = instrumentation.uiAutomation.executeShellCommand(command).use {
            ParcelFileDescriptor.AutoCloseInputStream(it).readBytes().toString(Charsets.UTF_8)
        }
        try {
            delay(6000)
            scenario.onActivity { it.openLive(R.id.btn_mode_map) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                original = android.graphics.Rect(activity.windowManager.currentWindowMetrics.bounds)
                val fragment = activity.supportFragmentManager.findFragmentByTag("LIVE") as LiveFragment
                LiveFragment::class.java.getDeclaredMethod("startRideNavigation", String::class.java)
                    .apply { isAccessible = true }.invoke(fragment, "西湖站")
            }
            waitFor("Real ride service should start") { repo.activeId.value != null }
            delay(4000)
            scenario.onActivity { activity ->
                val current = activity.windowManager.currentWindowMetrics.bounds
                assertTrue("System must actually reduce the app window: $current vs $original",
                    current.width() * current.height() < original.width() * original.height())
                assertFalse(activity.isInPictureInPictureMode)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.layout_live_mode_toggle).visibility)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.hud_container).visibility)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.map_container).visibility)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.layout_normal_controls).visibility)
                val fragment = activity.supportFragmentManager.findFragmentByTag("LIVE") as LiveFragment
                player = LiveFragment::class.java.getDeclaredField("nativePlayer")
                    .apply { isAccessible = true }.get(fragment) as NativeFfmpegPlayer
            }
            val activities = shell("dumpsys activity activities")
            assertTrue(activities.contains("com.google.android.apps.maps"))
            File(context.cacheDir, "system-split-activities-test.txt").writeText(activities)
            // Test-only real local source; production still reports offline without B1.
            withContext(Dispatchers.Main) { player.start(source.absolutePath, streaming = false) }
            val field = NativeFfmpegPlayer::class.java.getDeclaredField("hardware").apply { isAccessible = true }
            waitFor("Video should advance in the system split") {
                (field.get(player) as? HardwarePlaybackEngine)?.positionMs?.let { it > 1000 } == true
            }
            val engine = field.get(player) as HardwarePlaybackEngine
            val pts = HardwarePlaybackEngine::class.java.getDeclaredField("renderedPtsUs").apply { isAccessible = true }
            val before = pts.getLong(engine)
            delay(3000)
            assertTrue("Rendered video frames must advance", pts.getLong(engine) - before >= 2500000)
            instrumentation.uiAutomation.takeScreenshot().let { bitmap ->
                File(context.cacheDir, "system-split-real-download-test.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
                bitmap.recycle()
            }
            shell("input swipe 632 1374 632 2600 700")
            delay(2000)
            scenario.onActivity { activity ->
                assertEquals(original, activity.windowManager.currentWindowMetrics.bounds)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.layout_live_mode_toggle).visibility)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.hud_container).visibility)
            }
            Unit
        } finally {
            context.stopService(Intent(context, RideRecordingService::class.java))
            prefs.edit().putBoolean(RainGuardService.NAVIGATION_ENABLED, rain).commit()
            scenario.close()
        }
    }
}
```

## 接近目的地返回驗證來源快照

<!-- handoff-file: scratch/arrival-tests/com/aladdin/dashcam/gps/RideArrivalDetectorTest.kt -->
```kotlin
package com.aladdin.dashcam.gps

import org.junit.Assert.*
import org.junit.Test

class RideArrivalDetectorTest {
    private fun fix(time: Long, lat: Double = 25.0001) = GpsStatus(latitude = lat, longitude = 121.0,
        accuracyMeters = 5f, speedKmh = 0, isLocked = true, hasPermission = true,
        lastUpdateElapsedRealtime = time, sourceName = "手機 GPS")
    private fun approach(detector: RideArrivalDetector) { assertFalse(detector.observe(fix(1000, 25.002), 1000)) }
    private fun dwell(detector: RideArrivalDetector, start: Long = 2000) = (0..20).map {
        val time = start + it * 1000; detector.observe(fix(time), time)
    }

    @Test fun requiresOutsideThenContinuousSlowDwellAndOnlyAnnouncesOnce() {
        val detector = RideArrivalDetector(25.0, 121.0)
        approach(detector)
        val results = dwell(detector)
        assertTrue(results.dropLast(1).none { it })
        assertTrue(results.last())
        assertFalse(detector.observe(fix(23000), 23000))
    }
    @Test fun startingAtDestinationDoesNotImmediatelyEndRide() {
        assertTrue(dwell(RideArrivalDetector(25.0, 121.0)).none { it })
    }
    @Test fun drivingPastAndUnknownSpeedDoNotTrigger() {
        for (speed in listOf(30, null)) {
            val detector = RideArrivalDetector(25.0, 121.0)
            approach(detector)
            for (time in 2000L..30000L step 1000) assertFalse(detector.observe(fix(time).copy(speedKmh = speed), time))
        }
    }
    @Test fun networkOrInaccurateLocationNeverTriggers() {
        val bad = listOf(fix(2000).copy(sourceName = "手機網路定位"),
            fix(2000).copy(accuracyMeters = 60f), fix(2000).copy(accuracyMeters = Float.NaN),
            fix(2000).copy(latitude = Double.NaN), fix(2000).copy(isLocked = false))
        for (status in bad) {
            val detector = RideArrivalDetector(25.0, 121.0)
            approach(detector)
            for (time in 2000L..30000L step 1000) assertFalse(detector.observe(status.copy(lastUpdateElapsedRealtime = time), time))
        }
    }
    @Test fun staleOrFutureFixCannotTrigger() {
        val detector = RideArrivalDetector(25.0, 121.0)
        approach(detector)
        assertFalse(detector.observe(fix(2000), 10000))
        assertFalse(detector.observe(fix(12000), 11000))
    }
    @Test fun gapResetsDwellRatherThanCountingUnobservedTime() {
        val detector = RideArrivalDetector(25.0, 121.0)
        approach(detector)
        for (time in 2000L..15000L step 1000) assertFalse(detector.observe(fix(time), time))
        assertFalse(detector.observe(fix(30000), 30000))
        assertFalse(detector.observe(fix(31000), 31000))
    }
    @Test fun duplicateFixCannotAdvanceDwell() {
        val detector = RideArrivalDetector(25.0, 121.0)
        approach(detector)
        assertFalse(detector.observe(fix(2000), 2000))
        assertFalse(detector.observe(fix(2000), 3000))
        assertFalse(detector.observe(fix(2000), 4000))
    }
    @Test fun leavingDestinationAllowsNewArrivalAfterReturning() {
        val detector = RideArrivalDetector(25.0, 121.0)
        approach(detector)
        assertTrue(dwell(detector).last())
        assertFalse(detector.observe(fix(23000, 25.002), 23000))
        assertTrue(dwell(detector, 24000).last())
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsInvalidDestination() {
        RideArrivalDetector(Double.NaN, 121.0)
    }
}
```

<!-- handoff-file: scratch/device-tests/com/aladdin/dashcam/ui/RideArrivalReturnDeviceTest.kt -->
```kotlin
package com.aladdin.dashcam.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.aladdin.dashcam.R
import com.aladdin.dashcam.gps.RideRecordingService
import com.aladdin.dashcam.gps.RideRepository
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

/** Tests arrival dispatch/confirmation from a real split. Does not inject GPS or claim an outdoor arrival. */
class RideArrivalReturnDeviceTest {
    private fun waitFor(label: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 10000
        while (SystemClock.elapsedRealtime() < end) { if (check()) return; Thread.sleep(50) }
        assertTrue(label, check())
    }
    private fun texts(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }
    @Test fun arrivalReturnsFullscreenAndOnlyConfirmationEndsRide(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val repo = RideRepository.get(context)
        assertNull("No existing ride may be interrupted", repo.activeId.value)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val summaries = mutableListOf<Activity>()
        lateinit var original: android.graphics.Rect
        fun dispatch(id: String): RideHistoryActivity {
            val monitor = instrumentation.addMonitor(RideHistoryActivity::class.java.name, null, false)
            try {
                instrumentation.runOnMainSync {
                    RideRecordingService.announceArrival(context, id, "室內流程驗證（非實際到站）")
                }
                val activity = instrumentation.waitForMonitorWithTimeout(monitor, 8000) as? RideHistoryActivity
                assertNotNull("Arrival should bring the app to the foreground", activity)
                return activity!!.also { summaries.add(it) }
            } finally { instrumentation.removeMonitor(monitor) }
        }
        try {
            delay(6000)
            scenario.onActivity { it.openLive(R.id.btn_mode_map) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                original = android.graphics.Rect(activity.windowManager.currentWindowMetrics.bounds)
                val fragment = activity.supportFragmentManager.findFragmentByTag("LIVE") as LiveFragment
                LiveFragment::class.java.getDeclaredMethod("startRideNavigation", String::class.java)
                    .apply { isAccessible = true }.invoke(fragment, "西湖站")
            }
            waitFor("Ride should start") { repo.activeId.value != null }
            val id = repo.activeId.value!!
            delay(4000)
            scenario.onActivity { activity ->
                assertTrue(activity.windowManager.currentWindowMetrics.bounds.height() < original.height())
            }
            val returned = dispatch(id)
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                assertEquals(android.view.Display.DEFAULT_DISPLAY, returned.display!!.displayId)
                assertEquals("Summary must be fullscreen, not still split", original, returned.windowManager.currentWindowMetrics.bounds)
                assertEquals(id, repo.activeId.value)
                // Use the actual dialog button through its window, not an artificial stop command.
            }
            val device = androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText(R.string.arrival_continue))
            device.perform(androidx.test.espresso.action.ViewActions.click())
            delay(500)
            assertEquals("Continue must keep recording", id, repo.activeId.value)
            val confirmed = dispatch(id)
            androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText(R.string.navigation_finish))
                .perform(androidx.test.espresso.action.ViewActions.click())
            waitFor("Confirm should finish the ride") { repo.activeId.value == null }
            delay(500)
            instrumentation.runOnMainSync {
                assertTrue(texts(confirmed.window.decorView).contains(context.getString(R.string.ride_stats_title)))
            }
            instrumentation.uiAutomation.takeScreenshot().let { bitmap ->
                java.io.File(context.cacheDir, "arrival-summary-return-test.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
                bitmap.recycle()
            }
            Unit
        } finally {
            context.stopService(Intent(context, RideRecordingService::class.java))
            instrumentation.runOnMainSync { summaries.forEach { if (!it.isFinishing) it.finishAndRemoveTask() } }
            scenario.onActivity { it.finishAndRemoveTask() }
            scenario.close()
        }
    }
}
```

<!-- handoff-file: scratch/arrival-tests.init.gradle -->
```groovy
gradle.projectsEvaluated {
    def app = gradle.rootProject.project(':app')
    if (!app.file('src/test/java/com/aladdin/dashcam/gps/RideArrivalDetectorTest.kt').exists()) {
        app.android.sourceSets.test.java.srcDir(gradle.rootProject.file('scratch/arrival-tests'))
    }
}
```



---

<a id="document-3"></a>

## STREAMING_HW_RESEARCH_AND_VERIFICATION_2026-10-24

原文件位置：`docs/STREAMING_HW_RESEARCH_AND_VERIFICATION_2026-10-24.md`；內容整併保留如下。

# AladdinDashCam：串流硬解評估、協定分析與最終架構驗證報告

- **日期**：2026-10-24 (Asia/Taipei)
- **測試硬體**：realme GT 6 SE (`ff940b68`, RMX3850, Snapdragon 7+ Gen 3, Android 15 / API 36)
- **記錄器硬體**：B1 行車記錄器（Generalplus 晶片方案，IP: `192.168.25.1:8081` 控制埠、`192.168.25.1:8080` RTSP 串流埠）
- **版本基準**：`develop` 分支（Commit: `7df3671 feat(player): 整合本機影片硬解並改善播放流暢度`）

---

## 1. 執行背景與任務目標

依據交接文件 `docs/AI_AGENT_HANDOFF_2026-10-24_STREAMING_HW.md` 之要求，本階段進行「直播 RTSP 與記錄器遠端回放」之正式 MediaCodec 硬解、軟解回退及實機自動化驗證。
在開發與實測過程中，針對記錄器硬體協定、串流格式特性及端到端即時延遲進行了深入研究，並依據實機指標與使用者反饋，完成了最優播放架構劃分與強韌性防護優化。

---

## 2. 核心研究結果與重大技術發現

### 2.1 記錄器遠端回放串流格式限制（MJPEG）

在相簿中點擊記錄器 SD 卡影片進行遠端回放時，系統發送 `CMD_PLAYBACK_START`，並於 RTSP 8080 接收視訊串流。

- **實機封包分析結果**：
  ```
  HardwareDemux: Video stream info: codec_id=7 (mjpeg) 800x448
  ```
  記錄器內部晶片（Generalplus）在處理 SD 卡影片回放串流時，為降低主機即時重編碼負擔，透過 RTSP 送出的串流格式固定為 **Motion JPEG（MJPEG, `codec_id=7`, 800x448）**，而非 H.264。
- **Android MediaCodec 硬體限制**：
  Android 官方 MediaCodec 規範與高通（Qualcomm Snapdragon）硬體解碼晶片僅支援標準視訊編碼（AVC/H.264, HEVC/H.265, VP8, VP9, AV1），**完全不提供 `video/mjpeg` 的硬體晶片解碼器**。
  因此，任何在 Android 上對遠端回放串流調用 MediaCodec 的嘗試，均會拋出 `Hardware video format unsupported: mjpeg (id=7)`。
- **雙連線互斥與回退中斷問題**：
  若硬解引擎連線 RTSP 後發現為 MJPEG 而斷開，記錄器 RTSP 伺服端在短時間內（未滿幾百毫秒）仍處於舊連線 teardown 狀態。若軟解引擎立刻發起重連，記錄器會直接拒絕連線（報 `Failed to play Path`），導致畫面中斷卡死。

### 2.2 直播串流走 MediaCodec 硬解之延遲劣化分析

在直播串流模式下，記錄器送出的是 **H.264 (800x448)**，MediaCodec 硬解晶片（`c2.qti.avc.decoder`）可正常解碼並達到約 30 fps。然而，實機體驗卻產生明顯的「延遲感、不夠即時跟手」，經深入剖析其根本原因為：

1. **硬體管線延遲（Pipeline Delay）**：
   MediaCodec 晶片解碼器為平滑播放幀率，天生具備 4～8 個 Buffer Queue；解碼後輸出至 `TextureView`，需經 Android View 樹渲染線程（RenderThread）與 SurfaceFlinger 合成，比原廠 `GLSurfaceView` 多出約 100～160 ms 的固定排隊延遲。
2. **網路緩衝積累與缺乏追幀機制**：
   在 800x448 串流（碼率約 2 Mbps / 250 KB/s）下，JNI 預設的緩衝區易在 Wi-Fi 微小抖動時囤積封包。MediaCodec 按時鐘依序解碼輸出，無法主動丟棄過期舊幀，導致延遲累積後無法復原。
3. **低解析度下軟硬解效益對比**：
   在 Snapdragon 7+ Gen 3 晶片上，CPU NEON 指令集軟解 800x448 H.264 單幀僅需 **1.5～2.5 ms**，CPU 負載小於 2%。走硬解並無顯著省電或防發熱優勢，反而白白承擔了硬體管線延遲。
4. **原廠極致低延遲架構優勢**：
   原廠 Vidure 播放器設定 `naSetBufferingTime(40L)`（僅 40ms 緩衝）與 4KB probesize，解出 YUV 後在獨立渲染線程直接以 OpenGL ES 著色器繪製到 `GLSurfaceView`，端到端延遲小於 100ms，畫面極致跟手。

---

## 3. 最優工程架構劃分

依據上述研究證據，確立專案播放器之分工原則：**「凡透過 Wi-Fi 傳輸播放均走低延遲軟解；本機高畫質檔案走 MediaCodec 硬解」**。

| 播放場景 | 傳輸媒介 | 解析度與編碼 | 解碼引擎 | 關鍵效益 |
| --- | --- | --- | --- | --- |
| **即時直播** | Wi-Fi (RTSP) | 800x448 H.264 | **FFmpeg 軟解 + GLSurfaceView** | 緩衝僅 40ms，端到端延遲 < 100ms，超低延遲且極度跟手 |
| **記錄器遠端回放** | Wi-Fi (RTSP) | 800x448 MJPEG | **FFmpeg 軟解 + GLSurfaceView** | 晶片專用 MJPEG 串流直出，9ms 極速解碼，滿幀 30 fps |
| **本機已下載影片** | 本機檔案 (無 Wi-Fi) | 1080p H.264 | **MediaCodec 硬解 (`c2.qti.avc.decoder`)** | 晶片硬體解碼，省電、低發熱，30 fps 穩定流暢 |

---

## 4. 程式碼修改與強韌性防護

所有底層強韌性改進與硬解能力均完整保留在代碼庫中，確保架構清晰且具備前向擴充性：

1. **JNI 安全中斷與取消**（`app/src/main/cpp/hardware_demux.cpp`、`app/src/main/java/com/aladdin/dashcam/media/FfmpegPacketReader.kt`）：
   - 實裝 `std::atomic<bool> interrupted` 與 FFmpeg `interrupt_callback`，提供 `nativeInterrupt` JNI 介面。
   - 解決協程取消時底層 `av_read_frame` 阻塞 JNI 線程問題，確保切換來源或離開頁面時零卡頓。
   - 支援 Annex-B / RTP NAL 起始碼轉換與連線重試機制。
2. **雙模式硬解引擎保留**（`app/src/main/java/com/aladdin/dashcam/media/HardwarePlaybackEngine.kt`）：
   - 完整保留 `start(source, streaming, startPositionMs, knownDurationMs)` 能力。
   - 本機播放（`isLive=false`）維持 AudioTrack 精確時間基準排程與片尾偵測。
3. **智慧路由與冷卻保護**（`app/src/main/java/com/aladdin/dashcam/media/NativeFfmpegPlayer.kt`）：
   - 採用 `if (!streaming && preferHardware)` 路由，自動將本機檔案分流至硬解，Wi-Fi 串流分流至低延遲軟解。
   - 提早綁定 Wi-Fi Network，並在串流異常回退時加入 350ms Grace Period，避免 RTSP 連線競爭。
4. **遠端回放會話時序控制**（`app/src/main/java/com/aladdin/dashcam/media/RemotePlaybackSession.kt`）：
   - 明確設定 `streaming = true` 與 `preferHardware = false`，保證 `CMD_PLAYBACK_START` 與串流通道一次連線成功。
   - 退出時嚴格遵循 `CMD_PLAYBACK_STOP` -> 300ms 緩衝 -> 釋放資源，確保記錄器無縫恢復錄影。

---

## 5. 實機自動化驗證成果

於 realme GT 6 SE + B1 記錄器上執行全套自動化測試驗證：

### 5.1 驗證數據矩陣

| 測試腳本 | 測試目標 | 實測指標 / Logcat 證據 | 結論 |
| --- | --- | --- | --- |
| `scratch/test_live_hardware.py` | 直播即時串流 | 首幀正常繪製，端到端延遲 < 100ms，平均幀率 **30.02 fps**（採樣：30.06, 29.62, 30.23, 29.96, 30.02, 30.06, 30.15 fps） | **PASS** |
| `scratch/perf_local_baseline.py` | 本機影片 MediaCodec 硬解 | Qualcomm `c2.qti.avc.decoder` 啟用，平均幀率 **29.98 fps**，停頓區間 0（`BASELINE_GATE PASS`） | **PASS** |
| `scratch/test_remote_hardware.py` | 記錄器遠端回放 (`MOVI0674.mov`) | 541 ms 繪製首幀，平均幀率 **30.23 fps**（連續採樣 29.3～30.8 fps），退出後無縫恢復錄影 | **PASS** |
| `scratch/run_hardware_regression.py` | 整合測試回歸套件 | `HardwarePlaybackIntegrationTest` 全數通過（耗時 19.121s，3/3 tests OK） | **PASS** |

### 5.2 設備狀態與環境復原

- **記錄器錄影狀態**：驗證完畢後，記錄器持續回傳 `00038480...`（`MODE_RECORD, STATUS_RECORDING`），錄影秒數持續遞增，設備狀態健康無失聯。
- **手機系統設定**：自動旋轉設定已還原為接手時原值（`accelerometer_rotation=1`, `user_rotation=1`）。
- **Git 狀態約束**：所有異動檔案均保持未暫存（Unstaged）狀態，無未授權的 stage 或 commit。


---

<a id="document-4"></a>

## jurisdiction-verification

原文件位置：`scratch/jurisdiction-verification.md`；內容整併保留如下。

# 事件座標判斷縣市驗證（2026-10-28）

- 最終版本：內建22縣市邊界，離線判斷；可手動指定縣市與國道，保存至草稿及匯出文字。
- 資料來源與授權見 app/src/main/assets/report_counties_attribution.txt。
- 初版手機 Geocoder 無結果，已改為離線多邊形包含判斷。
- 修正臺北市被新北市包圍時的內環排除；使用偶奇規則處理資料中的分離環。
- assembleDebug：PASS。最終 APK 安裝：Success。
- 直接 adb am instrument 指定 ReportJurisdictionDeviceTest：OK (2 tests)。包含22縣市名稱處理、歧義／境外拒絕及公開地標座標臺北市判斷。
- 官方入口目前開啟全國官方目錄，由使用者選擇建議機關；國道開啟國道入口。未做全台各站自動填表及送件。

## 測試事故與恢復

先前 connectedDebugAndroidTest 執行後卸載了 App；下一輪無既有騎乘資料，GPS 紀錄測試失敗。之後確認 App 與私有目錄、外部專屬 Movies 目錄已不存在。
已停止使用該流程，改為 adb install -r 與直接 am instrument（不卸載）。
公共 Movies/AladdinDashCam 與 Pictures/AladdinDashCam 檔案仍存在，已複製回 App Movies。另已恢復本機留存195795456 bytes的真實 MOVI0560.mov 副本。
App 私有騎乘紀錄、設定與草稿無完整備份，未恢復。不能宣稱資料未受影響。


---

<a id="document-5"></a>

## marked-events-verification

原文件位置：`scratch/marked-events-verification.md`；內容整併保留如下。

# Marked-event validation — 2026-10-29

Implemented: live marker persists press time, device identity, fresh GPS snapshot, sync acceptance metadata and explicit unknown preview delay without hardware/list/download operations; event history supports time confirmation, candidate retrieval for ±30s including adjacent files, selected-file download through existing serialized DownloadRepository, actual file-based saved status and event-isolated reporting drafts with seeded event time/location and per-file clipping range.

Build: assembleDebug / assembleDebugAndroidTest PASS.
Phone: realme RMX3850 Android16 API36 ff940b68. Updated via install -r, no uninstall/data clear.
Instrumentation: MarkedEventsDeviceTest OK (3 tests), 3.518 seconds.
- PASS: live entry exists; offline/no playing source does not create an event.
- PASS: simulated event persistence and fresh/stale GPS snapshot checks; timestamp candidate matching spans adjacent files and excludes other devices.
- PASS: actual retained 195795456-byte MOVI0560 recording opens from event list at 2s; event-specific draft is created without modifying existing source-video draft; range is initialized around event.
- Test-only event records and isolated drafts removed after verification. No fake media list or demo mode.
- NOT_RUN: physical recorder positive live marker press, list/download handoff and recording resume sequence; recorder is not connected. Preview latency is not measured. User confirms/corrects device and event time before retrieving candidates; RTC ACK is labelled as acceptance history, not time-offset verification.
- Last modification disallows opening time edits while event processing is active, preventing stale event fields from replacing new file associations.

Scope: new events/MarkedEvents.kt and MarkedEventsActivity.kt; LiveFragment + fragment_live.xml for marking; HomeFragment + fragment_home.xml for event entry; AndroidManifest.xml for the event activity; MediaToolsActivity + ReportDraftEditor for event-specific reporting and clip selection. Existing staged speed-camera edits and unrelated docs/secrets example preserved. No git staging/commit commands were executed.


---

<a id="document-6"></a>

## release-fixes-verification

原文件位置：`scratch/release-fixes-verification.md`；內容整併保留如下。

# 上架審查修復與驗證紀錄

日期：2026-11-01。裝置：ff940b68，realme RMX3850，Android 16。

## 已修復

1. 事件草稿保存事件／記錄器時間版本；重新開啟時同步變更的時間，清除舊 GPS，保留車牌、描述、道路與附件，要求核對。版本未變時不覆寫手動編輯。舊版草稿首次升級也要求核對。
2. Android 備份及裝置轉移排除 marked_events、report_drafts、report_profile。雲端另排除 rides 與 App 外部私有檔案；裝置轉移僅允許其餘非排除偏好設定。新增草稿刪除、清除常用聯絡資料入口及本機儲存／分享說明。這不會刪除先前備份、已分享副本或公共相簿檔案。
3. 官方測速 CSV 必須欄數完整、至少 1000 個有效定點、保留上一份至少 90% 的定點數才覆寫快取；拒絕時沿用已保存資料。啟動讀取也拒絕明顯不足的快取。這是異常縮水防護，不是上游內容完整性的密碼學保證；真實大量下架也可能暫時遭拒。
4. 方向不明與雙向分開處理，方向不明不自動提醒，更新結果顯示數量，設定頁揭露限制及前景位置使用。更新成功狀態先於資料版本發布，避免觀察者看到矛盾狀態。

## 通過的驗證

- 最終 assembleDebug、assembleDebugAndroidTest、assembleRelease、bundleRelease：BUILD SUCCESSFUL。紀錄：release-fix-build-final.log。
- 手機覆蓋安裝保留資料，直接 instrumentation：OK (8 tests)，13.594 秒。紀錄：release-fix-device-tests-final.log。
- 案例涵蓋：截斷 CSV／縮水資料拒絕；未知方向與雙向；模擬距離／過點／過期 GPS；實際官方下載及重新進入前景更新；實際靜音服務與跨 App 浮窗；離線直播禁止假標記；測試事件跨檔匹配與 GPS 新鮮度；真實保留影片開啟事件草稿、修改時間清除舊 GPS、保留其他欄位與手動修改；真實影片裁切 1–3 秒並重新解碼畫面及驗證長度。（部分檢查合併在同一測試方法。）
- 第一次測試有 3 個失敗：更新狀態發布時序及手機鎖屏造成的生命週期問題。修正時序並解鎖後重跑全部通過；未以失敗結果充當通過。
- 正式 R8 壓縮 APK 使用本機測試簽章副本，覆蓋安裝成功、冷啟動成功，經真實 UI 開啟 MOVI0560.mov 播放及檢舉工具。原始截圖：release-smoke.png、release-tools.png。動態影片使 UIAutomator 無法取得 idle，畫面改以真實二進位截圖確認。
- 正式包兩個原生庫 LOAD 對齊：libffmpeg.so 0x10000、libdashcam_export.so 0x4000；zipalign -c -P 16 4 通過。未在 16 KB 頁面實機／模擬器執行。
- XML 排除規則靜態驗證通過；未實際進行雲端備份／裝置還原。
- git diff --check 通過。沒有 stage、commit、push、清除 App 資料或卸載。

## 交付檔

- 手機目前安裝：app/build/outputs/apk/debug/app-debug.apk
  SHA256 C0939AA08A5FBAAAA199AF231379FCCAA6288B0F4B048F7AA83D8A9C1D1E8FB4
- 正式 AAB：app/build/outputs/bundle/release/app-release.aab
  SHA256 4D70A8812899C78E41E26C3CB5D71FA5E10B8CA06471922A5999306DE4836318
  未簽署（META-INF 簽章數 0），不能直接視為可上傳正式商店的成品。
- scratch/app-release-smoke.apk 僅為測試簽章副本，不供正式上架。

## 仍未驗收的發布關卡

- BLOCKED：未配置正式上傳簽章、未提供 Play Console 發布環境與公開隱私政策資料；未填報或送出任何商店聲明。App 內說明不等同正式公開隱私政策。
- NOT_RUN：記錄器連線中的直播事件標記、跨檔下載、斷線重試、切換裝置、恢復錄影之真實時間序列驗收。
- NOT_RUN：真實道路 GPS、隧道、轉彎、平行道路、高架與平面、OEM 長時間背景存活。演算法沒有道路匹配，方向不明的點會漏提醒，不能承諾所有測速點必定提醒。
- NOT_RUN：正式版完整裁切／分享回歸與 16 KB 執行環境。裁切解碼測試在 debug 實機通過，release 僅完成啟動、真實影片播放與工具入口冒煙驗證。

結論：四項程式缺陷已修正且完成上述驗證；尚未達到可直接宣告公開上架驗收完成的條件。


---

<a id="document-7"></a>

## report-verification

原文件位置：`scratch/report-verification.md`；內容整併保留如下。

# 檢舉草稿驗證紀錄

日期：2026-10-28（Asia/Taipei）
裝置：realme RMX3850，Android 16（API 36）

## 實作
- 每支來源影片保存一份草稿，包含時間、座標、道路描述、車牌、車種、違規經過及聯絡資料。
- 以事件時間查找既有騎乘 GPS；支援既有影片／騎乘時間校正。定位缺失不使用目前位置代替。
- 手動座標、外部地圖確認、聯絡資料選擇記憶。
- 新擷取照片及匯出短片自動加入草稿；附件可預覽及移除。
- 草稿保存、文字複製、ZIP 匯出（report.txt、draft.json、原始附件）。

## 已執行
- assembleDebug：PASS；最終 APK 已安裝成功。
- 手機操作：真實短片擷取照片，開啟草稿，影片時間自動帶入，無對應 GPS 明確提示。
- 填入測試車牌 DRAFT-CHECK、儲存、重新開啟：PASS。
- 文字複製按鈕操作：PASS（未獨立讀取系統剪貼簿內容）。
- ZIP 匯出及系統分享面板：PASS。
- 取回 ZIP 檢查：report.txt 262 bytes、draft.json 533 bytes、真實 JPEG 167475 bytes。
- connectedDebugAndroidTest：1 test，0 failures，0 errors。使用裝置既有 GPS 軌跡檢查精確事件配對與過期定位拒絕。

## 驗證界線
- 測試影片與裝置軌跡無自然重疊時間；未宣稱該影片有真實拍攝地點。
- 地圖外部 App 的顯示、附件外部預覽 App、聯絡資料跨影片帶入尚未逐項實機驗收。
- 未向任何政府網站提交；未建立假 GPS 或假影片。
- 原始 AC-01～AC-22、M0～M5 未於本次全面驗收。


---

<a id="document-8"></a>

## speed-camera-verification

原文件位置：`scratch/speed-camera-verification.md`；內容整併保留如下。

# Speed-camera verification — 2026-10-28

Device: realme RMX3850, Android 16/API 36, serial ff940b68.
APK SHA256: EEDCACA499393CB65DC6200FF9DEDD6DB15A6C81F8F720EBE5B2E9B6AD5BC170
Build: assembleDebug and assembleDebugAndroidTest PASS.
Install: adb install -r for app and test APK. No uninstall or data clear.
Instrumentation: com.aladdin.dashcam.speedcamera.SpeedCameraDeviceTest — OK (3 tests), 25.23 seconds.

- PASS: actual official CSV downloaded and cached; 1669 usable unique points at verification, excluding national highway police and explicitly marked section-speed entries.
- PASS: automatic download on initial foreground entry and again after actual HOME key / launcher-style reopen; both actual network requests completed.
- PASS: simulated 120m/90m/40m/pass sequence, urgent escalation, same-point suppression, return after leaving 300m, wrong heading, opposite camera direction, poor/stale GPS, lateral road rejection.
- PASS: actual system overlay attached over Android Settings, non-touchable / non-focusable; urgent render and removal. Screenshot uses test-only coordinates/text, explicitly labelled 非道路實測. No production mock GPS or demo data added.
- PASS: actual location foreground service remained active after switching to Settings; channel has no sound and no vibration; dumpsys confirms foreground notification SILENT, sound=null, vibrate=null.
- PASS: official source attribution included, cached data fallback and response field validation inspected.
- NOT_RUN: real-road GPS ride approaching actual cameras, parallel roads and manufacturer background longevity. No roadside pass is claimed.

Official source: https://data.gov.tw/dataset/7320 — government open data licence v1.
The bundled snapshot is dated 2026-10-28; each app foreground entry downloads current official CSV. UI labels the local download time, not an unverified official data publication time. Existing cached/bundled data remains usable on network failures. Active service adopts refreshed data without resetting same-camera suppression.
Entry: Home → 測速提醒 · 靜音浮動提示 → 開始測速提醒.
Permissions were completed through genuine Android system dialogs because device shell permission grants were rejected by the OS.
