# LoomScout

独立的海外潜客开发应用，基于 2026 年 11 月 3 日的 DevotedTex Prospecting 版。包含 React 前端、Java 17 Spring Boot 后端和 PostgreSQL 迁移。

## Windows 本地启动

首次构建需要 Node.js、JDK 17 和 Maven。在项目根目录执行：

```powershell
mvn -f backend-maven/pom.xml clean verify
npm --prefix frontend ci
npm --prefix frontend run build -- --configLoader runner
.\start-local.ps1
```

启动脚本复用同级原独立包里的 Java 与 PostgreSQL 运行时。如果运行时在其它目录，用 `-RuntimeRoot` 指向包含 `runtime` 和 `postgresql` 的目录。已完成构建时，可以直接运行启动脚本。默认前端是 `http://localhost:5173`，后端与 PostgreSQL 分别监听本机的 8080 和 55436。端口可通过脚本参数调整。

打开本地地址即可进入潜客开发页面，无需登录。数据库保存在 `%LOCALAPPDATA%\LoomScout`。停止服务用 `.\stop-local.ps1`。

## 搜索、AI 和邮件配置

把 `.env.example` 复制为项目根目录的 `.env` 并填写所需值。启动脚本也接受 `-ServiceConfig <配置文件路径>`，会从指定文件读取模板中列出的键。如果是在 PowerShell 中直接启动后端，可以设置同名环境变量。

这台电脑可继续使用 DevotedTex 客户版已有的搜索、AI 和邮件配置。在 LoomScout 目录执行以下命令即可读取该配置：

```powershell
.\start-local.ps1 -ServiceConfig (Join-Path $env:LOCALAPPDATA 'DevotedTex/Customer/settings.env')
```

| 功能 | 配置 |
| --- | --- |
| 公司搜索 | `BRAVE_SEARCH_API_KEY` |
| 联系人补全 | `APOLLO_API_KEY` |
| AI 评分解读和邮件草稿 | `LLM_ENABLED`、`LLM_API_URL`、`LLM_API_KEY`、`LLM_MODEL`。发件方公司名和所在地可选填。 |
| 发件 | `PROSPECT_SMTP_*`、`PROSPECT_FROM_EMAIL`、`PROSPECT_PHYSICAL_ADDRESS`。保存草稿后可确认入队，按每日发送上限处理。 |
| 回复同步 | `PROSPECT_IMAP_*`。默认手动同步，设置 `PROSPECT_INBOX_POLL_ENABLED=true` 可开启轮询。 |

发送前核对收件人和正文。邮件服务会检查禁发名单，并添加实体地址和退订说明。AI 邮件草稿使用在写信窗口填写的产品资料。

## 使用流程

- 在「潜客」填写目标市场、行业或产品关键词。「找潜客」通过 Brave 搜索公司并存入潜客池。搜索词、结果数量、目标职位和自动补全在「高级选项」中。
- 「筛选已有潜客」用同一组条件检查池内保存的来源摘要，无需调用外部搜索 API。打开公司详情可查看原文、待核实项和 AI 解读。
- 在公司详情中补全联系人或写邮件。草稿保存在「邮件与回复」，在这里核对后确认入队，或切换到「客户回复」同步收件箱。

## 项目目录

- `frontend` 包含潜客页面、搜索筛选和邮件操作。
- `backend-maven` 包含 Prospecting API、服务、审计及数据库迁移。本地操作记为 `local`。
- 同级 `LoomScout-source-backup` 保存拆分前的完整源码和发布包版本信息。

## 课堂演示数据库

此分支首次启动时由 Flyway 执行 V3，导入工作簿中的 30 家虚构公司、1 封草稿、9 封历史发件和 4 封回复。两个禁发地址写入禁发名单。所有邮箱均使用 .example 域名，历史发件为模拟记录，导入不会发送邮件。日期按 UTC 零点保存。

建议使用独立的空数据库演示。若已有相同域名或邮箱，跳过该公司及其样例邮件，保留已有记录。切回旧版时请使用原数据库。

## PPT 演示版

请使用本分支独立的数据目录，勿连接真实企业版的数据库。首次运行可在上方启动命令后添加 `-DataRoot "$env:LOCALAPPDATA\LoomScoutPresentation"`。已初始化的旧数据库会保留本地修改。

默认以 United States、apparel brand、linen 为目标。只计算来源摘要支持的维度，每项权重相同。英文 stopped buying、no longer orders 等表达及部分中文停购措辞会排除相关产品。规则无法理解所有指代或恢复采购的时间顺序，需人工复核。Birch 仅作为回归测试，未加入原表。

联络准备度按网站或域名 10、行业 30、摘要 25、市场 10、联系人及职位 15、邮箱 10 计分。缺失或部分符合会失去相应分值。入队要求至少 70 分、有邮箱且未被禁止联系。模拟邮箱不用于真实投递。30 份中英分析预先生成，动态 AI 解读及草稿仍需配置模型。
