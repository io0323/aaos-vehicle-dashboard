# AAOS Vehicle Dashboard

EVの車速・電池残量・充電状態などを、走行状態に合わせて安全に表示するAndroid Automotive OS（AAOS）向けアプリです。

> **状態：P4（Car APIとの接続と権限）まで実装済み。車載エミュレータの値を表示できます。走行が始まったときに詳細画面を閉じる処理はP5で作ります。** 以下は設計上の仕様です。実装の進み具合は[フェーズ](#フェーズ)の表で示します。

## 特徴

- **走行中の安全を優先**：走行制限が始まると詳細画面を閉じ、必要な5項目だけを表示します。制限の状態が分からないときも「制限中」として扱います。
- **二重の防止策**：走行中に見せてよい画面と、そうでない画面でActivityを分けます。アプリ側の切り替えに不具合があっても、詳細画面はOSが遮ります。
- **値がない理由を区別**：「取得済み」「未対応」「取得不可」「権限なし」を型で分け、0や古い値を本物のように見せません。
- **車がなくても試せる**：`demo` は、発進・走行・充電・異常の4場面を約4分で繰り返します。通常のタブレット用エミュレータでも動きます。

## 表示する情報

| 走行中（制限中） | 駐車中に追加 |
| --- | --- |
| 車速、ギア、電池残量、航続可能距離、低残量の警告 | 外気温、パーキングブレーキ、充電状態、車両情報、走行記録、設定 |

## 構成

```mermaid
flowchart TD
    feature[":feature:drive / :feature:detail<br/>Compose、ViewModel"]
    domain[":domain（純Kotlin）<br/>UseCase、モデル、インターフェース"]
    car[":data:car<br/>Car API"]
    fake[":data:fake<br/>デモ"]
    local[":data:local<br/>Room、DataStore"]
    feature --> domain
    car --> domain
    fake --> domain
    local --> domain
```

依存の向きは常に `:domain` へ向けます。`android.car` を使うのは `:data:car` だけなので、画面と計算は車載エミュレータなしでテストできます。

| 項目 | 内容 |
| --- | --- |
| 言語とUI | Kotlin、Jetpack Compose（Material 3） |
| 依存性注入 | Hilt |
| 非同期 | Coroutines、Flow |
| 保存 | Room、DataStore |
| 品質 | Android Lint、detekt、ktlint、Kover、Roborazzi、GitHub Actions |
| 対応 | minSdk 33、主な検証環境はAPI 34-ext9 |

## 動かし方

必要なものはAndroid Studioだけで、AOSPのビルドは不要です。

### デモ（車載エミュレータ不要）

```bash
./gradlew installDemoDebug
```

### 車載エミュレータ

1. Android StudioのSDK Managerで、API 34-ext9の「Android Automotive with Google APIs」を入れます。AppleシリコンのMacはarm64、Intelのマシンはx86_64を選びます。
2. 「Automotive (1408p landscape)」のプロファイルで仮想デバイスを作ります。
3. アプリを入れます。

   ```bash
   ./gradlew installCarDebug
   ```

4. エミュレータの拡張コントロールの「Car data」で、車速やギアを変えます。

Google Playストア入りのイメージは使わないでください。Playストアから入れたアプリでないと、走行中に表示されません（[公式の説明](https://developer.android.com/training/cars/testing/emulator)）。

## フェーズ

| フェーズ | 内容 | タグ | 状態 |
| --- | --- | --- | --- |
| P1 | 土台、CI、車両データの確認画面 | v0.1.0 | 完了 |
| P2 | ドメイン層、デモのデータ | v0.2.0 | 完了 |
| P3 | 走行画面と詳細画面 | v0.3.0 | 完了 |
| P4 | Car APIとの接続、権限 | v0.4.0 | PR確認中 |
| P5 | 走行状態による切り替え | v0.5.0 | 未着手 |
| P6 | 走行記録、単位、昼夜テーマ | v0.6.0 | 未着手 |
| P7 | 測定、仕上げ | v1.0.0 | 未着手 |

## ドキュメント

| 文書 | 内容 |
| --- | --- |
| [要件定義書](docs/design/01-requirements.md) | 目的、機能要件14件、非機能要件10件 |
| [基本設計書](docs/design/02-basic-design.md) | モジュール、データの流れ、画面、保存 |
| [詳細設計書](docs/design/03-detailed-design.md) | クラス、計算規則、寸法と文言、テスト20項目 |
| [実装プロンプト](docs/prompts/README.md) | Claude Codeに渡すフェーズ別の指示 |
| [未決事項](docs/open-questions.md) | 実機確認で決めることと、その結果 |

## 制約

- ドア、タイヤ空気圧、走行距離は、システム側のアプリだけに許される権限が必要なため扱いません。
- 走行記録はアプリの表示中だけ行います。距離は車速から求めた推定値です。
- 通信は行わず、データは端末内だけに保存します。
- 実車では検証していません。検証は車載エミュレータで行います。
