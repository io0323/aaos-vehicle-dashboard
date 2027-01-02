# P1 プロパティの確認手順

車載エミュレータで `PropertyProbeActivity` を開き、13プロパティを読めるかを調べる。結果は [未決事項](../open-questions.md#プロパティの確認結果p1で記入) の表に書く。

> 2027年1月2日に、API 34-ext9のエミュレータで手順2〜5を実行した。手順1は、作成済みの仮想デバイスを使ったため実行していない。手順4の値は、「Car data」の画面ではなく下のコマンドで変えた。

## 1. エミュレータを作る

Android Studioで作る場合：

1. SDK Managerの「SDK Platforms」で「Show Package Details」を選び、API 34-ext9の「Android Automotive with Google APIs」を入れる。名前に「Google Play」が付くイメージは使わない。
2. Device Managerで「Automotive (1408p landscape)」を選び、入れたイメージで仮想デバイスを作る。

コマンドで作る場合（Appleシリコン。Intelのマシンでは `arm64-v8a` を `x86_64` に替える）：

```bash
SDK=~/Library/Android/sdk
IMAGE='system-images;android-34-ext9;android-automotive;arm64-v8a'
$SDK/cmdline-tools/latest/bin/sdkmanager "$IMAGE"
$SDK/cmdline-tools/latest/bin/avdmanager create avd -n aaos_34 -k "$IMAGE" -d automotive_1408p_landscape_with_google_apis
$SDK/emulator/emulator -avd aaos_34
```

## 2. アプリを入れて権限を与える

ほかの端末が動いているときは、`adb devices` で調べたIDを `export ANDROID_SERIAL=<ID>` で指定する。

```bash
./gradlew assembleCarDebug
PKG=com.io.aaos.vehicle.dashboard
USER_ID=$(adb shell am get-current-user | tr -d '\r')
adb install --user "$USER_ID" -r app/build/outputs/apk/car/debug/app-car-debug.apk
adb shell pm grant --user "$USER_ID" $PKG android.car.permission.CAR_SPEED
adb shell pm grant --user "$USER_ID" $PKG android.car.permission.CAR_ENERGY
```

車載ではユーザーIDが0とは限らないため、毎回調べる。

## 3. 確認画面を開く

ギアはPにしておく。確認画面は走行中の表示を宣言していないため、走行制限中はOSが遮る。

```bash
adb logcat -c
adb shell am start --user "$USER_ID" -n $PKG/$PKG.data.car.probe.PropertyProbeActivity
adb logcat -s PropertyProbe:I
```

1項目が1行で出る。先頭の行は、API、製品名、ABIを示す。

```text
<プロパティ名>: config=<present|null|exception=…>, <権限>=<granted|denied>, <status=…, value=…|exception=…>
```

| 出力 | 表の書き方 |
| --- | --- |
| `config=present` | 対応：あり |
| `config=null` | 対応：なし |
| `status=AVAILABLE, value=…` | 読み取り：可。値を初期値に書く |
| `status=UNAVAILABLE` または `ERROR` | 読み取り：不可。状態を備考に書く |
| `exception=…` | 読み取り：不可。例外名を備考に書く |
| `skipped(API<34)` | API 34未満のため対象外 |

`denied` の項目があれば、手順2の権限を確かめてから読み直す。権限がないだけの項目を「対応なし」と書かない。

## 4. 値を変えて読み直す

1. エミュレータの拡張コントロールの「Car data」で、プロパティの値を1つ変える。
2. 確認画面の「再読み込み」を押す。
3. ログの値が変わったかを、表の「値の変更」に書く。Car dataに項目がなければ「項目なし」と書く。

コマンドで変える場合（userdebugのイメージだけ。`adb root` が要る）：

```bash
adb root && adb wait-for-device
VHAL=android.hardware.automotive.vehicle.IVehicle/default
adb shell dumpsys $VHAL --set 0x11600309 -f 30000 -a 0   # EV_BATTERY_LEVEL
adb shell dumpsys $VHAL --help                           # そのほかの型の書き方
```

ギアをP以外にするか車速を0より大きくして画面が遮られたときは、手順3の `am start` をもう一度実行する。画面は開くたびに読み直す。それでもログが出なければ、「走行制限中は読み直せない」と備考に書く。

## 5. 記録する

1. `docs/open-questions.md` の表と「確認した環境」を埋める。イメージの版はSDK Managerで調べる。
2. OQ-1とOQ-2の状態を「決定」にし、読めない項目の扱いを書く。
3. `EV_CURRENT_BATTERY_CAPACITY` は、値が0でないかも見る。0なら `INFO_EV_BATTERY_CAPACITY` を使う。
