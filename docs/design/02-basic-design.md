# 車両情報ダッシュボード 基本設計書

2027年1月1日 · io

車両データ、走行制限、保存データの3つをドメイン層のインターフェースで受け、走行用と詳細用の2つのActivityで表示する。リポジトリは `aaos-vehicle-dashboard`、対象はEVだけとする。

## 1. 設計方針

安全側に倒すことと、車がなくても全機能を試せることを優先する。要件は[要件定義書](01-requirements.md)に従う。

| ID | 決定 | 理由 |
| --- | --- | --- |
| BD-01 | 走行用と詳細用でActivityを分ける | アプリに不具合があっても、詳細画面はOSが走行中に遮る |
| BD-02 | 走行制限の初期値は「制限中」とする | 状態を取得できない間に、詳細画面を開かせないため |
| BD-03 | 車両の値は4状態の型で渡す | 0やnullを、本物の値と取り違えないため |
| BD-04 | `android.car` は `:data:car` に閉じ込める | 画面と計算を、車載エミュレータなしでテストするため |
| BD-05 | `car` と `demo` は依存先のモジュールで切り替える | 本番のコードに、デモ用の分岐を入れないため |
| BD-06 | 購読の方式は差し替えられる形にする | Car APIの購読方法が、OSのバージョンで変わるため |
| BD-07 | KMPは使わない | `android.car` に依存し、iOS版を作る予定もないため |

## 2. モジュール構成

8つのモジュールに分ける。パッケージ名の先頭は `com.io.aaos.vehicle.dashboard` とする。

| モジュール | 責務 | 依存先 |
| --- | --- | --- |
| `:app` | 起動、Hiltによる組み立て、走行記録の起動と停止 | 全モジュール |
| `:feature:drive` | 走行用Activityと走行画面 | `:domain`、`:core:ui` |
| `:feature:detail` | 詳細用Activityと、電池、車両情報、走行記録、設定の各画面 | `:domain`、`:core:ui` |
| `:core:ui` | テーマ、文字サイズ、共通部品、「—」の表示 | なし |
| `:domain` | モデル、インターフェース、UseCase（純Kotlin） | なし |
| `:data:car` | Car APIとの接続、購読、変換、走行制限の取得 | `:domain` |
| `:data:fake` | デモのシナリオ再生 | `:domain` |
| `:data:local` | Roomによる走行記録、DataStoreによる設定 | `:domain` |

依存の規則は次のとおり。

- `:feature:*` 同士は参照しない。画面間の移動は、`:app` が渡すインターフェースで行う。
- `:data:car` は `car` だけに、`:data:fake` は `demo` だけに組み込む。
- `:domain` はKotlinのJVMモジュールにする。Androidのクラスを使うとビルドが失敗する。

## 3. ドメイン設計

画面とデータ層は、次のモデルとインターフェースだけでつながる。

```kotlin
sealed interface VehicleValue<out T> {
    data class Available<T>(val value: T) : VehicleValue<T>
    data object Unsupported : VehicleValue<Nothing>
    data object Unavailable : VehicleValue<Nothing>
    data object PermissionDenied : VehicleValue<Nothing>
}

data class VehicleSnapshot(
    val speed: VehicleValue<MetersPerSecond>,
    val gear: VehicleValue<Gear>,
    val parkingBrakeOn: VehicleValue<Boolean>,
    val batteryLevel: VehicleValue<WattHours>,
    val batteryCapacity: VehicleValue<WattHours>,
    val range: VehicleValue<Meters>,
    val chargeRate: VehicleValue<Milliwatts>,
    val chargePortConnected: VehicleValue<Boolean>,
    val outsideTemperature: VehicleValue<Celsius>,
)

enum class DrivingRestriction { Restricted, Unrestricted }

interface VehicleRepository {
    val snapshot: Flow<VehicleSnapshot>
    suspend fun getVehicleInfo(): VehicleInfo
    suspend fun refresh()
}

interface DrivingRestrictionRepository {
    val restriction: StateFlow<DrivingRestriction>
}

interface TripRepository {
    fun observeTrips(): Flow<List<Trip>>
    fun observeSamples(tripId: Long): Flow<List<TripSample>>
    suspend fun start(startedAt: Instant, battery: WattHours?): Long
    suspend fun addSample(tripId: Long, sample: TripSample, totals: TripTotals)
    suspend fun finish(tripId: Long, summary: TripSummary)
    suspend fun closeUnfinished()
    suspend fun delete(tripId: Long)
    suspend fun deleteAll()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setUnitSystem(unit: UnitSystem)
}
```

