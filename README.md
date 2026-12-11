# OKClash

基于 [Clash Meta for Android (CMFA)](https://github.com/MetaCubeX/ClashMetaForAndroid) 修改的电视/手机通用客户端。
内核为 **mihomo**，支持 SS / VMess / VLESS(Reality) / Trojan / Hysteria2 / TUIC / AnyTLS。

## 界面

![电视首页](docs/tv-home.png)

![平板 / 大屏](docs/tablet-home.png)

## 相比原版的改动

- **电视首页**：Compose TV 玻璃质感卡片（启动 / 停止代理、订阅配置、设置、日志、帮助），标题旁「i」关于，遥控器方向键操作
- **运行状态**：首页实时显示「运行中 / 已停止」，通过系统广播同步
- **剪切板导入**：新建配置新增「从剪切板」，自动读取剪贴板里的 `https://` 订阅链接，电视上无需输入
- **电视暗色**：TV 模式强制暗色主题
- **平板适配**：`isTv() || isTablet()` 自动进入大屏首页
- **多语言**：新增文案已翻译为 简中 / 繁中 / 英 / 日 / 韩 / 俄 / 越
- **包体精简**：仅保留 arm64-v8a + armeabi-v7a


## 电视上如何输入订阅链接

电视/盒子没有键盘，手动输入订阅地址很痛苦。推荐用 **OkPlayer 的设备管理**把链接从手机/平板推到电视：

1. 手机和平板打开 OkPlayer → **设备管理**；
2. 选择 **推送剪切板内容**，把订阅链接复制后推送；
3. 电视上的 OkPlayer 会收到这条剪切板内容；
4. 打开 OKClash → **订阅配置** → `+` → **从剪切板**，自动读取并创建配置。

![设备管理 - 推送剪切板](docs/clipboard-push.webp)

> 除了剪切板，设备管理还支持配置同步、最近数据同步、收藏同步和网盘 Cookie 同步，方便多设备之间共享设置。
> 相关功能由 [OkPlayer](https://okplayer.online) 提供。

## 下载

APK 放在 **发行版（Releases）**，不放进仓库：

- [Releases 页面](https://gitee.com/zhenguansoft/OkClash/releases)
- 通用包直链：
  https://gitee.com/zhenguansoft/OkClash/releases/download/v1.0.0/cmfa-tv-universal.apk

## 编译

需要：JDK 17、Android SDK（platform 35、NDK 29.0.14206865、CMake 3.22.1）、Go 1.22+。

```bash
git clone --recursive https://gitee.com/zhenguansoft/OkClash.git
cd OkClash
export PATH=/path/to/go/bin:$PATH
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
./gradlew :app:assembleMetaRelease
```

产物：`app/build/outputs/apk/meta/release/`

## 说明

仅提供网络代理能力，不提供任何订阅或节点；请自行准备订阅链接，遵守当地法律法规。

## License

GPL-3.0，与原项目一致。原始代码版权归 [MetaCubeX](https://github.com/MetaCubeX) 所有。
