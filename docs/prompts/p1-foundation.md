# P1 土台と車両データの確認画面

- ブランチ：`feature/p1-foundation`
- 完了後のタグ：`v0.1.0`

## 目的

全モジュールがビルドできる土台を作り、車載エミュレータで各プロパティを実際に読めるかを先に確かめる。

## 始め方

[共通の手順](README.md#始め方)に従う。P1では前フェーズのタグとブランチの作業は不要。

## 読む章

- 要件定義書：2章、4章
- 基本設計書：2章、9章
- 詳細設計書：1章、3章、8章、11章

## 作業

### 1. プロジェクト

- Gradle（Kotlin DSL）、バージョンカタログ、8モジュールを作る。
- 各ライブラリの版は、公式のリリース情報で現在の安定版を調べて固定する。AGP、Kotlin、KSP、Compose、Hilt、JDKの組み合わせが対応していることを確かめる。
- 共通のビルド設定は `build-logic` のconvention pluginにまとめる。
- `:domain` はKotlinのJVMモジュールにする。
- `car` と `demo`、マニフェスト、`dataExtractionRules` を詳細設計書8章のとおりに作る。
- この段階の `DriveActivity` は題名だけを表示する。`DetailActivity` は空でよい。

### 2. 静的解析とCI

- Android Lint、detekt、ktlint、Koverを設定する。警告はエラーとして扱う。
- GitHub Actionsで、PRと `main` へのpush時に次を行う。
  - `car` と `demo` のデバッグ版とリリース版のビルド
  - `check`
  - 統合後のマニフェストに `android.permission.INTERNET` がないことの検査（`car` と `demo` の両方）
- 依存の規則を検査する。`android.car` のimportが `:data:car` 以外にあれば失敗させる。P1の確認画面も `:data:car` の中に置く。
- リリース版は署名なしでビルドできればよい。署名鍵は作らない。

### 3. プロパティの確認画面

- `:data:car` のdebugソースに `PropertyProbeActivity` を作る。開発用なので、見た目は一覧だけでよい。
- `docs/open-questions.md` の13プロパティについて、次を表示する。
  - `getCarPropertyConfig` が返るか
  - 必要な権限があるか
  - 読み取った値、状態、例外の種類
- 読み取りはメインスレッドで行わない。1つの例外で、残りの項目を止めない。
- `EV_CURRENT_BATTERY_CAPACITY` は、API 34以上でだけ読む。
- 「再読み込み」ボタンを付け、結果をタグ `PropertyProbe` でログにも出す。値をログに出してよいのは、このdebug専用の画面だけ。
- リリース版に含まれないことを確かめる。

### 4. エミュレータでの確認

- `adb devices` で、車載エミュレータが動いているかを調べる。
- 動いていれば `car` のデバッグ版を入れ、確認画面を開く。危険な権限2つは、現在のユーザーに対して `adb shell pm grant --user` で与える。車載ではユーザーIDが0とは限らないため、`adb shell am get-current-user` で調べる。
- 結果を `docs/open-questions.md` の表に書き、OQ-1とOQ-2を更新する。
- 動いていなければ、作り方と確認手順を `docs/verification/p1-property-probe.md` に書き、PRに「エミュレータ未確認」と明記する。結果を推測で書かない。

## やらないこと

- ドメインの計算、正式な画面、購読の実装（P2以降）。
- 設計書にないライブラリの追加。

## 完了条件

- [ ] `car` と `demo` のデバッグ版とリリース版がビルドできる。
- [ ] `check` とCIが通る。
- [ ] `INTERNET` と `android.car` の検査が、わざと違反させると失敗することを確かめ、元に戻した。
- [ ] 確認画面がデバッグ版だけに含まれる。
- [ ] プロパティの表が埋まっている。または「エミュレータ未確認」と手順書がある。
- [ ] CLAUDE.mdのコマンドが、実際のタスク名と一致している。

## 終わり方

[共通の手順](README.md#終わり方)に従う。
