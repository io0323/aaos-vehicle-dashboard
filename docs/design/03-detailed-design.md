# 車両情報ダッシュボード 詳細設計書

2027年1月1日 · io

クラス、計算規則、画面の寸法と文言、テスト項目を、実装に入れる粒度で定める。[要件定義書](01-requirements.md)と[基本設計書](02-basic-design.md)に従う。

## 1. クラス一覧

パッケージの先頭は `com.io.aaos.vehicle.dashboard`。表では省略する。

| モジュール | パッケージ | 主なクラス |
| --- | --- | --- |
| `:app` | `app` | `DashboardApplication`、`TripRecordingController`、`AppDetailNavigator` |
| `:feature:drive` | `feature.drive` | `DriveActivity`、`DriveViewModel`、`DriveScreen`、`DetailNavigator` |
| `:feature:detail` | `feature.detail` | `DetailActivity`、`BatteryViewModel`、`VehicleInfoViewModel`、`TripsViewModel`、`SettingsViewModel` と各画面 |
| `:core:ui` | `core.ui` | `DashboardTheme`、`DashboardScreen`、`MetricTile`、`VehicleValueText`、`WarningBar`、`DemoBadge` |
| `:domain` | `domain.model` | `VehicleValue`、`VehicleSnapshot`、`VehicleInfo`、`Trip`、`TripSample`、`BatteryStatus`、`DemoScene`、単位の型 |
| `:domain` | `domain.repository` | `VehicleRepository`、`DrivingRestrictionRepository`、`TripRepository`、`SettingsRepository`、`DemoController` |
| `:domain` | `domain.usecase` | `ObserveDriveStatus`、`ObserveBatteryStatus`、`CalculateBatteryPercent`、`EvaluateBatteryWarning`、`RecordTrip`、`ObserveVehicleInfo` |
| `:data:car` | `data.car` | `CarConnection`、`PropertyGate`、`PropertySubscriber`、`PropertyMapper`、`PropertyReader`、`CarVehicleRepository`、`CarRestrictionRepository` |
| `:data:fake` | `data.fake` | `DemoScenario`、`DemoPlayer`、`FakeVehicleRepository`、`FakeRestrictionRepository` |
| `:data:local` | `data.local` | `DashboardDatabase`、`TripDao`、`RoomTripRepository`、`DataStoreSettingsRepository` |

`:data:*` の実装クラスは `internal` にし、外へはHiltのモジュールだけを公開する。

`DemoController` は、デモの場面の選択と一時停止を受け付けるインターフェース。`demo` だけが `DemoPlayer` を実装として渡す。`:app` が `@BindsOptionalOf` で宣言し、画面は `Optional<DemoController>` で受け取る。

## 2. ドメイン層

計算はすべて、時計や車両に触れない関数で書く。単位は `value class` で区別する。

```kotlin
fun displaySpeed(speed: MetersPerSecond, unit: UnitSystem): Int {
    val factor = when (unit) {
        UnitSystem.Metric -> 3.6
        UnitSystem.Imperial -> 2.2369363
    }
    return (abs(speed.value.toDouble()) * factor).roundToInt()
}

/** 端数を切り捨てた0〜100の整数。容量が使えなければnull。 */
fun batteryPercent(level: WattHours, capacity: WattHours): Int? {
    if (!level.value.isFinite() || !capacity.value.isFinite()) return null
    if (capacity.value <= 0f) return null
    // Floatで割り算を先に行うと、53%と59%で1小さくなる
    return (level.value.toDouble() * 100.0 / capacity.value).toInt().coerceIn(0, 100)
}

fun nextBatteryWarning(previous: Boolean, percent: Int?): Boolean = when {
    percent == null -> false
    percent <= 20 -> true
    percent >= 22 -> false
    else -> previous
}

fun chargingState(connected: Boolean, rate: Milliwatts?): ChargingState = when {
    !connected -> ChargingState.Disconnected
    rate == null -> ChargingState.Connected
    rate.value > 0f -> ChargingState.Charging(rate.value / 1_000_000f)
    else -> ChargingState.Connected
}
```

