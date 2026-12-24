package site.muyin.rightmenu.mcp;

import site.muyin.rightmenu.ai.RightMenuAiSetting;
import site.muyin.rightmenu.setting.RightMenuSetting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** MCP 输出的视图构造。 */
final class McpViews {
    private McpViews() {}

    static Map<String, Object> setting(RightMenuSetting setting) {
        var style = setting.styleOrDefault();
        List<Map<String, Object>> items = new ArrayList<>();
        if (setting.getMenuItems() != null) {
            for (var item : setting.getMenuItems()) {
                if (item == null) continue;
                items.add(values("id", item.getId() == null ? "" : item.getId(),
                        "label", item.getLabel() == null ? "" : item.getLabel(),
                        "action", item.getAction() == null ? "" : item.getAction(),
                        "icon", item.getIcon() == null ? "" : item.getIcon(),
                        "context", item.getContext() == null ? "" : item.getContext(),
                        "group", item.getGroup() == null ? "" : item.getGroup(),
                        "url", item.getUrl() == null ? "" : item.getUrl(),
                        "target", item.getTarget() == null ? "" : item.getTarget(),
                        "enabled", item.enabledOrDefault(),
                        "order", item.getOrder() == null ? 0 : item.getOrder()));
            }
        }
        return values("enabled", setting.enabledOrDefault(),
                "includePaths", setting.includePathsOrDefault(),
                "excludePaths", setting.excludePathsOrDefault(),
                "pjaxCompatible", setting.pjaxCompatibleOrDefault(),
                "showNativeOnEditable", setting.showNativeOnEditableOrDefault(),
                "groupMenu", !Boolean.FALSE.equals(setting.getGroupMenu()),
                "style", values("theme", style.getTheme() == null ? "auto" : style.getTheme(),
                        "primaryColor", style.getPrimaryColor() == null ? "#111827" : style.getPrimaryColor(),
                        "menuWidth", style.getMenuWidth() == null ? 220 : style.getMenuWidth(),
                        "borderRadius", style.getBorderRadius() == null ? 8 : style.getBorderRadius()),
                "menuItems", items);
    }

    static Map<String, Object> resolved(boolean enabled, String path, boolean pathMatched, boolean active,
                                         int itemCount) {
        return values("enabled", enabled, "path", path, "pathMatched", pathMatched, "active", active,
                "itemCount", active ? itemCount : 0);
    }

    static Map<String, Object> aiSetting(RightMenuAiSetting setting) {
        return values("enabled", setting.enabledOrDefault(),
                "allowAnonymous", setting.allowAnonymousOrDefault(),
                "modelName", setting.getModelName() == null ? "" : setting.getModelName(),
                "maxInputCharacters", setting.inputLimit(),
                "maxOutputTokens", setting.outputLimit(),
                "requestsPerMinute", setting.minuteLimit(),
                "requestsPerDay", setting.dailyLimit(),
                "siteRequestsPerDay", setting.siteDailyLimit(),
                "maxConcurrentRequests", setting.concurrentLimit());
    }

    static Map<String, Object> values(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i + 1] != null) map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }
}
