# Local API mock data / 本地接口数据

WhereRebirth uses bundled JSON because the legacy server has shut down. The original Retrofit,
RxJava and observer chain remains, and the application interceptor returns responses before a
connection or upload occurs. Current usage is also documented in the root
[English README](../../../../../README.md) and [中文 README](../../../../../README.zh-CN.md).

旧服务器已停用，业务接口在本地返回 JSON，并保留原有调用链。应用拦截器直接返回响应，
不会连接旧服务器或上传表单。此处说明接口覆盖、参数行为与资产维护；实际检查记录见
[中文开发记录](../../../../../docs/DEVELOPMENT_HISTORY.md) /
[English development record](../../../../../docs/DEVELOPMENT_HISTORY.en.md)。

## Coverage / 覆盖范围

`RetrofitApi` declares **287 methods** with **287 unique indexed fixtures** in `api/`.
`api/_index.json` records method names, overload-safe filenames and return types. Counts below
use the first segment of each HTTP path; shared order, collection, payment, coupon and category
APIs belong to their declared path group.

当前 287 个方法都有对应文件，索引无缺项。下表按 HTTP 路径首段统计；订单、收藏、支付、
优惠券和分类等共用接口按各自声明的路径归组，不重复计算。

| Path group / 路径组 | Module / 模块 | Methods / 方法数 |
| --- | --- | ---: |
| `estoreapi` | Mall / 新商城 | 50 |
| `commonapi` | Shared APIs / 公共接口 | 46 |
| `jobapi` | Jobs and résumés / 招聘与简历 | 36 |
| `generalapi` | General services and legacy store / 综合服务与旧商店 | 35 |
| `restaurantapi` | Food and takeaway / 美食与外卖 | 30 |
| `hotelapi` | Hotels / 酒店 | 21 |
| `userapi` | Accounts and merchant applications / 账户与入驻 | 18 |
| `billsapi` | Utility and phone bills / 生活缴费与话费 | 18 |
| `newsapi` | News / 新闻 | 13 |
| `travelapi` | Travel / 旅游 | 8 |
| `integralapi` | Points / 积分 | 6 |
| `messageapi` | Messages / 消息 | 3 |
| `helpapi` | Help / 帮助 | 2 |
| `maps` | Local geocoding response / 地理编码本地响应 | 1 |
| **Total / 合计** | | **287** |

The 101 `JsonElement` and two `Object` methods are acknowledgement-only operations in their
current consumers. Their `data: {}` is intentional; those screens do not read response fields.

101 个 `JsonElement` 和 2 个 `Object` 方法的调用方只处理成功确认，不读取响应字段，因此
`data: {}` 符合当前页面契约，不能仅凭空对象判定尚未迁移。

## Runtime behavior / 运行行为

- `LocalMockResponses` validates the response envelope and declared Bean type. Missing, malformed
  or incompatible files use `MockJsonFactory` fallback data. Valid error snapshots retain their
  API code and explicit nulls. Logs identify the fixture or fallback used.
- A paginated fixture's `data.data` holds the **complete local dataset**, and `per_page` sets its
  page size. Runtime responses recompute totals, pages and links, then slice by `page`. Requests
  beyond the final page return an empty array. Search runs before pagination and matches names,
  titles, descriptions and addresses using `search_input` (or mall `title`).
- Order tabs use local example state rules; after-sales reads its own refund list. Collection
  tabs distinguish local services, articles and videos. Five order detail types match the selected
  ID, state and main goods to the order-list snapshot; unknown IDs retain the demo template with
  the requested ID.
- Common category endpoints read the tree in `getCategoriesList.json`. `pid` accepts an integer
  or JSON ID array; `level=1` selects roots, later levels select children. `type=1` omits deeper
  descendants; `type=2` retains them. Leaves and unknown parent IDs return an empty array.
  Mall and legacy-store categories remain separate datasets.
- News IDs are distinct across entry points: main list `1..10`, recommendations `101..107`,
  home `201..209`, search `301..305`, collection video `401`. Detail responses reuse each
  selected record's metadata and return a local article; the first fixture retains its full
  hand-edited article, while other entries use a clearly labelled demo summary.

运行时先校验响应外层及 Bean 类型，失败才生成兜底；合法错误响应保留原 API code 和显式
null。分页资产保存完整数据集，运行时先搜索和筛选，再按 `page` 与 `per_page` 切片，重算
总数与页数，越界页返回空数组。搜索支持 `search_input` 和商城的 `title`，匹配本地名称、
标题、说明和地址。排序、价格、地区、频道等其他业务参数不模拟完整后台筛选。