| 計算 | 規則 |
| --- | --- |
| 2つの値の組み合わせ | 両方とも `Available` のときだけ計算する。失敗の優先順は `PermissionDenied`、`Unsupported`、`Unavailable` |
| 残量の警告 | 画面に出す整数と同じ値で判定する。「20%」の表示と警告を必ず一致させる |
| 残量が取れない | 警告を消し、「—」を出す |
| 画面を閉じて戻る | 警告の状態を保つ。受け取り始めに値が届く前の `Unavailable` は、残量が取れなくなったと数えない |
| 充電 | ケーブルが接続中で、電力が正のときだけ「充電中」とする。走行中の回生は充電と表示しない |
| 航続可能距離 | kmまたはmileに変換し、端数を切り捨てる |
| 外気温 | 四捨五入した整数で示す |
| 異常な数値 | `NaN` と無限大は `Unavailable` とする |

## 3. Car APIとの接続と購読

購読方式は、API 35以上なら `subscribePropertyEvents`、API 33と34なら `registerCallback` を使う。新しい方式は[Android 14の定義](https://android.googlesource.com/platform/packages/services/Car/+/refs/heads/android14-release/car-lib/api/current.txt)で見当たらず、[Android 15の定義](https://android.googlesource.com/platform/packages/services/Car/+/refs/heads/android15-release/car-lib/api/current.txt)にはある。

### 接続

```kotlin
data class Connected(val car: Car, val generation: Long)

@Singleton
internal class CarConnection @Inject constructor(
    @ApplicationContext private val context: Context,
    @CarEventHandler private val handler: Handler,
) {
    private val generation = AtomicLong()
    private val _state = MutableStateFlow<Connected?>(null)
    val state: StateFlow<Connected?> = _state.asStateFlow()

    fun start() {
        Car.createCar(context, handler, Car.CAR_WAIT_TIMEOUT_DO_NOT_WAIT) { car, ready ->
            _state.value =
                if (ready) Connected(car, generation.incrementAndGet()) else null
        }
    }
}
```

再接続では同じ `Car` が渡されることがある。`generation` を変えて、購読のやり直しを確実に起こす。

### 購読

```kotlin
internal interface PropertySubscriber {
    fun events(
        manager: CarPropertyManager,
        propertyId: Int,
        rateHz: Float,
    ): Flow<CarPropertyValue<*>>
}

internal class LegacyPropertySubscriber : PropertySubscriber {
    override fun events(
        manager: CarPropertyManager,
        propertyId: Int,
        rateHz: Float,
    ) = callbackFlow<CarPropertyValue<*>> {
        val callback = object : CarPropertyManager.CarPropertyEventCallback {
            override fun onChangeEvent(value: CarPropertyValue<*>) {
                trySend(value)
            }
            override fun onErrorEvent(propertyId: Int, areaId: Int) = Unit
        }
        if (!manager.registerCallback(callback, propertyId, rateHz)) {
            close(PropertySubscribeException(propertyId))
        }
        awaitClose {
            runCatching { manager.unregisterCallback(callback, propertyId) }
        }
    }.conflate()
}
```

- `ModernPropertySubscriber` も同じ形にし、登録と解除だけを `subscribePropertyEvents` と `unsubscribePropertyEvents` に替える。
- API 35以上でも新しいメソッドがない端末では、`NoSuchMethodError` を受けて `LegacyPropertySubscriber` に切り替える。
- 購読の例外は項目ごとに受け止め、その項目だけを `Unavailable` にする。

### 事前の確認と変換

`PropertyGate` は、次の順に調べる。

1. 権限がなければ `PermissionDenied`。
2. `getCarPropertyConfig` が `null` なら `Unsupported`。
3. どちらでもなければ購読する。

| プロパティ | 型 | 頻度 | ドメインの値 |
| --- | --- | --- | --- |
| `PERF_VEHICLE_SPEED` | Float（m/s） | 5Hz | 後退時は負のまま渡す |
| `EV_BATTERY_LEVEL` | Float（Wh） | 1Hz | そのまま |
| `EV_CURRENT_BATTERY_CAPACITY` | Float（Wh） | 変化時 | API 34以上で、容量として優先する |
| `INFO_EV_BATTERY_CAPACITY` | Float（Wh） | 接続時に1回 | 上の値が取れないときの容量 |
| `RANGE_REMAINING` | Float（m） | 1Hz | そのまま |
| `EV_BATTERY_INSTANTANEOUS_CHARGE_RATE` | Float（mW） | 1Hz | 正が充電、負が放電 |
| `EV_CHARGE_PORT_CONNECTED` | Boolean | 変化時 | そのまま |
| `GEAR_SELECTION` | Int | 変化時 | P・R・N・D。それ以外は `Other` とし「—」を出す |
| `PARKING_BRAKE_ON` | Boolean | 変化時 | そのまま |
| `ENV_OUTSIDE_TEMPERATURE` | Float（℃） | 1Hz | そのまま |
| `INFO_MAKE`、`INFO_MODEL` | String | 画面を開いたとき、接続と再接続のたび | 空文字は `Unavailable` |
| `INFO_MODEL_YEAR` | Int | 画面を開いたとき、接続と再接続のたび | 0以下は `Unavailable` |

型と単位は[VehiclePropertyIds](https://developer.android.com/reference/android/car/VehiclePropertyIds)による。容量は、劣化や温度を反映する `EV_CURRENT_BATTERY_CAPACITY` を優先する。

### まとめと共有

- 項目ごとの流れは `Unavailable` から始め、`distinctUntilChanged` を通して `VehicleSnapshot` にまとめる。
- 共有は `SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0)` とする。停止後に古い値を残さない。
- 読み直しは、画面が受け取り始めたとき、表示中の30秒ごと、`refresh()` の呼び出し時に行う。取得時刻が直前の通知より古い結果は捨てる。
- 読み直しの例外と、`STATUS_AVAILABLE` 以外の状態は `Unavailable` にする。
- `CarRestrictionRepository` は、アプリの起動中ずっと購読する（`SharingStarted.Eagerly`）。画面に戻るたびに初期値の「制限中」へ戻り、詳細画面が閉じるのを防ぐ。

## 4. 走行記録

状態は4つ。状態遷移はドメイン層の関数で決め、保存だけをリポジトリに任せる。

```mermaid
stateDiagram-v2
    state "待機" as I
    state "発進の確認中" as C
    state "記録中" as T
    state "停車中" as S
    [*] --> I
    I --> C: 5km/h以上
    C --> I: 5km/h未満
    C --> T: 3秒続く
    T --> S: 車速0
    S --> T: 動き出す
    T --> I: ギアP、非表示
    S --> I: ギアP、5分の停車、非表示
```

| 項目 | 規則 |
| --- | --- |
| 停車の判定 | 車速の絶対値が0.5km/h未満 |
| 開始時刻 | 3秒の確認が終わった時刻。確認中の距離は含めない |
| 終了時刻 | 5分の停車で終えたときは、停車を始めた時刻。それ以外は終了した時刻 |
| 距離の加算 | 1秒ごとに、直前の車速の絶対値 × 実際の経過秒数を足す |
| 距離を足さない場合 | 車速が取れない、または前回の計算から2秒を超えて空いた |
| 車速が取れない | 今の状態を保つ。5分続いたら、最後に車速が取れた時刻で終える |
| 平均車速 | 推定距離 ÷ 車速が取れた時間。時間が0なら0とする |
| 電池消費 | 開始時か終了時の残量が取れなければ「—」 |
| 起動と停止 | `TripRecordingController` が、アプリの表示と非表示に合わせて呼ぶ |

### 保存

```sql
CREATE TABLE trip (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  started_at INTEGER NOT NULL,
  ended_at INTEGER,
  distance_m REAL NOT NULL,
  average_speed_mps REAL NOT NULL,
  battery_start_wh REAL,
  battery_end_wh REAL
);
CREATE INDEX index_trip_started_at ON trip(started_at);

CREATE TABLE trip_sample (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  trip_id INTEGER NOT NULL REFERENCES trip(id) ON DELETE CASCADE,
  elapsed_ms INTEGER NOT NULL,
  speed_mps REAL,
  battery_wh REAL
);
CREATE INDEX index_trip_sample_trip_id ON trip_sample(trip_id);
```

- 標本の追加と、`trip` の途中の集計の更新を、1つのトランザクションで行う。
- 起動時に `ended_at` が空の記録を探し、開始時刻に最後の標本の `elapsed_ms` を足した時刻で閉じる。標本がない記録は消す。
- 記録を閉じた後に件数を数え、100件を超えた分を開始時刻の古い順に消す。
- 時刻はUTCのミリ秒で保存し、画面で端末の時間帯に直す。
- 保存に失敗したら記録を中止し、次に待機へ戻るまで再開しない。

## 5. 画面

画面には、変換と丸めを終えた値だけを渡す。制限中は、制限なしの項目を状態から外して渡す。

```kotlin
sealed interface DriveUiState {
    val primary: PrimaryMetrics

    data class Restricted(override val primary: PrimaryMetrics) : DriveUiState
    data class Unrestricted(
        override val primary: PrimaryMetrics,
        val outsideTemperature: VehicleValue<Int>,
        val parkingBrakeOn: VehicleValue<Boolean>,
        val charging: VehicleValue<ChargingState>,
        val needsPermission: Boolean,
        val isDemoPaused: Boolean,
    ) : DriveUiState
}

data class PrimaryMetrics(
    val speed: VehicleValue<Int>,
    val gear: VehicleValue<Gear>,
    val batteryPercent: VehicleValue<Int>,
    val range: VehicleValue<Int>,
    val unit: UnitSystem,
    val batteryWarning: Boolean,
    val isDemo: Boolean,
)

sealed interface DriveEvent {
    data class OpenDetail(val destination: DetailDestination) : DriveEvent
    data class SelectDemoScene(val scene: DemoScene) : DriveEvent
    data object PauseDemo : DriveEvent
    data object ResumeDemo : DriveEvent
}

enum class DetailDestination { Battery, VehicleInfo, Trips, Settings }
```

- `isDemo` は、`DemoController` の実装があるかどうかで決める。実装のない `car` では `false` になる。
- デモの操作は制限なしのときだけ画面に出す。`DemoController` も、制限中の操作を受け付けない。
- 低残量の警告は走行画面だけに出す。詳細画面には出さない。
- `Trips` はP6で足す。それまでは走行記録のメニューを出さない。

### 寸法

| 要素 | 横画面 | 縦画面 |
| --- | --- | --- |
| 左右または上下の比率 | 55：45 | 50：50 |
| 車速の数字 | 160sp | 144sp |
| 残量の数字 | 72sp | 64sp |
| ギア、航続可能距離 | 48sp | 48sp |
| 単位、ラベル、警告 | 28sp | 28sp |
| 詳細画面の本文 | 24sp | 24sp |
| ボタンと一覧の行の高さ | 76dp以上 | 76dp以上 |
| 画面の余白 | 32dp | 24dp |

数字は等幅の字形にし、値が変わっても位置を動かさない。システムバーの領域は避ける。文字が入りきらない画面では、車速の数字だけを96spまで縮める。

### 色

| 用途 | 夜 | 昼 |
| --- | --- | --- |
| 背景 | `#0B0F14` | `#F5F7FA` |
| 面 | `#161C24` | `#FFFFFF` |
| 主な文字 | `#F2F5F8` | `#12181F` |
| 補助の文字 | `#A9B4C0` | `#4A5663` |
| 強調 | `#4FC3F7` | `#00658F` |
| 警告 | `#FFB74D` | `#9A4A00` |

文字と背景のコントラスト比は、計算上の最小で5.8:1となり、目標の4.5:1を満たす。警告は色だけで示さず、アイコンと文字を添える。

### 文言

| 場面 | 日本語 | 英語 |
| --- | --- | --- |
| 低残量の警告 | 電池残量が少なくなっています | Battery low |
| 値なし | — | — |
| 権限なし | 権限がありません | Permission needed |
| 未対応 | この車両は未対応です | Not supported |
| 取得不可 | 取得できません | Unavailable |
| 充電中 | 充電中 | Charging |
| ケーブル接続 | ケーブル接続中 | Plugged in |
| 権限の案内 | 車速と電池の表示には許可が必要です | Allow access to show speed and battery |
| 記録なし | 走行記録はまだありません | No trips yet |
| 記録の全削除 | すべての走行記録を削除しますか？ | Delete all trips? |
| 保存の失敗 | 走行記録を保存できませんでした | Couldn’t save the trip |
| デモ表示 | デモ | Demo |

読み上げには、数字、単位、項目名を1つにまとめた説明を付ける。走行中に車速の変化を自動では読み上げない。

## 6. 権限と画面の移動

権限の要求と詳細画面の表示は、どちらも `Unrestricted` のときだけ行う。

### 権限

1. 設定画面で「車速」または「電池」の許可ボタンを押す。
2. 押した時点の制限を確かめ、制限中なら何もしない。
3. `RequestPermission` で、選んだ権限だけを求める。
4. 許可されたら `VehicleRepository.refresh()` を呼ぶ。
5. 拒否され、`shouldShowRequestPermissionRationale` も `false` なら、OSの設定を開くボタンに替える。

設定画面の許可ボタンは `car` だけに出す。デモの権限はシナリオの中だけにあり、利用者が変えられない。

起動のたびに権限の状態を調べ直す。OSの設定で変更された場合も、次に表示したときに反映する。

### 画面の移動

- `DriveActivity` は `DetailNavigator` に行き先を渡す。`AppDetailNavigator` が `DetailActivity` を開く。
- `DetailActivity` は表示中だけ走行制限を受け取り、`Restricted` になったら `finish()` を呼ぶ。
- `DetailActivity` は外部に公開しない（`exported=false`）。
- 確認ダイアログは詳細画面だけで使い、画面と一緒に閉じる。

## 7. デモのシナリオ

1周240秒。表の時点の間は、車速と残量を直線で補う。電池容量は60,000Wh、航続可能距離は残量1%あたり4kmとする。

| 秒 | ギア | 車速（km/h） | 残量（%） | 走行制限 | そのほか |
| --- | --- | --- | --- | --- | --- |
| 0 | P | 0 | 23 | なし | パーキングブレーキON |
| 5 | D | 0 | 23 | なし | パーキングブレーキOFF |
| 6 | D | 0 | 23 | あり | 加速を始める |
| 30 | D | 40 | 23 | あり | 残量が減り始める |
| 60 | D | 80 | 21.7 | あり |  |
| 100 | D | 60 | 19.9 | あり |  |
| 115 | D | 0 | 19.2 | あり | 停車 |
| 120 | P | 0 | 19 | なし | ケーブルを接続 |
| 125 | P | 0 | 19 | なし | 50kWで充電を始める |
| 175 | P | 0 | 24 | なし | 充電を終える |
| 180 | P | — | 24 | なし | ケーブルを外す。車速を `Unavailable` にする |
| 195 | P | 0 | 24 | なし | 外気温を `Unsupported` にする |
| 210 | P | — | — | なし | 車速と電池を `PermissionDenied` にする |
| 225 | — | — | — | あり | 全項目を `Unavailable` にする（切断） |
| 240 | P | 0 | 23 | なし | 0秒へ戻る |

この表から決まる期待値は次のとおり。テストにも使う。

- 警告は75秒を過ぎた直後に出て、155秒で消える。
- 走行記録は12秒ごろに始まり、120秒に終わる。推定距離は約1.5km。
- `DemoPlayer` は時計を外から受け取る。テストでは仮の時計で進め、待たずに確かめる。

## 8. ビルド設定とマニフェスト

`car` と `demo` の違いは、依存するモジュールとマニフェストだけにする。

```kotlin
// app/build.gradle.kts
android {
    flavorDimensions += "source"
    productFlavors {
        create("car") { dimension = "source" }
        create("demo") {
            dimension = "source"
            applicationIdSuffix = ".demo"
        }
    }
}
dependencies {
    "carImplementation"(project(":data:car"))
    "demoImplementation"(project(":data:fake"))
    implementation(project(":data:local"))
}

// data/car/build.gradle.kts
android {
    useLibrary("android.car")
}
```

```xml
<!-- app/src/main/AndroidManifest.xml -->
<application android:allowBackup="false">
    <activity
        android:name="com.io.aaos.vehicle.dashboard.feature.drive.DriveActivity"
        android:exported="true">
        <meta-data android:name="distractionOptimized" android:value="true" />
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
    </activity>
    <activity
        android:name="com.io.aaos.vehicle.dashboard.feature.detail.DetailActivity"
        android:exported="false" />
</application>

<!-- app/src/car/AndroidManifest.xml -->
<uses-feature android:name="android.hardware.type.automotive" android:required="true" />
<uses-permission android:name="android.car.permission.CAR_SPEED" />
<uses-permission android:name="android.car.permission.CAR_ENERGY" />
<uses-permission android:name="android.car.permission.CAR_ENERGY_PORTS" />
<uses-permission android:name="android.car.permission.CAR_INFO" />
<uses-permission android:name="android.car.permission.CAR_POWERTRAIN" />
<uses-permission android:name="android.car.permission.CAR_EXTERIOR_ENVIRONMENT" />
```

- バックアップと端末間の移行は、`dataExtractionRules` でも全データを対象外にする。
- 最終的なマニフェストに `INTERNET` が含まれていないことを、CIで調べる。ライブラリが追加した場合も検出できる。
- リリース版ではR8を有効にする。

## 9. テスト項目

T-01〜T-13はCIで毎回動かし、T-14〜T-20は手元のエミュレータで確かめる。

| ID | 対象 | 確かめること |
| --- | --- | --- |
| T-01 | `displaySpeed` | 0、−2.0m/s（7km/h）、27.78m/s（100km/h）、mph |
| T-02 | `batteryPercent` | 容量0、負、`NaN`、0%、100%超、20.99%が20になる、容量60,000Whで0〜100%の全整数が一致する |
| T-03 | `nextBatteryWarning` | 21→20で警告、21で維持、22で解除、値なしで解除 |
| T-04 | `chargingState` | 未接続の回生は充電にしない、接続中の0と負、50kW |
| T-05 | 値の組み合わせ | 4状態の全組み合わせと、失敗の優先順 |
| T-06 | `RecordTrip` | 3秒未満で開始しない、信号待ちで終わらない、5分の停車、ギアP、非表示 |
| T-07 | 距離の計算 | 車速の通知が1回でも加算が続く、2秒超の空きを足さない、後退も足す |
| T-08 | `PropertyMapper` | 全プロパティの型と単位、状態が使用不可、想定外のギア |
| T-09 | `PropertyGate` | 権限なしと未対応の区別、調べる順番 |
| T-10 | 接続の切れと再接続 | 同じ `Car` でも購読し直す、切断中は安全側になる |
| T-11 | 走行記録の保存 | 途中で終了した記録の復元、101件目、連動した削除 |
| T-12 | デモ1周 | 7章の期待値と一致する |
| T-13 | 画面の画像比較 | 全画面の横と縦、昼と夜、日本語と英語、4状態 |
| T-14 | エミュレータの値 | Car dataで変えた全項目が表示に反映される |
| T-15 | 走行制限 | 制限の開始で詳細が閉じ、走行画面は表示が続く |
| T-16 | OSによる遮断 | 自分で閉じる処理を止めたデバッグ版で、詳細をOSが遮る |
| T-17 | 権限 | 片方だけ許可、両方拒否、OSの設定からの変更 |
| T-18 | API 34-ext9と36.1 | 2つの購読方式で表示が同じになる |
| T-19 | 表示の遅れと起動時間 | NFR-01、NFR-02、NFR-04の目標を満たす |
| T-20 | 8時間の連続動作 | 異常終了0件、メモリが増え続けない |

## 10. 実装の順番

P1で車載エミュレータから値を読めることを先に確かめ、そのあとに画面を作る。

| フェーズ | 作るもの | 通すテスト |
| --- | --- | --- |
| P1 | 8モジュール、2種類のビルド、CI、全プロパティの可否を示す確認画面 | ビルドと静的解析 |
| P2 | ドメイン層（走行記録を除く）、`:data:fake` | T-01〜T-05、T-12の警告部分 |
| P3 | `:core:ui`、走行画面、電池、車両情報、設定 | T-13 |
| P4 | `:data:car`、権限 | T-08〜T-10、T-14、T-17、T-18 |
| P5 | 走行制限、2つのActivityの連携 | T-15、T-16 |
| P6 | 走行記録、単位、昼夜テーマ | T-06、T-07、T-11、T-12の全部、T-13の追加分 |
| P7 | 測定、README、動作動画 | T-19、T-20 |

## 11. 実機確認で決めること

結果は `docs/open-questions.md` に記録する。設計の変更が必要なら、実装を止めて設計書を先に直す。

| ID | 確かめること | 時期 | だめだったとき |
| --- | --- | --- | --- |
| OQ-1 | 各プロパティをエミュレータで読めるか | P1 | 読めない項目は「未対応」と表示し、デモで動作を示す |
| OQ-2 | `EV_CURRENT_BATTERY_CAPACITY` に値が入るか | P1 | `INFO_EV_BATTERY_CAPACITY` を使う |
| OQ-3 | CarServiceの異常終了時に切断の通知が届くか | P4 | 30秒ごとの読み直しの失敗を、切断として扱う |
| OQ-4 | 値の変更をコマンドで自動化できるか | P4 | 確認手順書に沿って手で行う |
| OQ-5 | 横画面1408×792で文字が収まるか | P3 | 寸法の表を見直す |

コードは設計を示す抜粋で、コンパイルはしていない。P1で動かして確かめる。
