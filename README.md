# Jira User Directory Report

适用于 Jira Server/Data Center 8.20.x 的管理员用户目录报表插件。插件在 **管理 → 用户管理** 中增加“用户目录报表”入口。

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
| Jira Server/Data Center | 8.20.x |
| 编译目标版本 | 8.20.22 |
| AMPS | 8.16.2 |
| 构建 JDK | Java 11 |
| 插件字节码 | Java 8 |
| 插件版本 | 1.0.1 |

## 构建

```bash
JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64 \
PATH=/usr/lib/jvm/java-11-openjdk-amd64/bin:$PATH \
mvn clean package
```

Jira 8.20.x 通常运行于 Java 11。插件使用 Java 11 构建，同时输出 Java 8 字节码，以兼容整个 Jira 8.20.x 支持范围。

生成的安装包：

```text
target/jira-user-directory-report-1.0.1.jar
```

## 安装与使用

1. 使用 Jira 系统管理员账号进入 **管理应用 → 管理应用**。
2. 上传 `jira-user-directory-report-1.0.1.jar`。
3. 进入 **管理 → 用户管理 → 用户目录报表**。
4. 设置筛选条件后点击“筛选”，或点击“导出筛选结果 CSV”。

CSV 使用 UTF-8 BOM，可直接通过 Microsoft Excel 打开，并对以 `=`, `+`, `-`, `@` 开头的单元格内容进行公式注入防护。
