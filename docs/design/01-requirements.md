# 車両情報ダッシュボード 要件定義書

2027年1月1日 · io

車速・電池残量・充電状態などの車両情報を、走行状態に合わせて安全に表示するAndroid Automotive OS向けアプリを作る。Kotlin、Jetpack Compose、クリーンアーキテクチャで実装し、完成確認まですべて車載エミュレータで行う。

## 1. 目的とスコープ

車載Androidの開発力を、動くアプリと設計書で示すことが目的。自動車メーカーが標準搭載するEV向けアプリを想定し、Google Playでの配信は対象外とする。

示したい技術は次の4点。

- 車両データの取得（Car API、権限、値が取れないときの扱い）
- 走行中の画面制限への対応
- Jetpack Composeによる車載画面
- 車がなくてもテストできるクリーンアーキテクチャ

| 区分 | 内容 |
| --- | --- |
| 作るもの | 走行情報、電池と充電、車両情報、走行記録、設定、デモモード |
| 作らないもの | 車両の操作（空調、ドアなど）、地図とナビ、音楽再生、クラウド連携、スマホ版、メーター画面（クラスター） |
| 利用者 | 運転者（走行中と駐車中）、開発者と評価者（デモモード） |
| 対象車両 | EV。ガソリン車の燃料表示は将来対応 |

## 2. 前提と制約

設計を左右する制約は、走行中の画面制限と車両データの権限の2つ。

