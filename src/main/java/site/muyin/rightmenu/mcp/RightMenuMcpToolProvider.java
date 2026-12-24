package site.muyin.rightmenu.mcp;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.app.plugin.ReactiveSettingFetcher;
import run.halo.mcpserver.api.McpToolDefinition;
import run.halo.mcpserver.api.McpToolProvider;
import site.muyin.rightmenu.ai.RightMenuAiSetting;
import site.muyin.rightmenu.setting.RightMenuSetting;
import site.muyin.rightmenu.support.RightMenuPathMatcher;

import java.util.LinkedHashMap;
import java.util.Map;

import static site.muyin.rightmenu.mcp.McpSchemas.fields;
import static site.muyin.rightmenu.mcp.McpSchemas.object;
import static site.muyin.rightmenu.mcp.McpSchemas.text;

/** 全能右键插件 MCP 工具：菜单配置查看、按路径解析启用菜单、AI 设置查看（全部只读）。 */
public final class RightMenuMcpToolProvider implements McpToolProvider {
    private final McpToolSupport support;
    private final ReactiveSettingFetcher settingFetcher;

    RightMenuMcpToolProvider(McpToolSupport support, ReactiveSettingFetcher settingFetcher) {
        this.support = support;
        this.settingFetcher = settingFetcher;
    }

    @Override
    public Flux<McpToolDefinition> tools() {
        return Flux.just(
                support.tool("get_right_menu_setting", "查看右键菜单设置", "Get the general right-menu setting with defaults applied: enabled, includePaths, excludePaths, pjaxCompatible, showNativeOnEditable, groupMenu, style and menuItems (id,label,action,icon,context,group,url,target,enabled,order). Read-only.",
                        true, true, object(fields()), settingOutput(),
                        args -> generalSetting().map(McpViews::setting)),
                support.tool("resolve_right_menu_for_path", "解析路径的右键菜单", "Resolve whether the right-click menu is active on a site path and which menu items are enabled, applying include/exclude path rules and menu item enable/order. Read-only.",
                        true, true, object(fields("path", text(512)), "path"), resolveOutput(),
                        args -> resolve((String) args.get("path"))),
                support.tool("get_right_menu_ai_setting", "查看右键 AI 设置", "Get the AI right-menu setting with bounded defaults: enabled, allowAnonymous, modelName, input/output and rate limits. Read-only.",
                        true, true, object(fields()), aiOutput(),
                        args -> settingFetcher.fetch(RightMenuAiSetting.GROUP, RightMenuAiSetting.class)
                                .defaultIfEmpty(new RightMenuAiSetting())
                                .map(McpViews::aiSetting)));
    }

    private Mono<RightMenuSetting> generalSetting() {
        return settingFetcher.fetch(RightMenuSetting.GROUP, RightMenuSetting.class)
                .defaultIfEmpty(RightMenuSetting.defaults());
    }

    private Mono<Map<String, Object>> resolve(String path) {
        return generalSetting().map(setting -> {
            boolean matched = RightMenuPathMatcher.matches(path, setting.includePathsOrDefault(),
                    setting.excludePathsOrDefault());
            boolean active = setting.enabledOrDefault() && matched;
            return McpViews.resolved(setting.enabledOrDefault(), path, matched, active,
                    setting.enabledMenuItems().size());
        });
    }

    private static Map<String, Object> settingOutput() {
        var itemProperties = new LinkedHashMap<String, Object>();
        itemProperties.put("id", Map.of("type", "string"));
        itemProperties.put("label", Map.of("type", "string"));
        itemProperties.put("action", Map.of("type", "string"));
        itemProperties.put("icon", Map.of("type", "string"));
        itemProperties.put("context", Map.of("type", "string"));
        itemProperties.put("group", Map.of("type", "string"));
        itemProperties.put("url", Map.of("type", "string"));
        itemProperties.put("target", Map.of("type", "string"));
        itemProperties.put("enabled", Map.of("type", "boolean"));
        itemProperties.put("order", Map.of("type", "integer"));
        var item = McpSchemas.object(itemProperties, "id", "label", "action", "icon", "context", "group",
                "url", "target", "enabled", "order");
        var styleProperties = new LinkedHashMap<String, Object>();
        styleProperties.put("theme", Map.of("type", "string"));
        styleProperties.put("primaryColor", Map.of("type", "string"));
        styleProperties.put("menuWidth", Map.of("type", "integer"));
        styleProperties.put("borderRadius", Map.of("type", "integer"));
        var style = McpSchemas.object(styleProperties, "theme", "primaryColor", "menuWidth", "borderRadius");
        var properties = new LinkedHashMap<String, Object>();
        properties.put("enabled", Map.of("type", "boolean"));
        properties.put("includePaths", Map.of("type", "array", "items", Map.of("type", "string")));
        properties.put("excludePaths", Map.of("type", "array", "items", Map.of("type", "string")));
        properties.put("pjaxCompatible", Map.of("type", "boolean"));
        properties.put("showNativeOnEditable", Map.of("type", "boolean"));
        properties.put("groupMenu", Map.of("type", "boolean"));
        properties.put("style", style);
        properties.put("menuItems", Map.of("type", "array", "items", item));
        return McpSchemas.object(properties, "enabled", "includePaths", "excludePaths", "pjaxCompatible",
                "showNativeOnEditable", "groupMenu", "style", "menuItems");
    }

    private static Map<String, Object> resolveOutput() {
        var properties = new LinkedHashMap<String, Object>();
        properties.put("enabled", Map.of("type", "boolean"));
        properties.put("path", Map.of("type", "string"));
        properties.put("pathMatched", Map.of("type", "boolean"));
        properties.put("active", Map.of("type", "boolean"));
        properties.put("itemCount", Map.of("type", "integer"));
        return McpSchemas.object(properties, "enabled", "path", "pathMatched", "active", "itemCount");
    }

    private static Map<String, Object> aiOutput() {
        var properties = new LinkedHashMap<String, Object>();
        properties.put("enabled", Map.of("type", "boolean"));
        properties.put("allowAnonymous", Map.of("type", "boolean"));
        properties.put("modelName", Map.of("type", "string"));
        properties.put("maxInputCharacters", Map.of("type", "integer"));
        properties.put("maxOutputTokens", Map.of("type", "integer"));
        properties.put("requestsPerMinute", Map.of("type", "integer"));
        properties.put("requestsPerDay", Map.of("type", "integer"));
        properties.put("siteRequestsPerDay", Map.of("type", "integer"));
        properties.put("maxConcurrentRequests", Map.of("type", "integer"));
        return McpSchemas.object(properties, "enabled", "allowAnonymous", "modelName", "maxInputCharacters",
                "maxOutputTokens", "requestsPerMinute", "requestsPerDay", "siteRequestsPerDay",
                "maxConcurrentRequests");
    }
}
