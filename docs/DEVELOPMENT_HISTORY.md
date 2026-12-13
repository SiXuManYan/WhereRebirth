# 工程维护记录

以下保留原日期与当次检查范围，不代表当前源码已经验收。当前用法见 [中文 README](../README.zh-CN.md)。

### 2026-11-20：Agent 任务收尾与实现原则

长期约定见 [AGENTS.md](../AGENTS.md)。本次补充四项要求：完成工作后同步相关 Markdown 与版本更新日志；修正过时或错误的技术说明；避免过度防御式编程；大规模任务在 commit / push 前再次 update，处理远程冲突后再交付。用户可感知变化沿用用户版本日志，纯工程维护记于本文。

本次仅修改工程文档，静态检查覆盖规则一致性、原有内容保全、新增本地链接与 `git diff --check`；未运行构建、测试、Lint 或设备验证。

## 2026-11-27 中文文档与已有英文对应核对

双语 README 的工程维护记录分别移到中文/英文开发记录，并保留入口链接。中文 Mock 校验补上英文已有的 --rerun-tasks 与原因，资产说明的命令使用 ./gradlew、带引号的测试过滤器和强制重跑。英文项目用途对齐“怀念”，演示登录字段对齐手机号。其他本地源码与资产修改保留，不纳入本次提交。

本次仅修改文档，完成差异、事实/迁移去向、本地链接/锚点、Markdown 结构和 `git diff --check` 静态检查。未运行构建、测试、Lint、安装、设备/模拟器或发布；历史验证继续按原修订阅读。未因不确定删除事实。

## 2026-11-27 用户版本日志补记

新建根 CHANGELOG.md 与 CHANGELOG.en.md，依据 81a1bd7、74f6668、8b2dcb0、79afda4、66a82d7 等已提交基线补记恢复、本地 Mock、演示登录/分享、SDK 清理与页面数据。两语日期、状态、限制逐项对应；演示账户、余额、订单与支付不等于真实业务。保留 86 份既有本地源码/资产修改，本次不纳入提交或登记为已交付。

本轮只修改 Markdown，不修改产品功能、构建配置、版本号或素材。检查原日期/版本/发布状态、源码依据、历史正文保全、语言对应、本地链接/标题锚点与 `git diff --check`。未执行 Gradle、Swift/Node 构建或测试、Lint、安装、真机/模拟器、性能采集或发包。现有其他语言日志同步维护，中文独有项目未批量新增翻译或应用内入口。

## 2026-12-04：本地 JSON 迁移盘点与缺口补齐

盘点 `RetrofitApi` 的 287 个方法、287 份索引资产、response bean、调用方和绕过 Retrofit 的网页入口。文件覆盖完整，但原先仍有非法请求声明、固定首屏重复返回、列表/详情不一致、分类编号串域和远程网页/视频。101 个 `JsonElement` 与 2 个 `Object` 接口只被用作成功确认，其空对象无需补造字段。按路径首段的模块方法数与当前参数范围集中维护在 [Mock 数据说明](../app/src/main/assets/mock/README.md)。

本次接续并检查工作区已有的 70 份 JSON 修改及 16 个图标，保留既有文案和素材，再补齐本地运行行为。新增 `LocalMockResponses` 及订单、分类辅助类：处理分页、关键字、收藏/订单标签与列表关联；通用分类以主树处理父级和层级，修正首页与分类页冲突的编号。分页数组作为完整本地数据集，不把快照中原来的总条数继续当成真实服务器总数。订单和新闻详情保留各自 Bean 的字段结构，未知订单编号继续使用演示模板。

`getBillRefundInfo` 改用查询参数，修复 Retrofit 拒绝没有路径占位符的 `@Path`；移除 `modifyCvCertificate` 路径尾部换行。协议、隐私、免责、条款、横幅与物流使用双语本地 HTML，分享移除停服链接。新闻视频使用现有照片制作的 6 秒静音 H.264 演示片，保留生成源 `tools/generate_mock_video.swift`；生成脚本不会覆盖已有输出。新闻各入口使用独立编号，详情匹配标题、发布者和媒体类型。

响应校验覆盖 `code`、`message`、`data` 外层与 Bean 类型；缺失、损坏或空成功响应使用生成数据，合法错误响应保留业务 code 和显式 null。生成器增加 `-PgenerateApiMocks=true` 显式开关，普通测试跳过写入；Mock 资产和资源目录登记为 Gradle 测试输入，修正旧说明中“修改 JSON 必须强制重跑”的现状描述。历史记录中的原验证方式不改写。

本修订使用 JDK 17 执行 `./gradlew :app:testDevDebugUnitTest :app:assembleDevDebug`，构建成功。测试共 27 项：26 项通过，资产生成器按设计跳过 1 项；其中请求契约测试通过内存拦截器实际执行全部 287 个请求和真实 JSON，逐个确认没有使用生成兜底。其他检查覆盖索引/Bean、内存生成兜底、本地资源/网页依赖、分页越界与空结果、关键词、分类层级、五类订单与新闻关联。整合过程发现分页边界与错误数据中的 null 被 Gson 省略，已启用 `serializeNulls` 并通过回归。

