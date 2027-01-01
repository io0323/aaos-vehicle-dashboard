# 未決事項と判断の記録

設計書にない判断と、実際に動かして分かったことを記録する。

- 要件や設計の変更が必要なものは「要判断」にして実装を止め、選択肢と推奨案を書く。
- 細かい判断は、決めた内容と理由を書いて「決定」にする。
- 状態は「未確認」「要判断」「決定」の3つ。

## 一覧

| ID | 内容 | 時期 | 状態 | だめだったとき |
| --- | --- | --- | --- | --- |
| OQ-1 | 各プロパティをエミュレータで読めるか | P1 | 未確認 | 読めない項目は「未対応」と表示し、デモで動作を示す |
| OQ-2 | `EV_CURRENT_BATTERY_CAPACITY` に値が入るか | P1 | 未確認 | `INFO_EV_BATTERY_CAPACITY` を使う |
| OQ-3 | CarServiceの異常終了時に切断の通知が届くか | P4 | 未確認 | 30秒ごとの読み直しの失敗を、切断として扱う |
| OQ-4 | 値の変更をコマンドで自動化できるか | P4 | 未確認 | 確認手順書に沿って手で行う |
| OQ-5 | 横画面1408×792で文字が収まるか | P3 | 未確認 | 寸法の表を見直す |
| OQ-6 | ビルドツールの版の組み合わせ | P1 | 決定 | — |
| OQ-7 | P1の細かい判断 | P1 | 決定 | — |

## プロパティの確認結果（P1で記入）

**エミュレータ未確認。** 2027年1月1日の時点で、車載エミュレータとシステムイメージがなかった。[確認手順](verification/p1-property-probe.md)に沿って調べ、表を埋める。

確認した環境：（イメージ名、API、ABI、確認日）

| プロパティ | 対応 | 読み取り | 初期値 | 値の変更 | 備考 |
| --- | --- | --- | --- | --- | --- |
| `PERF_VEHICLE_SPEED` | | | | | |
| `EV_BATTERY_LEVEL` | | | | | |
| `EV_CURRENT_BATTERY_CAPACITY` | | | | | |
| `INFO_EV_BATTERY_CAPACITY` | | | | | |
| `RANGE_REMAINING` | | | | | |
| `EV_BATTERY_INSTANTANEOUS_CHARGE_RATE` | | | | | |
| `EV_CHARGE_PORT_CONNECTED` | | | | | |
| `GEAR_SELECTION` | | | | | |
| `PARKING_BRAKE_ON` | | | | | |
| `ENV_OUTSIDE_TEMPERATURE` | | | | | |
| `INFO_MAKE` | | | | | |
| `INFO_MODEL` | | | | | |
| `INFO_MODEL_YEAR` | | | | | |

## 詳細

### OQ-1、OQ-2 プロパティの読み取り

- 状態：未確認
- 分かったこと：確認画面 `PropertyProbeActivity` は `car` のデバッグ版に入っている。車載エミュレータでは、まだ一度も動かしていない。
- 次にすること：[確認手順](verification/p1-property-probe.md)を実行し、上の表とこの2件を更新する。
- 影響する設計書の章：詳細設計書の3章、11章

### OQ-6 ビルドツールの版の組み合わせ

- 状態：決定（2027年1月1日）
- 決定：Kotlin 2.4.21、AGP 9.3.3、Gradle 9.7.0、KSP 2.3.16、Hilt 2.61、Compose BOM 2026.12.00。JDKは17以上。
- 分かったこと：
  - 最新の安定版はKotlin 2.5.0だが、Hilt 2.61はKotlin 2.4までのメタデータしか読めず、ビルドが失敗した。
  - [Kotlinの対応表](https://kotlinlang.org/docs/gradle-configure-project.html)では、2.4.21の対応範囲はAGPが9.3.1まで、Gradleが9.7.0まで。
  - AGP 9.3.1には、JDK 17でLintが落ちる不具合がある（9.3.2で修正）。このため、表の上限より新しい修正版の9.3.3を使う。ビルドと `check` が通ることは確かめた。
  - Compose BOM 2026.12.00は、compileSdk 37.1以上を求める。
  - detektの安定版1.23.8は、Gradle 10で消える機能を使っている。Gradle 10に上げる前に、detekt 2系の安定版が必要になる。
- 見直す時期：HiltがKotlin 2.5に対応したとき。Kotlin、AGP、Gradle、Hiltを一緒に上げる。
- 影響する設計書の章：なし

### OQ-7 P1の細かい判断

- 状態：決定（2027年1月1日）

| 判断 | 理由 |
| --- | --- |
| targetSdkは37 | 古いとLintの警告になり、警告はエラーとして扱うため。検証環境のAPI 34と36.1では、37向けの動作の変更は働かない |
| 新しい版の公開を知らせるLintの3項目を無効にする | 版を固定しているため。有効なままだと、コードを変えなくてもCIが失敗するようになる |
| `check` に `lintCarDebug` と `lintDemoDebug` の両方を含める | 標準の `check` は `carDebug` だけを調べ、`demo` を見逃すため |
| `INTERNET` は検査で見つけ、`tools:node="remove"` は今は書かない | 追加するライブラリがまだないため。検査が失敗したら、そのときに取り除く |
| 確認画面はComposeを使わず、標準のViewで作る | `:data:car` に、開発用の画面のためだけの依存を足さないため |
| 確認画面では非推奨の `getStatus` を使う | 代わりの `getPropertyStatus` はAPI 35以降にしかなく、minSdk 33で使えないため。P4の `PropertyMapper` でも同じ判断が要る |
| 中身のないモジュールは、ビルド設定だけを置く | P2以降で実装するため。`:domain` のカバレッジ検査は、コードがない間は必ず通る |

<!-- 追加するときの形式
### OQ-N 件名
- 状態：
- 分かったこと：
- 選択肢：
- 推奨案または決定：
- 影響する設計書の章：
-->