| UseCase | 役割 | 計算の規則 |
| --- | --- | --- |
| `ObserveDriveStatus` | 走行画面の値をまとめる | 車速は絶対値にして単位を変え、四捨五入する |
| `CalculateBatteryPercent` | 残量を%にする | 残量 ÷ 容量（現在の実容量を優先し、なければ新車時の容量）。端数を切り捨てて0〜100に収め、容量が0以下なら `Unavailable` |
| `EvaluateBatteryWarning` | 低残量を判定する | 20%以下で警告し、22%以上で解除する。その間は前の状態を保つ |
| `RecordTrip` | 走行を記録する | 7章の規則に従う |
| `GetVehicleInfo` | 車両情報を読む | 項目ごとに4状態で返す |

最初の値が届くまでは `Unavailable` とし、画面には「—」を出す。

## 4. 車両データの取得

値は、次の順に一方向で流れる。

1. `CarConnection` が `Car.createCar` で接続し、接続状態を流す。
2. `PropertyGate` が、権限とプロパティの対応状況を調べる。
3. `PropertySubscriber` が購読し、通知を `callbackFlow` に変える。
4. `PropertyMapper` が状態を調べ、4状態の型とドメインの単位に変える。
5. `CarVehicleRepository` が全項目を `VehicleSnapshot` にまとめる。
6. UseCaseとViewModelが表示用の値に変え、Composeが描画する。

### 接続

