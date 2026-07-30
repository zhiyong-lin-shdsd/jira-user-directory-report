# Jira User Directory Report for Jira 10

适用于 Jira Data Center 10.3.x、Java 17 的管理员用户目录报表插件。插件在 **管理 → 用户管理** 中增加“用户目录报表”入口。

## 功能

- 按用户名、显示名称或邮箱搜索用户。
- 按用户组、用户目录、活跃状态和 Jira 许可状态筛选。
- 显示用户名、显示名称、邮箱、来源用户目录及目录 ID。
- 显示用户所属的全部有效用户组。
- 显示用户是否活跃，以及是否具有 Jira 应用许可。
- 支持 25、50、100、250 条分页。
- 将当前筛选条件匹配的全部用户导出为 UTF-8 CSV。
- 仅 Jira 管理员和 Jira 系统管理员能够访问页面及导出地址。

“有许可”表示用户处于活跃状态，并且至少拥有一个 Jira 应用角色。停用用户即使仍属于应用访问组，也显示为“无许可”。

## 兼容性

| 项目 | 版本 |
| --- | --- |
| Jira Data Center | 10.3.x |
| 编译目标版本 | 10.3.0 |
| AMPS | 8.16.2 |
| 构建及运行 JDK | Java 17 |
| 插件字节码 | Java 17 |
| 插件版本 | 3.0.0 |

## 构建

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 \
PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH \
mvn clean package
```

本版本使用 Java 17 API 和 Java 17 字节码，只用于运行在 Java 17 上的 Jira 10.3.x。Jira 8.20.x 请继续使用插件 1.0.1，Jira 9.12.x 请使用插件 2.0.0。

生成的安装包：

```text
target/jira-user-directory-report-jira10-3.0.0.jar
```

## 安装与使用

1. 使用 Jira 系统管理员账号进入 **管理应用 → 管理应用**。
2. 上传 `jira-user-directory-report-jira10-3.0.0.jar`。
3. 进入 **管理 → 用户管理 → 用户目录报表**。
4. 设置筛选条件后点击“筛选”，或点击“导出筛选结果 CSV”。

CSV 使用 UTF-8 BOM，可直接通过 Microsoft Excel 打开，并对以 `=`, `+`, `-`, `@` 开头的单元格内容进行公式注入防护。
