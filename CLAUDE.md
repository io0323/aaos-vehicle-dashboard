# CLAUDE.md

Android Automotive OS向けのEV車両情報ダッシュボード。Kotlin、Jetpack Compose、クリーンアーキテクチャ。
自動車メーカーの標準搭載アプリを想定し、Google Playには配信しない。検証はすべて車載エミュレータで行う。

## 設計書（正とする順）

1. `docs/design/01-requirements.md` 要件定義書
2. `docs/design/02-basic-design.md` 基本設計書
3. `docs/design/03-detailed-design.md` 詳細設計書

- 実装の粒度で食い違うときは詳細設計書に従い、食い違いを `docs/open-questions.md` に書く。
- 要件そのものと食い違うときは実装を止め、選択肢と推奨案を添えて報告する。
- 設計書のコードは未コンパイルの抜粋。コンパイルに必要な修正はしてよいが、動作は変えない。
- フェーズの指示は `docs/prompts/` にある。指示されたフェーズだけを実装する。

## 絶対に守ること

1. `android.car` を使うのは `:data:car` だけ。
2. `:domain` はKotlinのJVMモジュール。Androidのクラスを使わない。
3. `:feature:*` 同士、`:data:*` 同士は依存しない。
4. `distractionOptimized` を宣言するのは `DriveActivity` だけ。
5. 走行制限は `CarUxRestrictionsManager` だけで判定する。車速やギアから推測しない。
6. 走行制限の初期値、取得失敗、切断中は `Restricted`。
7. 車両の値は `VehicleValue` の4状態で渡す。null、0、古い値で代用しない。
8. `INTERNET` 権限を追加しない。ライブラリが追加した場合も取り除く。
9. 車速や残量などの値を、リリース版のログに出さない。
10. `signature|privileged` の権限が必要なプロパティ（ドア、タイヤ、走行距離）を使わない。

## モジュール

| モジュール | 役割 | 依存先 |
| --- | --- | --- |
| `:app` | 起動、Hiltの組み立て、走行記録の開始と停止 | すべて |
| `:feature:drive` | 走行用Activityと走行画面 | `:domain`、`:core:ui` |
| `:feature:detail` | 詳細用Activityと、電池・車両情報・走行記録・設定の画面 | `:domain`、`:core:ui` |
| `:core:ui` | テーマ、共通部品 | なし |
| `:domain` | モデル、インターフェース、UseCase | なし |
| `:data:car` | Car API（`car` だけに組み込む） | `:domain` |
| `:data:fake` | デモ（`demo` だけに組み込む） | `:domain` |
| `:data:local` | Room、DataStore | `:domain` |

- パッケージの先頭：`com.io.aaos.vehicle.dashboard`
- minSdk 33。ビルドの種類は `car` と `demo`。
- 依存ライブラリの版は `gradle/libs.versions.toml` だけで管理する。

## コマンド

```bash
./gradlew assembleCarDebug assembleDemoDebug   # ビルド
./gradlew check                                # 静的解析、単体テスト、INTERNETとandroid.carと依存の検査
./gradlew :domain:koverVerify                  # ドメイン層の行カバレッジ90%以上
./gradlew verifyRoborazziDebug                 # 画面の画像比較。基準はCIの画像（OQ-10）。Macでは角丸の縁の差で失敗する
```

タスク名が実際と違う場合は、この表を正しい名前に直す。

## 書き方

- 画面の状態はViewModelごとに1つの `UiState`（`StateFlow`）。操作は `onEvent` で渡す。
- 画面では `collectAsStateWithLifecycle` を使う。
- 時計、Dispatcher、`CoroutineScope` はコンストラクタで受け取る。直接 `System.currentTimeMillis()` を呼ばない。
- `CancellationException` を握りつぶさない。`runCatching` で中断関数を囲まない。
- `:data:*` の実装クラスは `internal`。公開するのはHiltのモジュールだけ。
- 画面の文字列はすべてリソースに置き、日本語と英語をそろえる。
- コメントは「なぜ」だけを日本語で書く。

## テスト

- ドメイン層は、実装より先にテストを書く。
- テストの名前か説明に、詳細設計書9章のID（`T-01` など）を入れる。
- 実際に待つテストを書かない。仮の時計と `runTest` を使う。
- 失敗するテストを、削除、無効化、条件の緩和で通さない。
- 実行していない確認を「確認済み」と書かない。エミュレータで未確認の項目は未確認と報告する。

## 進め方

- フェーズごとに `feature/pN-<名前>` ブランチを切る。`main` に直接コミットしない。
- 完了条件を満たすまで、次のフェーズに進まない。
- 細かい未指定事項は妥当な案で決めて進め、判断を `docs/open-questions.md` に残す。
- PRの作成までがClaude Codeの担当。マージはioが「Create a merge commit」で行う。
- タグは次のフェーズの最初に、マージ済みの `main` に付ける。マージ済みのブランチもそのとき削除する。
- コミットは Conventional Commits（`feat:`、`fix:`、`test:`、`docs:`、`build:`、`ci:`）。説明は日本語。
- APKの署名鍵、`local.properties`、個人の情報をコミットしない。
