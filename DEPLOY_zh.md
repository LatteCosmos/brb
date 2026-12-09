# 🚀 部署指南：让 brb.lattecosmos.com 永久在线

做完这份指南，你会有一个 24 小时在线的网站 `https://brb.lattecosmos.com`，不用再在 Mac 上启动程序。

整体结构：

```
他的手机 / 你的手机
      │
      ▼
brb.lattecosmos.com  ──(Cloudflare DNS)──►  Render（运行 Spring Boot）
                                               │            │
                                               ▼            ▼
                                       Supabase（数据库）  Brevo（发邮件）
cron-job.org 每 10 分钟访问一次 /health，让 Render 不睡觉
```

全部用免费版，只有域名每年 $11.17（已经付过了）。

预计用时：第一次大约 1～1.5 小时。

---

## 第 0 步：准备两串密码

在 Mac 终端运行两次：

```bash
openssl rand -hex 16
```

得到两串随机字符：
- 第一串作为 **OWNER_TOKEN**（你自己的控制台密码）
- 第二串作为 **VIEWER_KEY**（给他的链接里用）

先存进备忘录或密码管理器，后面要用。

> ⚠️ 这两串**永远不要**写进代码或上传到 GitHub，只填在 Render 的环境变量里。

---

## 第 1 步：上传到 GitHub（不暴露真名）

### 1.1 先设置好 Git 的署名
Git 每次提交都会记录"作者名字"和"邮箱"，公开仓库里任何人都能看到。所以**第一次提交之前**先设置：

1. GitHub 网页 → 右上角头像 → **Settings → Emails**
   - 勾选 **Keep my email addresses private**
   - 页面上会显示一个类似 `12345678+你的用户名@users.noreply.github.com` 的地址，复制下来
2. 在项目文件夹里运行：
```bash
cd brb
git config user.name "lattecosmos"
git config user.email "12345678+你的用户名@users.noreply.github.com"
```

> 同时看一下你的 GitHub **用户名**和个人资料（Settings → Public profile 里的 Name）有没有真名，有的话也改掉。

### 1.2 建仓库并上传
1. GitHub 网页 → 右上角 **＋ → New repository**
   - Repository name：`brb`
   - 公开（Public）还是私有（Private）由你决定。公开的话可以当作品集给面试官看；注意 `avatars/` 里是你的 Memoji 形象
   - **不要**勾选 "Add a README"（项目里已经有了）
2. 在终端运行（把 `你的用户名` 换掉）：
```bash
git init
git add .
git commit -m "brb: live status page with date plans"
git branch -M main
git remote add origin https://github.com/你的用户名/brb.git
git push -u origin main
```

上传前可以先运行 `git status` 看一眼：`data/`、`target/` 这两个文件夹不应该出现，`.gitignore` 已经把它们排除了。

---

## 第 2 步：数据库（Supabase）

> **为什么不用 Render 自带的数据库，也不用 Neon？**
> - Render 免费数据库 90 天后会过期
> - Neon 免费版按"计算时长"计费。我们的程序每隔几秒就会查一次数据库，数据库永远不会休眠，一个月下来会超过免费额度
> - Supabase 免费版的数据库一直开着，只有**连续一周没人用**才会暂停。我们的程序一直在用，所以不会被暂停

1. 打开 supabase.com，用 GitHub 账号登录
2. **New project**：
   - Name：`brb`
   - Database Password：点 Generate 生成一个，**复制保存好**
   - Region：**Southeast Asia (Singapore)**。和第 4 步的 Render 放在同一个城市，速度最快
3. 等 1～2 分钟，项目创建完成
4. 点页面顶部的 **Connect** 按钮 → 选 **Session pooler**（不要选 Direct connection，Render 连不上那种）
5. 你会看到一个类似这样的地址：
```
postgresql://postgres.abcdefghijkl:[YOUR-PASSWORD]@aws-0-ap-southeast-1.pooler.supabase.com:5432/postgres
```
6. 把它拆成三个环境变量（第 4 步要填）：

| 变量 | 填什么 | 例子 |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://` + `@` 后面到 `/postgres` 为止的部分 + `?sslmode=require` | `jdbc:postgresql://aws-0-ap-southeast-1.pooler.supabase.com:5432/postgres?sslmode=require` |
| `DB_USER` | `postgresql://` 和 `:` 之间那段 | `postgres.abcdefghijkl` |
| `DB_PASSWORD` | 第 2 步生成的数据库密码 | |

> 建表不用你操心：程序第一次启动时，Flyway 会自动建好所有的表。

---

## 第 3 步：邮件（Brevo）

> **为什么不用 Gmail？**Render 免费版禁止程序通过 SMTP 端口（465、587）发邮件。所以我们用 Brevo 的 HTTPS 接口，走普通网络端口，不会被拦。免费版每天 300 封，远远够用。

### 3.1 注册
打开 brevo.com 注册，选免费方案。新账号有时要等 Brevo 审核通过才能发信，留意邮箱里的通知。

### 3.2 用你的域名当发件人（推荐）
用 `brb@lattecosmos.com` 发信，比用 Gmail 地址更不容易进垃圾箱：

1. Brevo → 右上角账号菜单 → **Senders, Domains & Dedicated IPs → Domains → Add a domain**，输入 `lattecosmos.com`
2. Brevo 会给你几条 DNS 记录（通常是 TXT 和 CNAME）。如果页面上有 **Cloudflare 一键授权**的选项，直接点它最省事；否则：
   - 打开 Cloudflare → `lattecosmos.com` → **DNS → Records → Add record**
   - 把 Brevo 给的每一条记录照抄过去（Type、Name、Content 都一样）
   - 如果是 CNAME 记录，Proxy status 选 **DNS only**（灰色云朵）
