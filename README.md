# 周师课表（ZhouShiKeBiao）

周口师范学院课表 App：本地离线查看课表 + 内嵌教务系统（账号密码登录）→ 一键同步最新课表、查成绩 / 考试 / 选课 / 评教。

- 应用名：周师课表
- 包名：`com.zknu.timetable`
- 版本：1.1（versionCode 2）
- minSdk 21 / targetSdk 33 / compileSdk 33
- 无第三方依赖，仅用 Android Framework API

## 首次使用

App 内置的是一份**示例课表**（虚构课程，仅用于演示界面）。拿到真实课表只需三步：

1. 「教务」页 → 打开教务系统 → 用本人学号密码登录（密码不保存，只依赖 Cookie 维持登录态）；
2. 登录后页面右下角出现「⟳ 同步课表到App」，点一下；
3. 提示「课表已更新：N 条记录」后自动回到课表页。

## 功能

| 模块 | 说明 |
| --- | --- |
| 课表 | 7 天 × 6 个时段（1-2 / 3-4 / 中午 / 5-6 / 7-8 / 9-10），左右滑动切周，单双周自动过滤，当前周自动定位 |
| 今日 | 今日课程列表、进行中 / 已结束标记、下节课倒计时 |
| 课程 | 本学期课程清单 + 学分统计，点开看教师、课程代码、全部上课时间地点 |
| 教务 | 打开教务系统（WebView 内登录）、一键更新课表、常用功能快捷入口、当前数据来源信息 |
| 设置 | 第1周开学日期、学期总周数、深浅色主题、恢复内置课表 |

## 数据流

1. 内置一份课表快照（`app/src/main/assets/index.html` 中的 `COURSES`），断网也能用。
2. 用户在「教务」页打开 `https://jwgl.zknu.edu.cn/`，在 WebView 里用学号密码登录（**密码不保存**，只依赖系统 Cookie 维持登录态）。
3. 登录后页面右下角出现「⟳ 同步课表到App」悬浮按钮，点击执行 `assets/sync.js`：
   - 从页面识别学号与当前学年学期；
   - 请求 `个人课表` 报表接口，解析成 `{code,name,teacher,credit,entries[]}`；
   - 通过 `Android.saveSchedule(json)` 交给原生层写入 SharedPreferences；
   - 网页端 `window.onScheduleUpdated()` 重新渲染，Toast 提示更新条数。

## 目录结构

```
周师课表-源码/
├── build.gradle / settings.gradle / gradle.properties   # 可用 Android Studio 直接打开
├── build.sh                                             # 无 Gradle 的命令行构建脚本
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/zknu/timetable/MainActivity.java    # 双 WebView + JS Bridge + 返回键
        ├── assets/
        │   ├── index.html                               # 课表 UI（离线，含内置数据）
        │   ├── sync.js                                  # 教务系统课表同步逻辑
        │   └── inject.js                                # 注入到教务系统页面的同步悬浮按钮
        └── res/
            ├── values/{strings,colors,styles}.xml
            └── mipmap-*/ic_launcher*.png + mipmap-anydpi-v26/*.xml  # 自适应图标
```

## JS Bridge 接口

| 方法 | 作用 |
| --- | --- |
| `Android.getSchedule()` | 读取本机已同步的课表 JSON |
| `Android.saveSchedule(json)` | 保存同步结果并通知网页刷新 |
| `Android.openSchool(菜单名)` | 打开教务系统（可带自动进入的菜单名） |
| `Android.syncNow()` | 在当前教务系统页面执行同步 |
| `Android.clearData()` | 清除本机同步数据 |
| `Android.toast(msg)` | 原生 Toast |

## 手动构建（无 Android Studio）

```bash
BUILD_TOOLS=/path/to/build-tools/34.0.0 \
ANDROID_JAR=/path/to/platforms/android-33/android.jar \
ECJ_JAR=/path/to/ecj-3.33.0.jar \
./build.sh
```

产物：`周师课表.apk`。

签名需要自备 keystore（仓库内不包含任何私钥）：

```bash
keytool -genkey -v -keystore ks.jks -alias zknu -keyalg RSA -keysize 2048 \
        -validity 10000 -storepass 你的口令 -keypass 你的口令 -dname "CN=zknu"
```

## 隐私

- 仓库中不含任何真实学生信息：内置课表为虚构示例，学号、姓名、班级均为占位内容；
- App 不收集、不上传任何数据；同步结果只写入本机 `SharedPreferences`，教务系统密码全程不落盘、不经过任何第三方服务器；
- 仓库不含签名私钥，APK 不提交进源码（随 Release 发布）。

## 注意

- 教务系统接口属于学校内部系统，页面结构变化时同步逻辑可能需要调整，入口集中在 `assets/sync.js`；仅供个人学习使用。
- 单双周、节次时间按学校作息（秋季 10.1-4.30 / 夏季 5.1-9.30）自动切换。
- 第 1 周默认 `2026-08-31`，可在 App 设置里修改。
