# brb ☕ 中文指南

这份写给你自己看：怎么跑起来、每部分代码在干嘛、怎么接 iPhone 快捷指令、面试时可以讲什么。

> ⚠️ 这份代码是在一个连不上 Maven 中央仓库的环境里写的。
> 不依赖 Spring 的核心逻辑（状态判断、日历文件、提醒时间、邮件文字）已经单独编译，23 个单元测试全部通过；网页也用模拟后端跑过，截图检查过。
> **但完整的 Spring Boot 工程还没有编译过。** 第一次在你的 Mac 上跑 `mvn test`，如果有报错，把报错贴给我，我们一起修。这本身也是很好的练习。

---

## 1. 在 Mac 上跑起来

### 准备
- JDK 21：IntelliJ 里 *File → Project Structure → SDK → Download JDK* 选 21，或者 `brew install openjdk@21`
- Maven：`brew install maven`（用 IntelliJ 打开 `pom.xml` 也可以，它自带 Maven）

### 启动
```bash
cd brb
export OWNER_TOKEN=自己想一串长一点的密码
export VIEWER_KEY=另一串随机字符
export DISPLAY_NAME=Latte           # 页面和邮件里显示的你的昵称
export PARTNER_NAME=他的昵称          # 邮件里显示的他的名字
mvn spring-boot:run
```
启动日志最后会打印两个链接：
- **你的控制台**：http://localhost:8080/me.html （第一次打开要输入 OWNER_TOKEN）
- **他的页面**：http://localhost:8080/?k=你的VIEWER_KEY

不设置这两个环境变量也能跑，程序会随机生成并打印在日志里。但每次重启都会变，所以接快捷指令之前一定要设置好。

### 跑测试
```bash
mvn test
```
- `StatusResolverTest`：纯单元测试，测"开车 > 手动状态 > 刚结束 > 空闲"这套规则
- `DatesLogicTest`：纯单元测试，测 .ics 日历文件、Google 日历链接、提醒时间、邮件文字
- `ApiIntegrationTest`：用 MockMvc 从 HTTP 请求一路测到数据库（包括约会计划和邮箱）

### 用手机测试（同一个 Wi-Fi）
```bash
ipconfig getifaddr en0     # 查看 Mac 的局域网 IP，比如 192.168.1.23
```
手机浏览器打开 `http://192.168.1.23:8080/me.html`。

---

## 2. 代码结构（按请求的流向读）

```
src/main/java/com/lattecosmos/brb/
├── domain/                  ← 核心规则，不依赖 Spring，最先读这里
│   ├── StatusResolver.java     ★ 整个 App 的大脑：决定他现在看到什么
│   ├── Session.java            一个状态时段（普通 record，方便测试）
│   ├── Activity / Privacy / Scene / StatusType   枚举
│   └── ViewerStatus.java       他的页面收到的数据（已经按隐私过滤）
├── persistence/             ← JPA 实体 + Repository
├── service/
│   ├── StatusService.java      设置 / 续时 / 结束 / 开车；改完发一个事件
│   └── PokeService.java        戳一戳（带简单的防刷限制）
├── live/LiveUpdates.java    ← SSE 实时推送：事件触发 + 每 5 秒检查一次
├── dates/                   ← 约会计划
│   ├── IcsWriter.java          ★ 手写 .ics 日历文件（纯 Java，有单元测试）
│   ├── ReminderPolicy.java     ★ 什么时候发提醒：前一天、前 2 小时（纯 Java）
│   ├── DateEmails.java         邮件标题和正文（纯 Java）
│   ├── CalendarLinks.java      "添加到 Google 日历"链接
│   ├── DatePlanService.java    新建 / 列表 / 取消
│   ├── DateNotifications.java  提交后发邮件 + 每分钟检查提醒
│   ├── Mailer.java             @Async 发邮件；没配置 SMTP 时打印到日志
│   └── DatesController.java    一个 Controller 同时服务 /api/owner 和 /api/view
├── web/
│   ├── OwnerController.java    你的接口 /api/owner/**
│   ├── ViewerController.java   他的接口 /api/view/**
│   ├── auth/                   两个拦截器：检查 token / 链接里的 key
│   └── ApiExceptionHandler     把异常转成 {"error": "..."}
└── config/                  ← 配置、密钥、Clock

src/main/resources/
├── db/migration/               Flyway 建表（V1 状态，V2 约会计划）
└── static/                     前端（Spring Boot 直接托管）
    ├── index.html   他的页面（英文）
    ├── me.html      你的控制台（中文）
    ├── avatars/     你的 Memoji 图片（已经去掉背景）
    ├── js/avatar.js 头像：每个场景用 Memoji 图片，再叠一个矢量小道具（书、方向盘、耳机……）
    ├── js/dates.js  约会计划界面（中英文共用一份代码）
    └── css/style.css 每个场景的配色和动画
```