订单标签采用本地示例状态，售后读取独立退款列表；收藏区分同城、文章和视频。五类订单
详情按列表中的编号、状态及主要商品关联；列表外编号保留静态模板并使用请求编号。
通用分类以 `getCategoriesList.json` 为主树，按 `pid`、`level`、`type` 返回对应层级，
叶节点或未知父编号返回空列表；商城与旧商店继续使用独立分类数据。

新闻各入口使用独立编号，详情沿用被点击条目的标题、发布者和媒体类型。第一篇保留
手工正文，其余条目使用标明演示用途的本地摘要。所有新闻视频播放同一个随包演示片。

## Local pages and media / 本地网页与媒体

- `web/`: bilingual demo policy, privacy, disclaimer, terms, banner and logistics pages. Policy
  pages describe the current demo and are not archives of the former service's legal documents.
- `res/raw/mock_news_demo.mp4`: a six-second, silent H.264 clip made from the existing news photos,
  loaded through `android.resource://com.jiechengsheng.city/raw/mock_news_demo`. GSY reads it
  directly without HTTP proxy caching. Reproduction source: `tools/generate_mock_video.swift`
  (run from the repository root on macOS; specify a new output path to avoid overwriting a file).
- Images and upload acknowledgements reference bundled resources such as
  `android.resource://com.jiechengsheng.city/drawable/mock_banner_1`.
- News articles and demo payment pages use local `data:text/html` content. Sharing uses a
  local-demo description containing the module and ID, without a retired backend URL.

`web/` 保存双语演示协议、隐私、免责、条款、横幅和物流页；这些页面说明当前演示行为，
不是原线上法律文本。新闻正文和支付演示使用本地 HTML，视频使用 `res/raw/` 的 6 秒静音
素材。图片与上传确认均引用随包资源，分享内容保留模块与编号的本机演示说明。

## Validation and editing / 校验与编辑

From the repository root, using JDK 17 / 在仓库根目录使用 JDK 17：

```bash
./gradlew :app:testDevDebugUnitTest
./gradlew :app:assembleDevDebug
```

The unit suite checks all request declarations and fixtures through a terminal in-memory
interceptor, Bean parsing, index coverage, resource paths, local HTML dependencies, pagination,
search, category levels and news/order relationships. Mock assets and resources are registered
as test inputs; `--rerun-tasks` remains available for an explicit forced run. No device is needed.

单元测试覆盖全部请求声明、真实 JSON 与索引、Bean 解析、资源路径、HTML 依赖、分页、搜索、
分类和新闻/订单关联。Mock 资产及资源目录已登记为测试输入；需要时可用 `--rerun-tasks`
强制执行。开发过程不使用真机或模拟器，页面交互由作者自行测试。

To edit a response, find it in `_index.json`, preserve the `code`/`message`/`data` envelope and
Bean fields, and keep linked IDs consistent. To test an application error, change the **fixture's
API `code`** to `404` or `500`; keep the HTTP response at 200 so it follows the original API-code
observer path. Restore the fixture after the check.

修改响应时保留外层、Bean 字段、枚举与关联编号。验证错误流程时改 JSON 中的业务 `code`
为 `404` 或 `500`；HTTP 仍为 200，以便进入原有业务错误回调。检查后恢复该资产。

The generator is skipped in ordinary tests. Explicit regeneration **overwrites every customized
fixture**, including IDs and article content; preserve those changes before running:

生成器在普通测试中跳过。显式重建会覆盖所有手工响应、编号和正文，执行前保存修改：

```bash
./gradlew :app:testDevDebugUnitTest --tests "*.GenerateApiMocksTest" -PgenerateApiMocks=true --rerun-tasks
```

## Limits / 限制

This is a static JSON demo, not a local business server. Mutations return acknowledgements but do
not persist, and there is no real transaction processing or server-side pricing. Demo payments
never charge an account. Résumé generation only acknowledges success and refreshes the native
preview; it does not export a PDF. Live map tiles and explicitly selected external websites remain
network features. Other backend filters are not implemented unless described above.

本项目保留静态 JSON 演示，不实现本地业务服务器。写操作返回确认但不持久化，也不计算真实
交易金额；演示支付不会扣款。简历生成提示只刷新原生预览，不导出 PDF。实时地图瓦片和主动
打开的外部网站仍需联网。上文未列出的后台筛选不作完整模拟。
