# P4 Car APIと権限の確認手順

車載エミュレータで `car` のデバッグ版を動かし、T-14、T-17、T-18を確かめる。CarServiceの異常終了（OQ-3）の手順も含む。

エミュレータの用意とアプリの入れ方は、[P1の手順](p1-property-probe.md)の1と2に従う。API 36.1では、イメージを `system-images;android-36.1;android-automotive;arm64-v8a` に替える。メモリが8GBのマシンでは、2台を同時に動かすと起動に10秒以上かかるため、1台ずつ動かす。

## 準備

値の変更には `adb root` が要る。userdebugのイメージ（Google APIs）だけで使える。

```bash
export ANDROID_SERIAL=<adb devicesで調べたID>
PKG=com.io.aaos.vehicle.dashboard
USER_ID=$(adb shell am get-current-user | tr -d '\r')
adb root && adb wait-for-device
vhal() { adb shell dumpsys android.hardware.automotive.vehicle.IVehicle/default --set "$@" -a 0; }
adb shell am start --user "$USER_ID" -n $PKG/$PKG.feature.drive.DriveActivity
```

「Car data」の画面から変える場合は、同じプロパティを同じ値にする。

## T-14 エミュレータの値

ギアがP、車速が0のまま、上から順に実行する。

| コマンド | 期待する表示 |
| --- | --- |
| `vhal 0x11600309 -f 90000`（`EV_BATTERY_LEVEL`） | 残量60% |
| `vhal 0x1160030D -f 120000`（`EV_CURRENT_BATTERY_CAPACITY`） | 残量75% |
| `vhal 0x1160030D -f 0` | 残量60%（`INFO_EV_BATTERY_CAPACITY` の150000Whを使う） |
| `vhal 0x1160030D -f 150000` | 残量60% |
| `vhal 0x11600308 -f 123900`（`RANGE_REMAINING`） | 航続可能距離123km |
| `vhal 0x1120030B -i 1`（`EV_CHARGE_PORT_CONNECTED`） | ケーブル接続中 |
| `vhal 0x1160030C -f 50000000`（`EV_BATTERY_INSTANTANEOUS_CHARGE_RATE`） | 充電中50.0kW |
| `vhal 0x11200402 -i 0`（`PARKING_BRAKE_ON`） | パーキングブレーキ解除 |
| `vhal 0x11600703 -f 18.5`（`ENV_OUTSIDE_TEMPERATURE`） | 外気温19℃ |
| `vhal 0x11400400 -i 2` と `vhal 0x11600207 -f -2`（`GEAR_SELECTION`、`PERF_VEHICLE_SPEED`） | ギアR、7km/h。制限中の表示 |
| `vhal 0x11400400 -i 1` と `vhal 0x11600207 -f 0` | ギアN、0km/h |
| `vhal 0x11400400 -i 8` と `vhal 0x11600207 -f 27.78` | ギアD、100km/h |
| `vhal 0x11400400 -i 16`（1速） | ギア「—」 |
| `vhal 0x11600207 -f 0` と `vhal 0x11400400 -i 4` | ギアP。制限なしの表示に戻る |
| `vhal 0x11100102 -s NewModel`（`INFO_MODEL`）の後に車両情報を開く | 車種NewModel |

低残量の警告：

| 操作 | 期待する表示 |
| --- | --- |
| `vhal 0x11600309 -f 30000` | 20%、警告あり |
| `vhal 0x11600309 -f 31500` | 21%、警告が続く |
| 設定を開き、7秒待って戻る | 警告が続く |
| ホームに移り、8秒待って戻る | 警告が続く |
| `vhal 0x11600309 -f 33000` | 22%、警告が消える |
| `vhal 0x11600309 -f 31500` | 21%、警告なし |

購読の停止：ホームに移って10秒待ち、次を実行する。アプリだけが使う `EV_BATTERY_LEVEL`（`0x11600309`）が一覧にないこと。

```bash
adb shell dumpsys car_service --services CarPropertyService | grep -E '11600309|EV_BATTERY_LEVEL'
```

## T-17 権限

始める前に、権限を入れた直後の状態に戻す。

```bash
for P in CAR_SPEED CAR_ENERGY; do
  adb shell pm revoke --user "$USER_ID" $PKG android.car.permission.$P
  adb shell pm clear-permission-flags --user "$USER_ID" $PKG android.car.permission.$P user-set user-fixed
done
```

| 操作 | 期待する結果 |
| --- | --- |
| 走行画面を開く | 車速、残量、航続可能距離が「権限がありません」。案内が出て、ほかの項目は表示される |
| 設定で「電池の権限を許可する」を押し、許可する | 電池だけが許可になる。走行画面に残量が出て、車速は「権限がありません」のまま |
| 設定で「車速の権限を許可する」を押し、拒否する | 許可のボタンが残る |
| もう一度押し、「今後表示しない」を選ぶ | 「OSの設定を開く」ボタンに替わる |
| そのボタンからOSの設定を開き、許可して戻る | 「許可されています」に変わり、走行画面に車速が出る |
| 表示中に、OS側で電池の権限を取り消す | アプリが再起動する。開き直すと電池だけが「権限がありません」 |

押した時点で制限中なら何もしないことは、自動テストで確かめる。走行中はOSが設定画面を遮り、ボタンを押せないため。

## T-18 2つの購読方式

API 34-ext9（`registerCallback`）とAPI 36.1（`subscribePropertyEvents`）の両方でT-14を行い、表示が同じになることを確かめる。

API 36.1では、次のログが出ないことも見る。出た場合は、古い方式に切り替わっている。

```bash
adb logcat -d | grep 'PropertySubscriber: subscribePropertyEvents'
```

## OQ-3 CarServiceの異常終了

エミュレータだけで行う。

```bash
adb logcat -c
adb shell 'kill -9 $(pidof com.android.car)'
adb logcat -s CarConnection:I
```

`disconnected` の後に `connected` が出て、`generation` が増えること。切断中は全項目が「—」で、制限中の表示になる。車両情報を開いたまま行うと、再接続後に読み直した値が出る。

## 記録

2027年1月2日に、ビルド0.4.0（デバッグ版）で確かめた。画面の言語は英語。値は上の `vhal` で変えた。「Car data」の画面からの変更は未確認。

| 項目 | API 34-ext9（リビジョン6） | API 36.1（リビジョン2） |
| --- | --- | --- |
| T-14 走行画面と電池の全項目 | 合格 | 合格（容量の変更と電池の画面は未確認） |
| T-14 車両情報の変更 | 合格（再接続での読み直しで確認） | 未確認 |
| T-14 低残量の警告 | 合格 | 一部だけ確認（21%でホームから戻っても続く） |
| 購読の停止 | 合格 | 合格 |
| T-17 権限 | 合格 | 一部だけ確認（片方の拒否の表示、確認画面が出ること） |
| T-18 表示が同じになる | 合格 | 合格（切り替えのログなし） |
| OQ-3 切断の通知と再接続 | 合格（3回） | 合格（1回。エミュレータ2台の同時実行で、再接続に約35秒かかった） |

- 外気温は、確認時には−3.5℃で試し、どちらの版でも−3℃と表示された。
- API 36.1で権限を取り消した直後の1回目の起動は、表示まで16.6秒かかり、その時点では一部の値が「取得できません」だった。続けて3回起動し直し、すべて正常に表示された。エミュレータ2台の同時実行による遅れと考えている。