### 几个值得弄懂的地方
1. **隐私在后端过滤。** 选"模糊"时，你的备注根本不会发到他的浏览器，而不是前端藏起来。面试时可以重点讲这一点。
2. **为什么用 `@TransactionalEventListener(AFTER_COMMIT)`？** 数据库事务真正提交以后才推送。如果事务回滚了，他就不会看到一个其实没保存成功的状态。
3. **为什么还要每 5 秒检查一次？** "45 分钟到了"这种变化没有任何人触发请求，只是时间过去了，所以需要定时检查。
4. **为什么注入 `Clock`，而不直接用 `Instant.now()`？** 测试时可以把时间固定住。
5. **为什么用 SSE，不用 WebSocket？** 数据只需要从服务器单向推给他。SSE 就是普通的 HTTP，断线后浏览器会自动重连。

6. **约会提醒为什么要分成纯函数 `ReminderPolicy` 和定时任务？** 时间相关的规则最容易出错，比如"距离约会只剩 1 小时才创建，要不要发'明天见'？"。写成纯函数以后，可以用固定时间把每种情况都测一遍。

---

## 3. 约会计划 💕

两个人都可以添加（他在自己的页面，你在控制台），双方都能看到、都能取消。

### 加到日历的三种方式
| 方式 | 适合 | 说明 |
|---|---|---|
| **订阅日历**（推荐） | iPhone / Google 日历 | 点"在 iPhone 上订阅"，以后所有新计划都会自动出现，取消的也会自动消失 |
| 单个"Apple 日历"按钮 | 只想加某一个 | 下载这个约会的 .ics 文件，iPhone 会提示"添加到日历" |
| "Google"按钮 | Google 日历 | 打开 Google 日历，内容已经填好 |

Google 日历订阅：电脑上打开 Google 日历 → 左边"其他日历"旁的 ＋ → **通过网址添加** → 粘贴"复制日历链接"得到的地址。

### 邮件提醒
- 新建计划：两个人都会收到邮件，附带 .ics 文件，点开就能加到日历
- 约会**前一天**和**前 2 小时**各再提醒一次
- 取消计划：也会发邮件通知
- 邮箱在两边页面底部的"邮件提醒"里填写

### 开启邮件发送
- **线上（部署后）**：用 Brevo 发信，步骤在 `DEPLOY_zh.md` 第 4 步。
- **本地开发**：什么都不设置也能跑，邮件内容会打印在启动日志里，方便检查文字。
- 本地想真的发出去，也可以用 Gmail 的 SMTP（需要先开启两步验证，再生成"应用专用密码"）：
```bash
export SPRING_MAIL_HOST=smtp.gmail.com
export SPRING_MAIL_USERNAME=你的gmail地址
export SPRING_MAIL_PASSWORD=16位应用专用密码
```

---

## 3.5 以后一起去 🌈

两边页面上都有这个清单：
- 添加一个想去的地方或想做的事，可以选一个 emoji
- 对方点 **❤️ 我也想**，两个人都点了就显示"💕 你们都想去"
- **📅 安排它**：打开新约会表单，名字自动填好，选好时间就变成一个正式的约会计划
- **✓ 去过了**：移到"一起完成的 ✅"列表里留作纪念，点"撤销"可以移回来

---

## 4. 头像（Memoji）