3. 回到 Brevo 点 **Authenticate / Verify**。DNS 生效可能要几分钟到几小时
4. 再到 **Senders → Add a sender**：
   - From name：`brb ☕`
   - From email：`brb@lattecosmos.com`

> 这个邮箱不需要真的能收信，只是用来当"发件人"。
> 免费版的邮件底部会带一行 "Sent with Brevo"。

### 3.3 拿 API Key
Brevo → 账号菜单 → **SMTP & API → API keys → Generate a new API key**，名字填 `brb`，**复制保存**（只显示一次）。

---

## 第 4 步：运行程序（Render）

1. 打开 render.com，用 GitHub 账号登录
2. **New → Web Service** → 选你的 `brb` 仓库（第一次需要授权 Render 访问 GitHub）
3. 设置：
   - Name：`brb`
   - Language / Runtime：**Docker**（会自动识别项目里的 Dockerfile）
   - Branch：`main`
   - Region：**Singapore**
   - Instance Type：**Free**
4. 展开 **Advanced**：
   - Health Check Path：`/health`
5. **Environment Variables**，逐个添加：

| 变量 | 值 |
|---|---|
| `OWNER_TOKEN` | 第 0 步的第一串 |
| `VIEWER_KEY` | 第 0 步的第二串 |
| `DISPLAY_NAME` | 你的昵称，比如 `Latte` |
| `PARTNER_NAME` | 他的昵称 |
| `DB_URL` | 第 2 步的 |
| `DB_USER` | 第 2 步的 |
| `DB_PASSWORD` | 第 2 步的 |
| `BREVO_API_KEY` | 第 3 步的 |
| `MAIL_FROM` | `brb@lattecosmos.com` |
| `MAIL_FROM_NAME` | `brb ☕` |
| `PUBLIC_URL` | `https://brb.lattecosmos.com` |

6. 点 **Deploy Web Service**。第一次构建要 5～10 分钟，可以在 **Logs** 里看进度
7. 看到日志里出现 `===== brb is running =====` 就成功了 🎉
8. 页面顶部有一个临时网址，类似 `https://brb-xxxx.onrender.com`。打开 `https://brb-xxxx.onrender.com/health`，应该显示 `ok`

---

## 第 5 步：绑定 brb.lattecosmos.com

1. Render → 你的服务 → **Settings → Custom Domains → Add Custom Domain**，输入 `brb.lattecosmos.com`
2. Render 会告诉你要加一条 CNAME，目标是 `brb-xxxx.onrender.com`
3. Cloudflare → `lattecosmos.com` → **DNS → Records → Add record**：
   - Type：`CNAME`
   - Name：`brb`
   - Target：`brb-xxxx.onrender.com`（用 Render 给你的那个）
   - Proxy status：**DNS only（灰色云朵）**
4. 回到 Render 点 **Verify**。几分钟后显示 Verified，HTTPS 证书也会自动签发
5. 打开 `https://brb.lattecosmos.com/health`，显示 `ok` 就绑定好了 ✅

---

## 第 6 步：让服务器不睡觉（cron-job.org）

Render 免费版**15 分钟没人访问就会休眠**，休眠时发不了提醒邮件，下次打开还要等一分钟左右。解决办法是让一个免费的定时服务每 10 分钟访问一次：

1. 打开 cron-job.org，注册并登录
2. **Create cronjob**：
   - Title：`brb keep-awake`
   - URL：`https://brb.lattecosmos.com/health`
   - Schedule：**Every 10 minutes**
3. 保存

> `/health` 不会访问数据库，所以这个定时请求几乎不占资源。
> Render 每月给 750 小时免费运行时间，一个月最多 744 小时，一个服务全天在线刚好够用。

---

## 第 7 步：收尾 ✨

1. 打开 `https://brb.lattecosmos.com/me.html`，输入 OWNER_TOKEN
2. 底部"邮件提醒"里填好你们俩的邮箱，点保存
3. 加一个测试用的约会计划，看看两个邮箱有没有收到邮件（记得也检查垃圾箱）
4. 控制台底部 → **复制链接**，发给他 💌
5. iPhone 快捷指令里的地址全部换成 `https://brb.lattecosmos.com/...`
6. 去 Cloudflare 把域名的 **Auto renew** 打开

---

## 以后怎么更新

改完代码以后：
```bash
git add .
git commit -m "说明这次改了什么"
git push
```
Render 会自动重新构建、部署。数据存在 Supabase 里，**部署不会丢数据**。

---

## 遇到问题

| 现象 | 可能原因 / 解决办法 |
|---|---|
| Render 构建失败 | 看 Logs 里第一处红色的 `ERROR`，截图给我 |
| 日志里有 `Connection refused` 或 `password authentication failed` | 检查 `DB_URL` 的格式（开头是 `jdbc:postgresql://`，结尾带 `?sslmode=require`）、`DB_USER`（包含 `postgres.` 前缀）和密码；确认用的是 **Session pooler** 的地址 |
| 打开网页要等很久 | 服务在休眠后启动中，等一分钟左右；检查第 6 步的定时任务是否在正常运行 |
| 收不到邮件 | 先看垃圾箱；再看 Brevo → Transactional → Logs；确认发件人已经验证、账号已经激活；Render 日志里搜 `Could not send` |
| 域名一直验证不通过 | 确认 Cloudflare 里那条 CNAME 是**灰色云朵**，Name 是 `brb`；等 10～30 分钟再试 |
| 控制台说 token 不对 | 确认 Render 里的 `OWNER_TOKEN` 和你输入的一模一样，前后不能有空格 |
