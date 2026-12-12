<p align="center">
  <img src="docs/images/icon.png" width="112" alt="AzukiReader Next 应用图标" />
</p>

<h1 align="center">AzukiReader Next</h1>

<p align="center">
  基于 Legado (MD3) 与 AzukiReader 深度美化的现代化 Android 开源阅读器<br/>
  液态玻璃动效 · 多主题引擎 · 双排位移书架 / 3D 立体书架 · 5 种发现排版 · 精选阅读预设 · AI 自动插图
</p>

<p align="center">
  <a href="https://github.com/aws2286172237-cpu/AzukiReader-Next/releases/latest">
    <img src="https://img.shields.io/github/v/release/aws2286172237-cpu/AzukiReader-Next?style=flat-square&label=Release" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-120Hz%20Optimized-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
</p>

---

## 核心特性

### 1. 液态玻璃与多引擎主题系统
- **多风格主题引擎**：支持 **Material 3 / Miuix / COUI / Mochi** 自由切换，并与主题配色完全解耦。
- **ColorOS 16 液态玻璃质感**：悬浮底栏胶囊、圆形功能按钮、下拉菜单与阅读器弹窗统一支持通透磨砂玻璃与顶部渐进式模糊，可自由调节**模糊强度**与**不透明度**。
- **纯白极简与彩色融色**：新增**纯白主题色**（中性克制黑白，杜绝默认蓝紫杂色）；切换彩色主题时底栏与玻璃按钮自动柔和融色。
- **全界面扁平化模式**：一键关闭毛玻璃、阴影与浮卡，切换为无分割线、融入背景的极简平铺布局。
- **自定义背景图**：Edge-to-Edge 全屏铺底 + 自适应柔和雾化蒙版，兼顾壁纸氛围与文字可读性。

### 2. 书架重构：3D 立体书架 & 双排反向位移书封
- **3D 立体书架**：居中展示、完整描边渲染，支持无限循环与自定义展示数量。
- **双排反向无缝位移书封**：可在「书架布局」中一键切换，上下两排竖版书封全宽贴边反向匀速流动，上滑自动收拢停靠并无缝衔接下方书目列表。
- **流畅手势与 120Hz 优化**：GPU 友好的 `graphicsLayer` 动画规范、高频滚动进度量化与状态隔离，大幅减少滑动掉帧与切换卡顿。

### 3. 发现页 5 种可切换排版视图
支持在发现页右上角菜单一键切换并持久化记忆：
1. **拼接封面墙**：满宽大小竖版书封混拼。
2. **焦点 5 本叠层轮播**：对称 5 本景深放大轮播 + 上滑展开书名/简介/详情过渡动画。
3. **番茄错落双列瀑布流**：等宽大封面 + 左右错位起始偏移。
4. **胶囊元数据列表**：清晰展示分类、字数、书源标签与简介。
5. **极简三列海报墙**：高占比 2:3 竖版画廊视图。

### 4. 精选阅读排版与阅读器体验
- **4 套精调阅读预设**：内置 **默认 / 番茄 / 微信读书 / 起点**（含定制哑光细纸纹背景图 `qidian_paper.jpg`），针对字号、行距、段距、边距与章节标题留白进行像素级调校。
- **通栏渐隐阅读菜单**：顶栏与底栏贴近正文一侧采用柔和渐隐过渡，目录、更多、摘录书签统一为与当前阅读背景和谐融色的玻璃浮层。
- **AI 自动插图**：独立 `ai/illustration` 模块，支持免费免 Key 模式（Pollinations.ai）与自定义 OpenAI 兼容生图接口，按页间隔异步生成并本地缓存，不阻塞翻页。

---

## 下载与安装

前往 [**Releases 页面**](https://github.com/aws2286172237-cpu/AzukiReader-Next/releases) 下载最新安装包：
- `*-arm64-v8a-release.apk`：**推荐**，适用于绝大多数现代 64 位 Android 手机（体积更小）。
- `*-universal-release.apk`：通用架构安装包（兼容 32/64 位设备）。
- `Source code (.zip / .tar.gz)`：对应版本的完整源码归档。

> 要求 Android 8.0（API 26）及以上系统。

---

## 致谢与上游项目

本项目在以下优秀开源项目基础上进行二次定制与界面重构，特此致谢：

| 上游项目 | 使用与参考部分 |
| --- | --- |
| [HapeLee / legado-with-MD3](https://github.com/HapeLee/legado-with-MD3) | Android 阅读核心、Jetpack Compose 架构、书源引擎、数据库、缓存与同步能力 |
| [P5UEDGK / Wenku8_Flutter](https://github.com/P5UEDGK/Wenku8_Flutter) | 档案式排版美学、立体书架与玻璃导航灵感参考 |
| **AzukiReader** | 基础工程与档案书架、朗读统一及阅读统计基线 |

---

## 本地构建说明

项目位于仓库内 `AzukiReader/` 目录，要求 **JDK 21** 与 **Android SDK (`platforms;android-37.1`, `build-tools;37.0.0`)**：

```bash
cd AzukiReader
./gradlew :app:assembleAppCoreDebug
```

如需构建签名 Release 版本，可通过 `-PRELEASE_STORE_FILE` 等参数传入签名密钥库路径与口令。
