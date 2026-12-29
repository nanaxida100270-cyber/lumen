# Lumen · 柔光画质助手

堡垒之夜移动端画质助手 · LSPosed 模块（libxposed API 101）

作者：nanaxida100270-cyber
仓库：https://github.com/nanaxida100270-cyber/lumen

## 功能
- 设备伪装：Build 字段 / 系统属性 / 设备信息表 → SM8750（可切换 SM8650、MT6991）
- 高刷回报：Display.getRefreshRate 返回不低于 120Hz
- 内存上报：MemoryInfo.totalMem → 16GB
- 柔光玻璃控制台：WebView 前端 + libxposed 远程配置

## 使用
1. 下载 Actions 里的 Lumen-apk 安装
2. LSPosed 启用 Lumen，作用域勾选 Fortnite Mobile
3. 打开 Lumen 调整开关，重启游戏进程

## 更新
- 1.0.0 首个版本：重写 Hook 逻辑，加入配置通道与柔光玻璃界面

## 免责声明
本项目仅用于技术研究与学习，只修改游戏读取到的设备信息，不包含任何作弊功能。使用产生的一切风险由用户自行承担，请遵守 Epic 用户协议。

## License
见 LICENSE