静态检查包含 JSON 语法、分类节点唯一性、文档双语对应与本地链接、源码差异及 `git diff --check`。视频另由 macOS `AVAssetReader` 实际解码，确认 640×360、6.0 秒、72 帧、368,865 字节。沿用的 Kapt 语言回退、弃用 API 和资源默认值警告仍存在。本修订未执行 Lint、安装、真机/模拟器或发布；页面交互由作者自行测试。当前仍是无业务持久化的静态演示，不恢复真实支付、服务端筛选或 PDF 导出。根 README、Mock 数据说明与中英文未发布日志已同步。

## 2026-12-04：代码空白格式整理

按现有格式约定整理 Java、Kotlin、Gradle Kotlin 脚本、XML 和 Gradle 属性文件，压缩连续空行，清除块首尾与文件末尾的多余空行，并为源码和配置文件保留一个末尾换行。检查 866 个 Java/Kotlin/KTS 文件、706 个 XML 文件及 3 个 properties 文件；其中 910 个文件修改，共减少 2,469 行空白。保留字符串、字符与原始字符串、注释内容、CDATA、XML 属性及资源文本。双语根 README 补充格式规则和 Android Studio 导入 scheme、启用 EditorConfig、执行 Reformat Code 的步骤。本次仅做工程格式维护，因此未增加用户版本日志条目。

用 Android Studio 自带的 Kotlin/Java lexer 对照格式整理前后的 866 个源码文件，490,018 个 token 与注释边界均一致；585 个 Kotlin/KTS PSI 语法树相同，解析错误没有变化。706 个 XML 文件均可解析，元素结构、属性和资源文本保持一致。`git diff --check`、连续空行和源文件末尾换行检查通过。未运行 Gradle 构建、单元测试、Lint 或设备验证。本次开始时工作区已有 1,287 个修改文件及 2 个未跟踪文件；本次保留这些本地工作，没有暂存、提交或推送。

## 2026-12-13：审查缺陷修复与构建清理

按代码审查结论逐项修复。47 个分页列表在首屏数据返回时只调用 `setNewInstance` 和 `checkDisableLoadMoreIfNotFullPage`，没有复位 BRVAH 的加载状态，刷新与上拉并发后自动加载更多会失效；首屏分支统一改用 `loadMoreComplete()`，该方法内部同样执行未占满一屏的禁用判断。`BaseMvpObserver.onError` 误调 `showLoading` 改为 `hideLoading`。`BaseModel` 改为持有 `CompositeDisposable`，`dealResponse` 通过 `doOnSubscribe` 注册，`detachView` 统一清空，修复只能释放最后一次请求的问题；`HomeFragment`、`MallHomeChildFragment` 改为在 `onDestroyView` 置空 binding 之前释放轮播图，避免 `onDestroy` 访问空 binding。

构建与基础代码同步清理：移除 minSdk 29 下多余的 multidex 与不存在的 `app/libs` 目录引用；删除未使用的存储、电话、Wi-Fi、唤醒锁权限；关闭 `allowBackup` 并去掉明文流量开关；修正 FileProvider authority 与路径声明、示例仪器测试包名、语言工具类的锁对象；金额工具改用 `BigDecimal.valueOf`，`formatPrice` 使用取整后的结果；深链数字参数改为 `toIntOrNull` 安全解析；请求头拦截器移到本地 Mock 之前；Mock 资产读取增加进程内缓存；移除对 `JsonElement` 无效的 Gson 适配器注册，并补齐 `values-en` 缺失的免责声明字符串。

在作者明确授权后，清理未被引用的资源与死页面：删除 20 个布局、61 个 drawable、41 个 mipmap 和 8 个死页面源码文件（QRActivity、StoreRecommendActivity 及其 presenter、view、banner 辅助类），并从 Manifest 移除两个 Activity 声明；`mock_city_1`、`mock_city_2` 与 `mock_banner_1`、`mock_banner_3` 内容相同，已将 16 份 JSON 的引用改指后者并删除重复副本。保留仍被 `StoreFilterActivity` 使用的 `StoreRecommendAdapter`，以及仅按 JSON `android.resource` 名称引用的 `mock_*` 图片。

验证使用 JDK 17 执行 `./gradlew :app:compileDevDebugSources :app:processDevDebugMainManifest` 与 `./gradlew :app:processDevDebugResources :app:testDevDebugUnitTest`，均构建成功，既有单元测试通过。未执行 Lint、安装或真机/模拟器验证，页面交互由作者自测。仓库源站、`allowMainThreadQueries`、Activity `configChanges` 与系统 UI 兼容等改动需要单独验证，本次保持原状。
