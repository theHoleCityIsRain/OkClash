# OKClash

基于 [Clash Meta for Android (CMFA)](https://github.com/MetaCubeX/ClashMetaForAndroid) 的 Android 大屏客户端，针对电视、平板等场景优化操作体验。

## 界面

电视 / 平板首页：

![首页](docs/home.jpg)

节点选择（分组/节点列表、测速与延迟）：

![节点](docs/nodes.jpg)

订阅配置（标题栏同步、新建，每条右侧编辑）：

![订阅配置](docs/profiles.jpg)

新建配置（横屏两列，竖屏单列）：

![新建配置](docs/new-profile.jpg)

## 相比原版的改动

- **大屏首页**：Compose 卡片式布局，方向键即可完成全部操作
- **状态显示**：首页实时显示运行状态，无需进入设置查看
- **剪切板导入**：新建配置时可读取剪切板中的 https 链接，电视上免输入
- **深色主题**：大屏模式自动使用深色主题
- **多语言**：新增文案已适配 简中 / 繁中 / 英 / 日 / 韩 / 俄 / 越
- **包体精简**：仅保留 arm64-v8a + armeabi-v7a

## 电视上如何导入配置

大屏设备没有键盘，可借助 [OkPlayer](https://okplayer.online) 的跨屏剪切板完成：

1. 手机或平板打开 OkPlayer，进入 **设备管理**；
2. 选择 **推送剪切板内容**，把配置链接推送过去；
3. 电视上打开 OKClash → **订阅配置** → `+` → **从剪切板**；
4. 自动读取并完成创建。

![设备管理 - 推送剪切板](docs/clipboard-push.webp)

## 下载

APK 请到 Releases 页面获取：[Gitee](https://gitee.com/zhenguansoft/OkClash/releases) / [GitHub](https://github.com/theHoleCityIsRain/OkClash/releases)。

## 编译

需要：JDK 17、Android SDK（platform 35、NDK 29.0.14206865、CMake 3.22.1）、Go 1.22+。

```bash
# Gitee
git clone --recursive https://gitee.com/zhenguansoft/OkClash.git
# 或 GitHub
git clone --recursive https://github.com/theHoleCityIsRain/OkClash.git
cd OkClash
export PATH=/path/to/go/bin:$PATH
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
./gradlew :app:assembleMetaRelease
```

产物：`app/build/outputs/apk/meta/release/`

## 说明

本项目仅提供客户端软件，不包含任何服务器、账号或内容资源。

## License

GPL-3.0，与原项目一致；原始代码版权归 [MetaCubeX](https://github.com/MetaCubeX) 所有。
