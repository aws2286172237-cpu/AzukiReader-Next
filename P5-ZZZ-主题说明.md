# AzukiReader：新艾利都 / 怪盗波普主题

## 本次实现

- 在「设置 → 外观 → 主题风格」加入 `新艾利都 / 怪盗波普`，持久化值为 `signal_p5_zzz`。
- 使用 P5 的猩红、黑白剪纸与斜切形状，叠加绝区零绳网终端的荧光黄、青蓝和扫描线装饰。
- 全局应用配色、标题字重、卡片形状、顶栏强调线及背景纹理；主题预览同时展示 P5 与 ZZZ 素材。
- 书架顶部显示最多三本书的选书卡片。点击仍走原阅读回调，长按仍走原详情回调；私密书籍保留验证分流并遮蔽书名与封面。
- AI 对话加入 P5 玩家 / ZZZ 绳网名牌和角色气泡边框，不改变消息数据、发送、复制、重试或分支逻辑。
- 阅读器正文与翻页代码未改，继续使用原阅读设置和文字排版。

## 素材来源

素材来自游戏官方公开页面，仅用于本地主题装饰；没有把官方图像标注为原创。

- Persona 5 Royal 官方站：<https://persona.atlus.com/p5r/>
- P5 官方红色斜线：<https://persona.atlus.com/p5r/resources/img/p5r/bg_red_line_01b044042d3de0bf2fa64ba808a727f6.png>
- P5R 官方 Logo：<https://persona.atlus.com/p5r/resources/img/p5r/fv_logo_ae5920709075a263e06ab44c15fef53e.png>
- 绝区零官方站：<https://zenless.hoyoverse.com/en-us/>
- 绝区零官方站 Open Graph 主视觉：<https://fastcdn.hoyoverse.com/mi18n/nap_global/m20261104hy3hysf0g0/upload/80d59ae462765bb2110e26df63bae1ea_3092610624453743844.jpg>

## 构建记录

源码目录：`/root/workspace/AzukiReader/AzukiReader`

本地 Gradle 为 9.8.0、JDK 21、ARM64。构建任务为 `:app:assembleAppCoreDebug`。本地实际构建进入 Android 资源、KSP 和 dex 合并任务后停滞，最终进程退出且未产出 APK；本轮 `app/build` 新增/改写的 1,316 个临时中间文件已清理。

已添加 GitHub Actions workflow：仓库根目录 `.github/workflows/android-cloud-build.yml`。它在 `p5-zzz-theme-cloud` 分支推送时安装 Android SDK 37.1 并构建 `appCoreDebug`，APK 以 14 天 artifact 保存。主题源码快照已提交至本地分支 `p5-zzz-theme-cloud`，commit `c75dfcf`。推送因本机没有 GitHub CLI 或 HTTPS 凭据而失败，云端 workflow 尚未启动；完成 GitHub 登录后运行 `git push -u origin p5-zzz-theme-cloud` 即可触发。
