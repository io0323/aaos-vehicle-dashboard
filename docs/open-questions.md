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

## プロパティの確認結果（P1で記入）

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

<!-- 追加するときの形式
### OQ-N 件名
- 状態：
- 分かったこと：
- 選択肢：
- 推奨案または決定：
- 影響する設計書の章：
-->
