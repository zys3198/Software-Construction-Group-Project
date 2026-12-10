# Software-Construction-Group-Project 项目 harness

## 项目与项目根

低碳校园资源循环流转桌面系统：Java 17 + Swing + SQLite，Maven 构建。项目根为普通 clone `C:\ZYS\Project\Software-Construction-Group-Project`，`.git` 在根目录，当前分支 `main`。本入口文件在本机工作树；Git 基线当前只含 `README.md`。

## 快速入口（冒烟）

```cmd
cd /d C:\ZYS\Project\Software-Construction-Group-Project
mvn -Dtest=ApplicationSmokeTest -Djacoco.skip=true test
```

`ApplicationSmokeTest` 走一遍注册、登录、发布、收藏、流转、评价、统计导出与管理员操作，数据库在 `target\test-home` 下的 SQLite，不依赖外部数据库；1 个用例通过，退出码 0。快速入口加 `-Djacoco.skip=true`，因为同一命令默认触发 Jacoco 覆盖率检查，单个测试只能覆盖 0.52，低于 0.60 门槛，会在测试通过后以退出码 1 结束；覆盖率由完整入口负责。

## 完整入口

```cmd
cd /d C:\ZYS\Project\Software-Construction-Group-Project
mvn test
```

当前 13 个测试类、49 个测试；Jacoco 在 `test` 阶段检查 `service/impl`、`DefaultCreditStrategy`、`Validator`、`PasswordUtil`、`CsvExporter` 的 60% 行覆盖率。

## 评估入口

不适用：项目是本地桌面应用，没有模型评估；端到端行为由冒烟测试与完整测试承担。

## 前置条件

- JDK 17 或更高；编译目标为 Java 17。
- Maven 3.8 或更高。本机 Maven 3.9.11，运行在 Java 21；PATH 上另有 Java 25.0.2，Maven 使用自己的 `JAVA_HOME`。
- 不需要外部数据库；测试数据写 `target\test-home`，运行产物写 `target\`。
- `mvn` 在 PATH 中；`JAVA_HOME` 指向可用的 JDK。

## 成功信号

- 冒烟测试：`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`；加 `-Djacoco.skip=true` 时输出 `BUILD SUCCESS`。
- 完整测试：`Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，Jacoco 无 `Rule violated`。
- 打包：`BUILD SUCCESS`，生成 `dist\lowcarbon-campus-1.0.0.jar`、`dist\sql\schema.sql`、`dist\启动系统.bat`、`dist\README.md`。

## 验收证据

四栏：判据编号与节名、判定手段、退出码、证据位置。退出码来自 2026-12-09 的实测；原始日志保存在本机任务目录 `C:\ZYS\Workspace\tasks\meta\本地工作流：资产分层与Harness建设\logs\`。

| 判据编号与节名 | 判定手段 | 退出码 | 证据位置 |
|---|---|---|---|
| P1 快速入口（冒烟） | `mvn -Dtest=ApplicationSmokeTest -Djacoco.skip=true test` | 0 | 本机任务目录 `logs/software-construction-smoke-nojacoco.log` |
| P2 完整入口 | `mvn test` | 0 | 本机任务目录 `logs/software-construction-test.log` |
| P3 打包 | `mvn clean package` | 0 | 本机任务目录 `logs/software-construction-package.log` |

测试数汇总：快速入口 1/1 通过；完整入口 49/49 通过；打包 49/49 通过，Jacoco 无 `Rule violated`。

## 失败信号与恢复

| 报错原文 | 原因 | 恢复 |
|---|---|---|
| `BUILD FAILURE` | 编译或测试失败 | 看 `target\surefire-reports\` 摘要与失败用例；先修编译错误，再看业务断言 |
| `Rule violated ... covered ratio is 0.52, but expected minimum is 0.60` | 只运行了部分测试，覆盖率不足 | 跑完整 `mvn test`；只做冒烟时加 `-Djacoco.skip=true` |
| `Tests run: N, Failures: >0` | 业务行为与断言不符 | 按测试类定位；数据库用 `target\test-home`，先删该目录重跑排除脏数据 |
| `mvn` 不是内部或外部命令 | PATH 没有 Maven | 把 Maven `bin` 加入 PATH，或使用绝对路径 |
| `JAVA_HOME` 指向错误版本导致编译失败 | JDK 低于 17 或不可用 | 指向 JDK 17+ 后重跑 |
| antrun 找不到 `sql/schema.sql`、`scripts/start.bat` 或 `README.md` | 打包复制源缺失 | 恢复对应文件后重新 `mvn clean package` |

## Git 基线

- 提交：`b8c9fc5`（`Initial commit`）。
- 分支：`main`。
- 运行前状态（2026-12-09，`git status --short` 原文）：

```text
 M README.md
?? .gitignore
?? code-review/
?? dist/
?? docs/
?? pom.xml
?? scripts/
?? sql/
?? src/
```

`target/`、`data/`、`logs/` 已被 `.gitignore` 覆盖。`dist/` 原先未被覆盖；本入口建立时把 `dist/` 加入 `.gitignore` 并保留目录与其中的生成物。运行后新增的 `target/`、`dist/` 文件归构建产物，不进入提交。

## 覆盖缺口与本地和 CI 归属

- Swing 界面没有自动化检查，界面行为仍靠人工走查。
- 只有一个完整流程冒烟测试；分支与异常路径由各 service 测试覆盖，界面与交互不在其中。
- Jacoco 只检查指定包的 60% 行覆盖率，不是全局覆盖率门槛。
- `mvn package` 不运行绑定在 `verify` 阶段的 SpotBugs；需要静态分析时另跑 `mvn verify`。
- 仓库当前没有 CI 配置：冒烟与完整测试都归本地；接入 CI 时把完整入口作阻断，打包与 `mvn verify` 按发布节奏运行。

最后验证：2026-12-09，提交 `b8c9fc5`，冒烟入口 `mvn -Dtest=ApplicationSmokeTest test` 退出码 1（测试 1/1 通过，Jacoco 0.52 低于 0.60）；跳过覆盖率后 `mvn -Dtest=ApplicationSmokeTest -Djacoco.skip=true test` 退出码 0，`Tests run: 1`，`BUILD SUCCESS`；完整入口 `mvn test` 退出码 0，`Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`；打包入口 `mvn clean package` 退出码 0，`BUILD SUCCESS`，生成 `dist\lowcarbon-campus-1.0.0.jar`、`dist\sql\schema.sql`、`dist\启动系统.bat`、`dist\README.md`。
