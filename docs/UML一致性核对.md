# UML 一致性核对

最后更新：2026-12-10

## 结论

`docs/UML类图，时序图` 下的九张图在 2026-12-09 的第 2 轮代码上完成过核对，PlantUML 源文件保存在 `docs/UML类图，时序图/源码/`。第 3 轮新增的推荐与浏览记录相关类（`Recommendation`、`ItemViewDao`、`JdbcItemViewDao`、`RecommendTableModel`、`DataChangeBinder`）与 `VIEW` 主题尚未反映到图中，当前图与 `src/main/java` 存在差距；若需交付 UML，应以当前源码重新生成后再声明一致。

核对前发现初版图属于设计阶段产物，与最终实现存在以下不一致，已全部处理：

| 初版图中的元素 | 最终代码 | 处理 |
|---|---|---|
| `WindowFactory.creatItemEditDialog()` | 删除，对话框直接构造 | 时序图改为 `ItemEditDialog` 直接打开 |
| `ItemChangePublisher`、`ItemChangeListener`、`ItemChangeEvent` | `DataChangeBus` + `Topic` + `Consumer<Topic>` | 设计模式图与发布时序图改名并补订阅机制 |
| `SearchStrategy`、`KeywordStrategy`、`CategoryStrategy`、`PriceRangeStrategy`、`SortStrategy`、`SortByCreatedStrategy`、`SortByPriceStrategy` | `ItemSearchCriteria` + `SearchServiceImpl` + `JdbcItemDao` 动态 SQL + `ItemSort` | 设计模式图删除策略家族，时序图改为条件对象 |
| `CO2Strategy`、`DefaultCO2Strategy` | 未保留，减排量按 `Category.co2Factor` 在统计服务中计算 | 设计模式图删除 |
| `SearchCriteria` | `ItemSearchCriteria` | 全部图中改名 |
| `Item.canEdit`、`Item.lock`、`Item.complete`、`Item.offShelf` | 实体不承担状态转换，逻辑在 `ItemServiceImpl`、`FlowServiceImpl`、`AdminServiceImpl` | 领域模型图删除这些方法 |
| `Category.estimateCo2(int count)` | 未保留 | 领域模型图删除 |
| 实体编号为 `int` | 代码为 `long` | 领域模型图改为 `long` |
| 登录时序图中的 `Validator` | `AuthServiceImpl.login` 只做非空判断，不调用 `Validator` | 登录时序图删除 `Validator`，补 `OperationLogDao` 审计 |
| 未出现的 `RecommendService`、`UiTask`、`TransactionTemplate`、`DataChangeBus`、`AppContext` | 最终代码存在 | 分层架构图与设计模式图补入 |

## 逐图核对

以下结论基于 2026-12-09 的第 2 轮代码，不代表当前源码；第 3 轮新增类与 `VIEW` 主题见上方「结论」。

| 图 | 核对内容 | 结论 |
|---|---|---|
| 领域模型类图 | `User`、`Category`、`Item`、`Favorite`、`FlowRecord`、`Review`、`OperationLog` 的字段与类型；`Role`、`UserStatus`、`CategoryStatus`、`ItemStatus`、`TradeMode`、`FlowStatus`、`TradeType` 的枚举值；实体关联 | 一致。联表展示字段以注释说明，不画成持久化字段 |
| 分层架构类图 | `ui`、`app`、`service`、`service.impl`、`pattern`、`dao`、`dao.impl`、`db`、`config`、`util`、`exception`、`model` 的包内容与依赖方向 | 一致。按包列出实际类，依赖箭头与构造器装配关系一致 |
| 设计模式类图 | 单例（`ConfigManager`、`DatabaseManager`、`DataChangeBus`、`AppContext`）、工厂（`DaoFactory`）、策略（`CreditStrategy`）、模板方法（`BaseDao`、`AbstractService`）、观察者（`DataChangeBus`）、门面（`AppContext`） | 一致。删除初版中不存在的策略与工厂类 |
| 登录时序图 | `LoginFrame` → `AuthServiceImpl.login` → `UserDao.findByUsername` → `PasswordUtil.matches`；失败审计与成功打开主窗口 | 一致。审计经 `AbstractService.audit` 写 `OperationLogDao` 与 `LogUtil` |
| 发布闲置物品时序图 | `ItemEditDialog` → `ItemServiceImpl.publish` → `Validator` → `CategoryDao` → `ItemDao.insert` → 审计 → `DataChangeBus.publish(ITEM)` | 一致。补分类启用校验与失败审计 |
| 检索与收藏时序图 | `ItemListPanel` → `SearchServiceImpl.search/listCategories/favorite` → `ItemDao`、`CategoryDao`、`FavoriteDao` | 一致。补价格区间校验、收藏幂等与在售校验 |
| 发起意向→接受→完成流转时序图 | `FlowServiceImpl.initiate/accept/complete` 的校验、`TransactionTemplate` 事务、物品锁定与完成、`cancelOtherPending`、审计与事件 | 一致。补 `resolveTradeType` 与状态校验分支 |
| 管理员违规下架时序图 | `AdminServiceImpl.violateOffShelf` 的管理员校验、事务、取消进行中流转、物品置为 `VIOLATED`、审计与事件 | 一致 |
| 双方评价与信用更新时序图 | `ReviewServiceImpl.submit` 的评分校验、重复评价校验、`ReviewDao`、`UserDao`、`CreditStrategy.adjust`、最近评价窗口、审计与事件 | 一致。补 `credit.recent.window` 与信用分更新 |

## 渲染方式

- PlantUML 1.2025.4，JDK 21，`-charset UTF-8`。
- 类图使用 `!pragma layout smetana`，不依赖 Graphviz。
- 源文件目录：`docs/UML类图，时序图/源码/`。
- 输出目录：`docs/UML类图，时序图/UML类图，时序图/`，文件名与初版一致，直接替换原 PNG。
- 逐个文件渲染命令示例：

```
java -jar plantuml.jar -tpng -charset UTF-8 ^
  -o "docs\UML类图，时序图\UML类图，时序图" ^
  "docs\UML类图，时序图\源码\登录时序图.puml"
```

对 `源码` 目录下九个 `.puml` 文件逐一执行即可。初版 PNG 备份在工作区 `C:\ZYS\Workspace\.tmp\uml-originals\`，不属于交付物。

## 核对方法

1. 用 `dir /s /b src\main\java` 取最终类清单，逐一核对图中类名。
2. 读取实体、枚举、Service 接口与实现、DAO 接口、`AppContext`、`BaseDao`、`TransactionTemplate`、`DataChangeBus`、`DefaultCreditStrategy` 源码，核对字段、方法签名、调用顺序与事务边界。
3. 修改 `源码/*.puml` 后重新渲染，逐张查看 PNG，确认文字、箭头与分支完整。
4. 渲染结果尺寸：登录 1402×1193、发布 1530×1058、发起意向 2032×2229、分层架构 2927×1012、违规下架 1990×1093、检索与收藏 1553×1787、领域模型 1928×1106、设计模式 3815×513、双方评价 2214×1035。