| 項目 | 決まっていること | 本アプリの方針 |
| --- | --- | --- |
| 走行中の画面 | 制限中は、`distractionOptimized` を宣言したActivityだけが表示される（[AOSP](https://source.android.com/docs/automotive/driver_distraction/guidelines?hl=en)） | 走行用Activityだけに宣言する。詳細用Activityには宣言しない |
| Play配信 | 駐車中向けアプリでは、この宣言は認められない（[Android Developers](https://developer.android.com/training/cars/parked/automotive-os?hl=en)） | 標準搭載アプリを想定し、Playには出さない |
| 走行状態の判定 | 車速やギアから推測してはいけない（同上） | `CarUxRestrictionsManager` の値だけで判定する |
| 車両データの権限 | ドア、タイヤ、走行距離は `signature\|privileged` で、通常アプリは読めない（[AOSPの権限定義](https://android.googlesource.com/platform/packages/services/Car/+/master/service/AndroidManifest.xml)） | この3つは対象外とする |
| 検証環境 | Playストア入りのイメージでは、Playから入れたアプリしか走行中に表示されない（[エミュレータ](https://developer.android.com/training/cars/testing/emulator.md)） | Playストアなしの「Google APIs」イメージを使う |

開発環境は次のとおり。AOSPのビルドは不要で、Android Studioだけで完結する。

- 言語とUI：Kotlin、Jetpack Compose（Material 3）
- minSdk：33
- 主な検証環境：API 34-ext9、1408×792の横画面
- 追加の検証環境：API 36.1と、800×1280の縦画面
- CPU：Apple シリコンのMacはarm64、Intelのマシンはx86\_64のイメージ

## 3. 機能要件

必須は11件、推奨は3件。必須だけで、ダッシュボードとして成立する。

| ID | 優先度 | 機能 | 受け入れ条件 |
| --- | --- | --- | --- |
| FR-01 | 必須 | 車速の表示 | エミュレータの車速変更が表示に反映される。後退時の負の値は絶対値で示す |
| FR-02 | 必須 | ギアとパーキングブレーキの表示 | P・R・N・Dとブレーキの状態が、車両側の値と一致する |
| FR-03 | 必須 | 電池残量と航続可能距離の表示 | 残量を%で示す。電池容量が0または不明なら「—」にする |
| FR-04 | 必須 | 充電状態の表示 | 充電ケーブルの接続と充電電力（kW）を示す |
| FR-05 | 必須 | 外気温の表示 | 摂氏で示す |
| FR-06 | 必須 | 車両情報の表示 | メーカー、車種、年式を駐車中だけ示す |
| FR-07 | 必須 | 走行状態による画面の切り替え | 制限が始まると走行用画面へ戻り、解除後に詳細画面を開ける |
| FR-08 | 必須 | 権限の要求 | 駐車中だけ要求する。拒否された項目だけ非表示になり、他は動き続ける |
| FR-09 | 必須 | 取得できない値の表示 | 「未対応」「取得不可」「権限なし」を区別し、古い値や0を出さない |
| FR-10 | 必須 | 低残量の警告 | 残量20%以下で警告し、22%以上で解除する |
| FR-11 | 必須 | デモモード | 車両なしで、決めたシナリオ（発進、走行、充電、異常）を再生する |
| FR-12 | 推奨 | 単位の切り替え | km/hとmphを切り替え、次回起動時も保つ |
| FR-13 | 推奨 | 走行記録 | 開始・終了時刻、推定距離、平均車速、電池消費を保存し、駐車中に一覧とグラフで示す |
| FR-14 | 推奨 | 昼夜テーマ | システムの昼夜設定に合わせて配色が変わる |

走行記録は、アプリを表示している間だけ行う。距離は車速の積算による推定値とし、画面にも「推定」と示す。

## 4. 車両データ要件

車両データは `CarPropertyManager` から読み取り専用で取得する。利用者の許可が要るのは、車速と電池の2つの権限だけ。

| データ | プロパティ | 権限（`android.car.permission.`） | 許可の画面 | 変換 |
| --- | --- | --- | --- | --- |
| 車速 | `PERF_VEHICLE_SPEED` | `CAR_SPEED` | 必要 | m/s → km/h、mph |
| 電池残量 | `EV_BATTERY_LEVEL` | `CAR_ENERGY` | 必要 | 容量で割って% |
| 航続可能距離 | `RANGE_REMAINING` | `CAR_ENERGY` | 必要 | m → km、mile |
| 充電電力 | `EV_BATTERY_INSTANTANEOUS_CHARGE_RATE` | `CAR_ENERGY` | 必要 | mW → kW。正が充電、負が放電 |
| 電池容量 | `INFO_EV_BATTERY_CAPACITY` | `CAR_INFO` | 不要 | 残量%の計算に使う。API 34以上では EV\_CURRENT\_BATTERY\_CAPACITY（CAR\_ENERGY）を優先する |
| 充電ケーブル | `EV_CHARGE_PORT_CONNECTED` | `CAR_ENERGY_PORTS` | 不要 | なし |
| ギア | `GEAR_SELECTION` | `CAR_POWERTRAIN` | 不要 | P・R・N・D |
| パーキングブレーキ | `PARKING_BRAKE_ON` | `CAR_POWERTRAIN` | 不要 | なし |
| 外気温 | `ENV_OUTSIDE_TEMPERATURE` | `CAR_EXTERIOR_ENVIRONMENT` | 不要 | なし（℃） |
| 車両情報 | `INFO_MAKE`、`INFO_MODEL`、`INFO_MODEL_YEAR` | `CAR_INFO` | 不要 | なし |

プロパティと権限の組み合わせ、およびエミュレータでの対応状況は、P1の確認画面で実際に読み取って確定する。

取得時の規則は次のとおり。

- 値を使うのは、状態が `STATUS_AVAILABLE` のときだけにする。
- 「しばらく更新がない」ことを異常とみなさない。値が変わらないと通知が来ない場合がある（[CarPropertyManager](https://developer.android.com/reference/android/car/hardware/property/CarPropertyManager)）。
- 状態の変化は通知されないことがある。画面の再表示時と30秒ごとに、値を読み直す。
- 読み取りには数秒かかることがあるため、メインスレッドで行わない。
- CarServiceとの接続が切れたら全項目を「取得不可」にし、再接続後に購読し直す。

## 5. 画面と走行状態

走行用と詳細用でActivityを分ける。アプリ側の切り替えに不具合があっても、詳細画面はOSが走行中に遮る。

| 画面 | Activity | 駐車中 | 走行中（制限中） |
| --- | --- | --- | --- |
| 走行 | 走行用 | 全項目 | 車速、ギア、残量、航続可能距離、警告だけ |
| 電池と充電 | 詳細用 | 表示 | 非表示 |
| 車両情報 | 詳細用 | 表示 | 非表示 |
| 走行記録 | 詳細用 | 表示 | 非表示（記録は続ける） |
| 設定と権限 | 詳細用 | 表示 | 非表示 |

走行中の画面では、次を守る。

- スクロール、文字入力、ダイアログ、自動で動く演出を使わない。
- 警告は1件だけ、20文字以内で示す。
- 制限の状態を取得できないときは、制限中として扱う。

## 6. 非機能要件

数値は本プロジェクトで決めた目標で、公式の基準値ではない。

| ID | 分類 | 目標 |
| --- | --- | --- |
| NFR-01 | 表示の遅れ | 値の通知から画面反映まで200ms以内 |
| NFR-02 | 切り替え | 制限の開始から走行用画面の表示まで500ms以内 |
| NFR-03 | 更新頻度 | 車速は最大5Hzで購読し、アプリが非表示になってから5秒後に購読を止める（走行制限の監視は除く） |
| NFR-04 | 起動 | コールドスタートから最初の表示まで2秒以内（リリースビルド） |
| NFR-05 | 連続動作 | デモモードで8時間動かし、異常終了0件、メモリの増え続けなし |
| NFR-06 | 見やすさ | 操作領域は76dp以上、走行中の文字は24sp以上、コントラスト比は4.5:1以上 |
| NFR-07 | 画面サイズ | 横と縦の両方で、欠けや重なりがない |
| NFR-08 | プライバシー | 通信権限を持たず、データは端末内だけに保存する。走行記録は利用者が削除できる |
| NFR-09 | 品質 | 静的解析の警告0件、ドメイン層の行カバレッジ90%以上 |
| NFR-10 | 言語 | 日本語と英語 |

## 7. アーキテクチャ要件

依存の向きは常にドメイン層へ向ける。実車用とデモ用の実装は、画面とドメイン層を変えずに差し替えられる。

```mermaid
flowchart TD
    feature["プレゼンテーション層 :feature:*<br/>Compose、ViewModel、表示用の状態"]
    domain["ドメイン層 :domain（純Kotlin）<br/>UseCase、モデル、Repositoryのインターフェース"]
    car["データ層 :data:car<br/>android.carの利用はここだけ"]
    fake["データ層 :data:fake<br/>デモのシナリオを再生"]
    local["データ層 :data:local<br/>Room、DataStore"]
    vehicle["CarService → VHAL（車両側）"]
    feature --> domain
    car --> domain
    fake --> domain
    local --> domain
    car --> vehicle
```

プレゼンテーション層 :feature:\* · Composeの画面、ViewModel、表示用の状態\
ドメイン層 :domain（純Kotlin） · UseCase、ドメインモデル、Repositoryのインターフェース\
データ層 :data:car · 実際の車両データを取得 · android.carの利用はここだけ\
データ層 :data:fake · デモのシナリオを再生 · 異常値も再現\
データ層 :data:local · 走行記録と設定を保存 · Room、DataStore\
CarService → VHAL（車両側）

- `:app` が全モジュールを組み立てる。依存性注入にはHiltを使う。
- ビルドは `car`（実車用）と `demo`（デモ用）の2種類に分ける。`demo` は通常のタブレット用エミュレータでも動く。
- `:domain` はAndroidのクラスを参照しない。違反はビルドまたはCIで検出する。
- 車両の値は「取得済み、未対応、取得不可、権限なし」の4状態を持つ型で受け渡す。nullや0で代用しない。
- 画面の状態はViewModelの `StateFlow` に一本化し、画面からの操作はイベントとして渡す。
- 走行制限の状態もRepositoryとして扱い、テストで自由に切り替えられるようにする。

## 8. テストとフェーズ計画

各フェーズはブランチを分け、完了条件を満たしたらPRでマージする。P5までで必須要件がすべてそろう。

| フェーズ | 内容 | 完了条件 |
| --- | --- | --- |
| P1 | 土台とデータの確認画面 | `car` と `demo` が起動し、4章の全プロパティの可否を記録できている |
| P2 | ドメイン層とデモ用データ | 単位変換、残量計算、警告、4状態の単体テストが通る |
| P3 | 走行画面と詳細画面 | デモデータで全画面が動き、横と縦の画面比較テストが通る |
| P4 | Car APIとの接続と権限 | エミュレータで値を変えると表示が変わり、権限拒否と再接続も確認できる |
| P5 | 走行状態の切り替え | 制限の開始と解除でFR-07を満たし、詳細画面をOSが遮ることも確認できる |
| P6 | 走行記録、単位、昼夜テーマ | FR-12〜FR-14の受け入れ条件を満たす |
| P7 | 品質と公開 | 非機能要件の測定結果、README、動作動画がそろう |

テストは4種類とする。

- **単体テスト**：ドメイン層とViewModel。
- **画面テスト**：Composeの表示と、画面画像の比較。
- **結合テスト**：車載エミュレータでの値の変更、権限、走行制限。
- **長時間テスト**：デモモードでの8時間の連続動作。

## 9. 決定事項

次の4件は、2027年1月1日に決定した。

| ID | 確認事項 | 決定 |
| --- | --- | --- |
| OQ-1 | リポジトリ名とパッケージ名 | `aaos-vehicle-dashboard`、`com.io.aaos.vehicle.dashboard` |
| OQ-2 | 走行記録（FR-13）を初版に含めるか | 含める。データ保存とグラフの実装も示せる |
| OQ-3 | ガソリン車に対応するか | 初版はEVだけにする |
| OQ-4 | ドアやタイヤ空気圧をいつ扱うか | 完成後の第2弾で、AOSPに組み込むシステムアプリとして扱う |

## 10. 出典

- [駐車中向けアプリのAndroid Automotive OS対応](https://developer.android.com/training/cars/parked/automotive-os?hl=en)
- [Android Automotive OSエミュレータ](https://developer.android.com/training/cars/testing/emulator.md)
- [運転者の注意散漫に関するガイドライン](https://source.android.com/docs/automotive/driver_distraction/guidelines?hl=en)
- [CarServiceの権限定義（AOSP）](https://android.googlesource.com/platform/packages/services/Car/+/master/service/AndroidManifest.xml)
- [VehiclePropertyIds](https://developer.android.com/reference/android/car/VehiclePropertyIds)
- [CarPropertyManager](https://developer.android.com/reference/android/car/hardware/property/CarPropertyManager)
