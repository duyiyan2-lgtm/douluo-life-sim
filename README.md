# 斗罗人生

《斗罗大陆：人生模拟器 V1.0》的安卓客户端。提示词已内置，对话、面板、存档都在一个干净的深色界面里完成，不用再往网页里粘贴长文本。

> 个人学习项目，与《斗罗大陆》原作及权利方无关。

## 安装

1. 把 `app/build/outputs/apk/debug/app-debug.apk` 传到手机。
2. 打开「允许安装未知来源」。
3. 安装后点开「斗罗人生」。

首次启动会弹出设置：

- **SpaceXAI**（默认）：到 [console.x.ai](https://console.x.ai) 创建 Key，模型选 `grok-4.5` 或 `grok-4.6`
- **DeepSeek**：到 [platform.deepseek.com](https://platform.deepseek.com) 创建 Key，模型选 `deepseek-chat`

Key 只存在本机。

## 用法

- 先报名字，可顺带说想要的武魂
- 顶下一排：武魂 / 任务 / 地图 / 背包 / 拍卖行 / 提示
- 书签：向主持人要一份存档快照（同时写入本地）
- 设置里可复制快照、粘贴读取、新开一局

## 自己编译

用 Android Studio 打开本目录，或：

```powershell
cd C:\Users\duyiyan\Documents\douluo-life-sim
.\gradlew.bat assembleDebug
```

产物：`app\build\outputs\apk\debug\app-debug.apk`
