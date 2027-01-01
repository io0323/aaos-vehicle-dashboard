# P2 ドメイン層とデモのデータ

- ブランチ：`feature/p2-domain-demo`
- 前フェーズのタグ：`v0.1.0`
- 完了後のタグ：`v0.2.0`

## 目的

画面と車両に依存しない計算規則を固め、車がなくても同じ結果を再現できるデモのデータを作る。

## 始め方

[共通の手順](README.md#始め方)に従う。

## 読む章

- 基本設計書：3章、8章
- 詳細設計書：2章、7章、9章（T-01〜T-05、T-12）
- `docs/open-questions.md`：P1の結果

## 作業

### 1. モデルとインターフェース

- 基本設計書3章のモデルと、`VehicleRepository`、`DrivingRestrictionRepository`、`SettingsRepository` を作る。
- `TripRepository` と走行記録のモデルは、P6で作る。
- 単位は `value class` で区別する。

### 2. 計算（テストを先に書く）

- `displaySpeed`、`batteryPercent`、`nextBatteryWarning`、`chargingState` と、値の組み合わせの関数を作る。
- 残量は、Doubleで掛け算を先に行う。0〜100%の全整数が一致することをテストする。
- `NaN` と無限大は `Unavailable` にする。
- `ObserveDriveStatus`、`CalculateBatteryPercent`、`EvaluateBatteryWarning`、`GetVehicleInfo` を作る。
- 警告の前の状態は `EvaluateBatteryWarning` の中で流れとして持ち、共有の可変変数に置かない。

### 3. デモ

- `DemoScenario` に、詳細設計書7章の表をそのままデータとして書く。
- `DemoPlayer` は時計を外から受け取り、経過秒から状態を計算する。車速と残量は直線で補い、そのほかは直前の時点の値を保つ。
- シナリオの選択、一時停止、再開を用意する。画面はP3で作る。
- `FakeVehicleRepository` と `FakeRestrictionRepository` を作り、`demo` でHiltにつなぐ。
- 225〜240秒の切断では、全項目を `Unavailable`、走行制限を `Restricted` にする。

### 4. `car` の仮の実装

- `:data:car` に、全項目 `Unavailable`、走行制限 `Restricted` を返す仮の実装を置き、`car` もビルドと起動ができる状態を保つ。P4で置き換える。
- `:data:local` に、メートル法を返すだけの仮の `SettingsRepository` を置く。P6で置き換える。

## やらないこと

- 画面、走行記録、Car APIの購読。

## 完了条件

- [ ] T-01〜T-05が通る。
- [ ] T-12のうち警告の部分が通る。仮の時計で、75秒の時点では警告がなく、76秒で出て、155秒で消える。
- [ ] `:domain` の行カバレッジが90%以上。
- [ ] `:domain` にAndroidへの依存がない。
- [ ] `car` と `demo` が起動する。起動を確かめられない場合は「未確認」と書く。

## 終わり方

[共通の手順](README.md#終わり方)に従う。
