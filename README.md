# 有期 · 倒数日 Android App

一个轻量倒数日 / 待办应用，支持倒数日分类、农历与节气、桌面小组件、系统提醒、待办清单与日期计算。

- 应用名：有期
- 口号：所念有期，回望有时
- 页面：倒数日 / 日历 / 待办 / 计算

## 功能

- 倒数日：分类（生日 / 纪念日 / 节日 / 考试 / 工作 / 旅行 / 生活 / 其他）、每年重复、每月重复、农历重复、提前天数提醒、婚龄称谓
- 日历：农历、节假日与节气标注、周起始日可设置、左右滑动翻页
- 待办：清单分组、截止日期、时间提醒、编辑、搜索、长按查看长文本
- 提醒：系统通知 + 全屏弹窗、开机自动恢复闹钟
- 桌面小组件：显示最近倒数日与待办，支持一键清空通知栏提醒

## 目录结构

```
.
├── android/                  Android 工程（Gradle + Java，无 AndroidX 依赖）
│   ├── app/src/main/assets/index.html   App 内嵌网页（唯一页面）
│   ├── app/src/main/java/...            Java 源码（桥接、提醒、小组件）
│   ├── app/src/main/res/                布局、图标、小组件配置
│   └── keystore.properties.example      签名配置模板（需复制并填写）
├── web/index.html            浏览器直接打开的网页版（与 assets 内页面一致）
├── tests/calendar-type.js    Node 回归测试（日历 / 农历 / 待办逻辑）
└── holidays-source.md        节假日数据来源说明
```

网页版与 `android/app/src/main/assets/index.html` 是同一份内容，修改后需同步两处。

## 构建

环境要求：JDK 17、Android SDK（compileSdk 34）、Gradle 8.9+（AGP 8.7.3 要求）。

```bash
cd android
# 1. 配置签名（本地操作，不要提交）
cp keystore.properties.example keystore.properties
# 编辑 keystore.properties，填入你自己的 .jks 路径与密码

# 2. 构建
gradle assembleDebug assembleRelease
```

产物位于 `android/app/build/outputs/apk/`。

未配置 `keystore.properties` 时仍可构建 debug 包；release 包会使用默认无签名配置，上架前必须用自己的密钥签名。

## 测试

```bash
node tests/calendar-type.js
```

## 安全须知

- `keystore.properties`（含明文密码）与 `*.jks` 签名密钥均已被 `.gitignore` 排除，**不得提交到仓库**。
- 签名密钥一旦泄露，他人可冒充你发布带同一签名的更新包。请离线备份密钥。
- 若曾误提交密钥，应立即在代码托管平台撤销该提交并重新生成签名密钥。

## 上架

国内安卓商店上架通常需要：软件著作权、隐私政策、实名认证账号、应用图标与截图。账号注册、软著申请、备案与后台提交需你本人完成，本仓库不含这些材料。

## 许可

未指定开源许可。如需开源，请自行添加 LICENSE 文件。
