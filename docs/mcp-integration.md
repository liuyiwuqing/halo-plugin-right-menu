# MCP 接入

通过 `site.muyin.rightmenu.mcp` 包向 Halo MCP Server 暴露全能右键插件的菜单配置查看、路径启用解析与 AI 设置查看工具（全部只读）。

## 依赖与注册

- `build.gradle`：`ext` 新增 `mcpServerApiVersion = '1.5.0'`，`compileOnly` / `testImplementation` 引入 `run.halo.mcpserver:api`。
- `plugin.yaml`：在既有 `spec.pluginDependencies` 中追加可选依赖 `"mcp-server?": ">=1.5.0 & <2.0.0"`（与 `PluginMember?`、`LinksSubmit?`、`ai-foundation?` 并列，未新建重复字段）。
- `RightMenuMcpConfiguration`：`@ConditionalOnClass(name = "run.halo.mcpserver.api.McpToolProvider")` 条件注册 `McpToolSupport` 与 `RightMenuMcpToolProvider`（依赖 `ReactiveSettingFetcher`）。

## 工具清单（3 个，全部只读）

| 工具 | 说明 |
| --- | --- |
| `get_right_menu_setting` | 读取 `general` 分组设置，缺失时回退 `RightMenuSetting.defaults()`；输出 `enabled`、`includePaths`、`excludePaths`、`pjaxCompatible`、`showNativeOnEditable`、`groupMenu`、`style{theme,primaryColor,menuWidth,borderRadius}` 与 `menuItems[{id,label,action,icon,context,group,url,target,enabled,order}]` |
| `resolve_right_menu_for_path` | 输入站点 `path`，复用 `RightMenuPathMatcher.matches` 套用启用/排除规则，并结合总开关输出 `enabled`、`pathMatched`、`active`、`itemCount`（仅当 `active` 时统计 `enabledMenuItems()` 数量，否则为 0）。不写数据、不加载主题页面 |
| `get_right_menu_ai_setting` | 读取 `ai` 分组 `RightMenuAiSetting`，输出 `enabled`、`allowAnonymous`、`modelName` 与经 `inputLimit()`/`outputLimit()`/`minuteLimit()`/`dailyLimit()`/`siteDailyLimit()`/`concurrentLimit()` 归一化（夹在上下限内）的输入输出与限流字段 |

## 约定

- 路径规则语义与主题端一致：排除规则优先于启用规则；启用路径为空表示全站启用；支持精确路径、`/**`、`/*`、`/posts/{slug}`。
- 仅暴露只读查询；菜单项的启用/排序、路径配置与 AI 开关修改仍走控制台设置表单，避免 MCP 写入与设置保存并发覆盖。
- 不输出 AI 网关/模型凭证（`RightMenuAiSetting` 仅含开关、模型名与限额字段；模型凭证由 `ai-foundation` 管理）。
- 错误码：参数非法 → `INVALID_ARGUMENT`，资源不存在 → `NOT_FOUND`，冲突 → `CONFLICT`，授权失败 → `FORBIDDEN`，内部 4.5 秒超时 → `TOOL_TIMEOUT`，其余异常 → `INTERNAL` 且不泄漏异常正文；权限由 MCP Server 统一控制。

## 验证

```bash
./gradlew test --tests 'site.muyin.rightmenu.*' -x processResources -x processUiResources
```
