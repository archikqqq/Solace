# Third-party notices

Solace uses the following components. Their original licenses continue to apply.

| Component | License and source |
| --- | --- |
| AndroidLibXrayLite (`libXray.aar`) | [LGPL-3.0](licenses/LGPL-3.0.txt), [release v26.10.31](https://github.com/2dust/AndroidLibXrayLite/releases/tag/v26.10.31), [source](https://github.com/2dust/AndroidLibXrayLite/tree/2ffe5f794a32ba15b122e177b5acffc6f11c4959). SHA-256 `2efdf731b1ed624eb1cb0d5a4d0aa95c0672e89f9702226d1ba2dc90308630b6`. |
| Xray-core inside AndroidLibXrayLite | [MPL-2.0](licenses/MPL-2.0.txt), [source at `a4a3dff5b20c`](https://github.com/XTLS/Xray-core/tree/a4a3dff5b20c2faae567b742c172c7b95e75c083). The versions and checksums of Go dependencies are in the wrapper's `go.mod` and `go.sum`. |
| Xray geo databases | AndroidLibXrayLite's [asset generator](https://github.com/2dust/AndroidLibXrayLite/blob/2ffe5f794a32ba15b122e177b5acffc6f11c4959/gen_assets.sh) uses [v2ray-rules-dat](https://github.com/Loyalsoldier/v2ray-rules-dat) ([GPL-3.0](licenses/GPL-3.0.txt)) and [Loyalsoldier GeoIP](https://github.com/Loyalsoldier/geoip) ([CC BY-SA 4.0](licenses/CC-BY-SA-4.0.txt)). GeoLite2 data is provided by [MaxMind](https://www.maxmind.com). |
| HEV Socks5 Tunnel 2.20.0 | [MIT notice and SHA-256](NOTICE-hev-socks5-tunnel.txt), [release](https://github.com/heiher/hev-socks5-tunnel/releases/tag/2.20.0), [source](https://github.com/heiher/hev-socks5-tunnel/tree/2.20.0). |
| Chumpy subscription code | [MIT notice](licenses/NOTICE-Chumpy.md), [source](https://github.com/ChumpyXray/Chumpy). |
| AndroidX, Jetpack Compose, Kotlin, Kotlin Coroutines, OkHttp, Okio | [Apache-2.0](licenses/Apache-2.0.txt). Sources [AndroidX](https://android.googlesource.com/platform/frameworks/support/), [Kotlin](https://github.com/JetBrains/kotlin), [Coroutines](https://github.com/Kotlin/kotlinx.coroutines), [OkHttp](https://github.com/square/okhttp), [Okio](https://github.com/square/okio). OkHttp's [Public Suffix List](https://publicsuffix.org/list/) is covered by [MPL-2.0](licenses/MPL-2.0.txt). |
| Inter typeface | [SIL Open Font License 1.1](https://github.com/rsms/inter/blob/master/LICENSE.txt). The full notice is in `res/raw/inter_license.txt` and `docs/inter-license.txt` in the [Solace source](https://github.com/archikqqq/Solace). |

The Go and HEV dependency notices are included in [native-dependencies.txt](licenses/native-dependencies.txt).

## Source and rebuilding

The [Solace releases](https://github.com/archikqqq/Solace/releases) link to the source archive for the corresponding tag. The repository contains the application source and Gradle build instructions. The AndroidLibXrayLite source and its build recipe are linked above. To rebuild Solace with a modified version of that library, replace `app/libs/libXray.aar` with the locally rebuilt AAR and run the debug build command in the README. You can install that build using an Android debug key.