- 现在有两张：`avatars/default.png`（正脸）和 `avatars/laptop.png`（电脑后面那张），背景已经去掉。
- 写代码、刷题时用电脑那张；其他场景用正脸，再叠一个矢量小道具：看书 📚、方向盘 🚗、拉面 🍜、购物袋 🛍️、睡眠眼罩 😴、耳机 🎧、"BRB"牌子、手机 💬。
- **想换成更多 Memoji 动作：** 在 iPhone 的 Memoji 贴纸里找到你喜欢的表情，存成图片，去掉背景后放进 `static/avatars/`，然后在 `js/avatar.js` 最上面的 `IMAGES` 里加一行，比如 `SLEEP: '/avatars/sleep.png'`。有专属图片的场景就不会再叠加道具。
- 现在这两张是截图，分辨率不高。从手机直接存出来的贴纸会更清晰。
- 如果把项目推到**公开**的 GitHub，这两张是你本人的形象，可以考虑换掉，或者把仓库设成私有。

---

## 5. iPhone 快捷指令

> 手机需要能访问到你的服务器。在家测试时用局域网 IP（第 1 节）；要在外面用（比如开车时），必须先部署到公网，见 `DEPLOY_zh.md`。

### A. 一键设置状态（比如"刷题 45 分钟"）
1. 打开 **快捷指令** App，点 ＋ 新建
2. 添加操作 **"获取 URL 内容"**（英文界面叫 *Get Contents of URL*）
3. URL 填：`https://brb.lattecosmos.com/api/owner/status`
4. 展开选项：
   - 方法：**POST**
   - 头部：添加 `Authorization`，值填 `Bearer 你的OWNER_TOKEN`（Bearer 后面有一个空格）
   - 请求体：**JSON**，添加三个字段：
     - `activity`（文本）：`LEETCODE`
     - `minutes`（数字）：`45`
     - `privacy`（文本）：`DETAILED`（或 `VAGUE` / `TIME_ONLY`）
5. 给快捷指令起名，比如"🧩 刷题 45 分钟"
6. 把它加到主屏幕或小组件上。如果你的 iPhone 有操作按钮，也可以设成按一下就运行

可以照这个做几个常用的：写代码 2 小时、学习 1 小时、上班 4 小时、睡觉 8 小时……
activity 可以填的值：`CODING` `LEETCODE` `STUDY` `WORK` `EATING` `SLEEP`

### B. 开车自动显示
1. **设置 → 专注模式 → 驾驶**：开启方式设为"连接到车载蓝牙时"或"连接到 CarPlay 时"
2. **快捷指令 → 自动化 → ＋ → 专注模式** → 选"驾驶"→ 勾选 **"开启时"** → 选 **"立即运行"**
3. 操作："获取 URL 内容"，POST 到 `https://brb.lattecosmos.com/api/owner/driving/start`，头部同样加 Authorization
4. 再建一个自动化：驾驶专注模式 **"关闭时"**，POST 到 `/api/owner/driving/stop`

停车以后，如果你之前设置的状态还没到时间，会自动恢复显示；如果已经到时间了，他会看到 "Just parked — replying soon"。

### C. 把页面装到主屏幕
- **他**：用 Safari 打开你发的链接 → 分享 → **添加到主屏幕**。图标点开就是全屏的，像一个 App。
- **你**：同样把 `/me.html` 添加到主屏幕，然后在控制台里点"开启通知"，时间到了就能收到提醒。注意：这个提醒需要控制台页面开着才会触发，真正的后台推送是下一阶段的工作。

---

## 6. 下一步

1. **部署上线**：按 `DEPLOY_zh.md` 一步步做，做完就有永久网址 `https://brb.lattecosmos.com`
2. **升级成 Spring Security**：把两个拦截器换成 `SecurityFilterChain`，这是面试常考点
3. **Web Push**：不用开着页面也能收到"时间到啦"的提醒
4. **GitHub Actions**：每次 push 自动跑测试

## 7. 面试时可以怎么讲这个项目

> "I built a small real-time status app. The core business rule is isolated in a framework-free class with unit tests. State changes are pushed to clients via Server-Sent Events, triggered after the database transaction commits, plus a scheduled tick for time-based transitions. Privacy filtering is enforced server-side. Schema is managed with Flyway, and the iOS integration is done through Shortcuts calling a token-protected REST API. For date plans I generate RFC 5545 iCalendar files by hand, serve a subscribable calendar feed, and send email reminders from a scheduled job whose timing rules live in a pure, unit-tested policy class."