- 初期化は `onLifecycleChanged` の中で行い、メインスレッドで接続を待たない。
- 準備完了の通知が来るたびに、各マネージャーを取り直して購読し直す。切断前のマネージャーは使い回さない（[Car](https://developer.android.com/reference/android/car/Car)）。
- 切断中は、全項目を `Unavailable`、走行制限を `Restricted` にする。
- Car APIの通知は専用スレッドで受け、画面の処理を妨げない。

### 購読

| 方式 | 使う環境 | 注意点 |
| --- | --- | --- |
| `registerCallback` | `subscribePropertyEvents` がないOS | 非推奨。未対応と権限なしのどちらでも `false` を返す |
| `subscribePropertyEvents` | 対応するOS | 未対応は `IllegalArgumentException`、権限なしは `SecurityException`。既定では同じ値の通知を省く |

- どちらの方式でも購読の前に `PropertyGate` で調べ、「権限なし」と「未対応」を区別する。
- 同じ値は `distinctUntilChanged` で取り除き、方式による違いを上の層に見せない。
- 車速は5Hz、充電電力は1Hzで購読する。ほかは値の変化時に受け取る。
- 購読は画面間で共有し、見る画面がなくなってから5秒後に止める。画面を移るたびの再購読を防ぐためである。
- アプリの再表示時と30秒ごとに値を読み直す。読み取りはIO用のスレッドで行う。

通知と例外の仕様は[CarPropertyManager](https://developer.android.com/reference/android/car/hardware/property/CarPropertyManager)による。

### 走行制限

`CarUxRestrictionsManager` にリスナーを登録し、直後に現在の値も読む（[AOSP](https://source.android.com/docs/automotive/driver_distraction/consume)）。`isRequiresDistractionOptimization` が `false` のときだけ `Unrestricted` とし、それ以外と取得失敗は `Restricted` とする。

## 5. 画面設計

起動直後は制限中の表示から始め、制限がないと確認できてからメニューを出す。

```mermaid
stateDiagram-v2
    state "走行用Activity・制限中" as R
    state "走行用Activity・制限なし" as U
    state "詳細用Activity" as D
    [*] --> R: 初期値は制限中
    R --> U: 制限の解除
    U --> R: 制限の開始
    U --> D: メニューを選ぶ
    D --> U: 戻る
    D --> R: 制限の開始（詳細を閉じる）
```

走行用Activity・制限中 · 5項目だけを大きく表示\
走行用Activity・制限なし · 全項目とメニューを表示\
詳細用Activity · 電池、車両情報、走行記録、設定\
アプリの起動\
制限の解除\
制限の開始\
メニューを選ぶ\
戻る\
制限の開始（詳細を閉じる）\
初期値は制限中

- `DriveActivity` だけに `distractionOptimized` を宣言する。
- `DetailActivity` は制限が始まると自分で閉じる。閉じるのが遅れても、OSが画面を遮る。
- 制限が解除されても、詳細画面を自動では開き直さない。

| 画面 | 配置（横画面） | 主な表示 |
| --- | --- | --- |
| 走行（制限中） | 左に車速、右に残量と航続可能距離 | 車速、ギア、残量、航続可能距離、警告1件 |
| 走行（制限なし） | 上と同じ配置に、下段とメニューを足す | 制限中の項目、外気温、パーキングブレーキ、充電ケーブル、充電電力 |
| 電池と充電 | 左に残量、右に充電の状態 | 残量（%とkWh）、容量、航続可能距離、充電電力 |
| 車両情報 | 1列の一覧 | メーカー、車種、年式、項目ごとの対応状況 |
| 走行記録 | 左に一覧、右に車速と残量のグラフ | 日時、推定距離、平均車速、電池消費、削除 |
| 設定 | 1列の一覧 | 単位、権限の状態、アプリの版 |

縦画面では、左右の配置を上下に積む。幅が600dp未満のときも縦の配置を使う。

画面の状態は、ViewModelごとに1つの `UiState` にまとめる。画面からの操作は `onEvent` で渡し、画面はリポジトリを直接参照しない。表示中だけ状態を受け取るため、`collectAsStateWithLifecycle` を使う。

## 6. 権限と異常時の動作

1つの項目の失敗で、画面全体を止めない。

| 事象 | 動作 | 表示 |
| --- | --- | --- |
| 権限がない、または拒否された | その項目だけ購読しない。許可後に `refresh` で購読し直す | 制限なしでは「権限なし」と設定への案内、制限中は「—」 |
| 車両が対応していない | 購読しない | 制限なしでは「未対応」、制限中は「—」 |
| 状態が `STATUS_AVAILABLE` 以外 | 値を捨てる | 「—」 |
| CarServiceの切断 | 全項目を `Unavailable`、走行制限を `Restricted` にする | 走行用の制限中表示 |
| 走行制限を取得できない | `Restricted` のままにする | 走行用の制限中表示 |
| 走行記録の保存に失敗 | 記録を中止し、表示は続ける | 走行記録の画面に「保存できませんでした」 |

権限は設定画面から、車速と電池の2つを別々に求める。OSの確認画面が出なくなった場合は、OSの設定画面を開く。権限の画面を表示中に制限が始まったときも、詳細画面と同じく閉じる。

ログには、プロパティ名、状態、例外の種類だけを残す。車速などの値は、リリース版のログに出さない。

## 7. 走行記録と設定の保存

走行記録はアプリの表示中だけ動き、`:app` が `RecordTrip` の開始と停止を受け持つ。

| 規則 | 内容 |
| --- | --- |
| 開始 | 車速5km/h以上が3秒続いたとき |
| 終了 | ギアがP、車速0が5分続いた、アプリが非表示になった、のいずれか |
| 距離 | 直前の車速 × 経過時間を1秒ごとに足す。車速が取れない間は足さない |
| 平均車速 | 推定距離 ÷ 車速が取れた時間 |
| 電池消費 | 開始時の残量 − 終了時の残量。充電や回生で負になることもある |
| 標本 | 5秒ごとに車速と残量を保存する |
| 上限 | 100件。超えた分は古い順に消す |
| 異常終了 | 次の起動時に、最後の標本の時刻で記録を閉じる |

車速は変化がないと通知されない場合があるため、距離の計算には通知の間隔ではなく1秒ごとの時計を使う。時計には、時刻の変更に影響されない経過時間を使う。

| テーブル | 列 |
| --- | --- |
| `trip` | `id`、`started_at`、`ended_at`（記録中は空）、`distance_m`、`average_speed_mps`、`battery_start_wh`、`battery_end_wh` |
| `trip_sample` | `id`、`trip_id`、`elapsed_ms`、`speed_mps`、`battery_wh`（取れない値は空） |

`trip` を消すと、対応する `trip_sample` も消える。設定はDataStoreに単位だけを保存する。どちらも端末のバックアップ対象から外す。

## 8. デモモード

`demo` は4つのシナリオを順に繰り返し、1周を約4分で終える。車速だけでなく、走行制限の状態も合わせて変える。

| シナリオ | 長さ | 内容 | 確かめられること |
| --- | --- | --- | --- |
| 発進 | 30秒 | PからDへ、0から40km/hへ加速 | 制限の開始、詳細画面が閉じること |
| 走行 | 90秒 | 40〜80km/hで走り、残量が23%から19%へ減って停車 | 車速の更新、低残量の警告、走行記録 |
| 充電 | 60秒 | Pでケーブルを接続し、50kWで残量が19%から24%へ増加 | 充電の表示、警告の解除 |
| 異常 | 60秒 | 取得不可、未対応、権限なし、切断を順に再現 | 4状態の表示、安全側への切り替え |

残量の変化は、短時間で確かめられるように実際より速くする。画面には常に「デモ」と表示し、実データと区別する。シナリオの選択と一時停止は、制限がないときだけ操作できる。

## 9. ビルドとテスト

毎回のPRでは車載エミュレータを使わない検査を自動で行い、車載の確認は手元で行う。

| 種類 | 対象 | 道具 | 実行 |
| --- | --- | --- | --- |
| 静的解析 | 全モジュール | Android Lint、detekt、ktlint | PRごと |
| 単体テスト | `:domain`、ViewModel、`PropertyMapper` | JUnit、kotlinx-coroutines-test、Turbine | PRごと |
| カバレッジ | `:domain` | Kover（90%以上） | PRごと |
| 画面比較 | 全画面の横と縦、昼と夜 | Roborazzi | PRごと |
| 保存のテスト | `:data:local` | Robolectric、Room | PRごと |
| 車載の結合テスト | `car` の全機能 | API 34-ext9と36.1のエミュレータ、確認手順書 | P4以降の各フェーズ |
| 長時間テスト | `demo` | 8時間の連続再生とメモリの記録 | P7 |

- 依存ライブラリの版はバージョンカタログで管理し、P1の開始時点の安定版に固定する。
- CIはGitHub Actionsで、`car` と `demo` の両方をビルドする。
- `car` のマニフェストで車載用の端末機能を必須にし、通信権限は両方で宣言しない。

## 10. 要件との対応

機能要件14件と非機能要件10件は、すべて設計に対応先がある。

| 要件 | 対応する設計 | フェーズ |
| --- | --- | --- |
| FR-01〜FR-05 | 3章のUseCase、4章の購読、5章の走行画面 | P2〜P4 |
| FR-06 | `GetVehicleInfo`、車両情報の画面 | P3、P4 |
| FR-07 | BD-01、BD-02、5章の状態遷移 | P5 |
| FR-08、FR-09 | 4状態の型、`PropertyGate`、6章 | P2〜P4 |
| FR-10 | `EvaluateBatteryWarning` | P2、P3 |
| FR-11 | `:data:fake`、8章 | P2、P3 |
| FR-12〜FR-14 | 7章、`:core:ui` のテーマ | P6 |
| NFR-01〜NFR-03 | 4章の購読と共有、5章の状態の受け取り | P4、P5 |
| NFR-04、NFR-05 | 4章の接続、9章の長時間テスト | P7 |
| NFR-06、NFR-07、NFR-10 | `:core:ui`、5章の配置、9章の画面比較 | P3 |
| NFR-08 | 6章のログ、7章の保存と削除 | P6 |
| NFR-09 | 9章のCI | P1以降 |

## 11. 詳細設計とP1で決めること

どれも基本設計の構造を変えずに決められる。

| ID | 内容 | 決める場所 |
| --- | --- | --- |
| DD-1 | `subscribePropertyEvents` に切り替えるOSのバージョン | 詳細設計 |
| DD-2 | 各プロパティを、エミュレータで実際に読めるか | P1の確認画面 |
| DD-3 | CarServiceの異常終了時に、切断の通知が届くか | P4の結合テスト |
| DD-4 | エミュレータの値の変更を、コマンドで自動化できるか | P4 |
| DD-5 | 各画面の寸法、色、文言 | 詳細設計 |
