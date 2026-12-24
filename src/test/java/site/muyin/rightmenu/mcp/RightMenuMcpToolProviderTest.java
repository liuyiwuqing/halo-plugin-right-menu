package site.muyin.rightmenu.mcp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import run.halo.app.plugin.ReactiveSettingFetcher;
import run.halo.mcpserver.api.McpToolDefinition;
import run.halo.mcpserver.api.McpToolInvocation;
import run.halo.mcpserver.api.McpToolResult;
import site.muyin.rightmenu.ai.RightMenuAiSetting;
import site.muyin.rightmenu.setting.RightMenuSetting;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RightMenuMcpToolProviderTest {
    private ReactiveSettingFetcher settingFetcher;
    private Map<String, McpToolDefinition> tools;

    @BeforeEach
    void setUp() {
        settingFetcher = Mockito.mock(ReactiveSettingFetcher.class);
        Mockito.when(settingFetcher.fetch(ArgumentMatchers.eq(RightMenuSetting.GROUP),
                        ArgumentMatchers.eq(RightMenuSetting.class)))
                .thenReturn(Mono.just(RightMenuSetting.defaults()));
        Mockito.when(settingFetcher.fetch(ArgumentMatchers.eq(RightMenuAiSetting.GROUP),
                        ArgumentMatchers.eq(RightMenuAiSetting.class)))
                .thenReturn(Mono.just(new RightMenuAiSetting().setEnabled(true).setModelName("gpt-x")
                        .setMaxInputCharacters(99999)));
        var provider = new RightMenuMcpToolProvider(new McpToolSupport(), settingFetcher);
        tools = provider.tools().collectList().block().stream()
                .collect(Collectors.toMap(McpToolDefinition::name, tool -> tool));
    }

    private McpToolResult invoke(String name, Map<String, Object> args) {
        return tools.get(name).handler().execute(new McpToolInvocation(name, args)).block();
    }

    private static void assertError(McpToolResult result, String code) {
        assertTrue(result.error());
        assertEquals(code, ((Map<?, ?>) result.structuredContent().get("error")).get("code"));
    }

    @Test
    void registersThreeReadOnlyTools() {
        assertEquals(Set.of("get_right_menu_setting", "resolve_right_menu_for_path", "get_right_menu_ai_setting"),
                tools.keySet());
        for (var tool : tools.values()) {
            assertTrue(tool.annotations().readOnlyHint(), tool.name());
        }
    }

    @Test
    void settingReturnsDefaultsAndMenuItems() {
        var result = invoke("get_right_menu_setting", Map.of());
        assertFalse(result.error());
        var content = result.structuredContent();
        assertEquals(true, content.get("enabled"));
        assertEquals(List.of(), content.get("includePaths"));
        assertEquals(List.of("/console/**", "/uc/**", "/apis/**"), content.get("excludePaths"));
        assertEquals("auto", ((Map<?, ?>) content.get("style")).get("theme"));
        var items = (List<?>) content.get("menuItems");
        assertTrue(items.size() > 10);
        var first = (Map<?, ?>) items.getFirst();
        assertEquals("copy-page-link", first.get("id"));
        assertTrue((Boolean) first.get("enabled"));
    }

    @Test
    void resolveExcludesConsolePaths() {
        var result = invoke("resolve_right_menu_for_path", Map.of("path", "/console/posts"));
        assertFalse(result.error());
        var content = result.structuredContent();
        assertEquals(true, content.get("enabled"));
        assertEquals(false, content.get("pathMatched"));
        assertEquals(false, content.get("active"));
    }

    @Test
    void resolveIncludesRegularSitePathAndCountsEnabledItems() {
        var result = invoke("resolve_right_menu_for_path", Map.of("path", "/posts/hello"));
        assertFalse(result.error());
        var content = result.structuredContent();
        assertEquals(true, content.get("pathMatched"));
        assertEquals(true, content.get("active"));
        assertTrue(((Number) content.get("itemCount")).intValue() > 0);
    }

    @Test
    void resolveReturnsInactiveWhenDisabled() {
        Mockito.when(settingFetcher.fetch(ArgumentMatchers.eq(RightMenuSetting.GROUP),
                        ArgumentMatchers.eq(RightMenuSetting.class)))
                .thenReturn(Mono.just(RightMenuSetting.defaults().setEnabled(false)));
        var content = invoke("resolve_right_menu_for_path", Map.of("path", "/posts/hello")).structuredContent();
        assertEquals(false, content.get("active"));
        assertEquals(0, ((Number) content.get("itemCount")).intValue());
    }

    @Test
    void aiSettingAppliesBoundedLimits() {
        var result = invoke("get_right_menu_ai_setting", Map.of());
        assertFalse(result.error());
        var content = result.structuredContent();
        assertEquals(true, content.get("enabled"));
        assertEquals(false, content.get("allowAnonymous"));
        assertEquals("gpt-x", content.get("modelName"));
        assertEquals(6000, ((Number) content.get("maxInputCharacters")).intValue());
        assertEquals(800, ((Number) content.get("maxOutputTokens")).intValue());
        assertEquals(3, ((Number) content.get("requestsPerMinute")).intValue());
        assertEquals(20, ((Number) content.get("requestsPerDay")).intValue());
        assertEquals(200, ((Number) content.get("siteRequestsPerDay")).intValue());
        assertEquals(2, ((Number) content.get("maxConcurrentRequests")).intValue());
    }

    @Test
    void aiSettingFallsBackToDefaultsWhenMissing() {
        Mockito.when(settingFetcher.fetch(ArgumentMatchers.eq(RightMenuAiSetting.GROUP),
                        ArgumentMatchers.eq(RightMenuAiSetting.class)))
                .thenReturn(Mono.empty());
        var content = invoke("get_right_menu_ai_setting", Map.of()).structuredContent();
        assertEquals(false, content.get("enabled"));
        assertEquals("", content.get("modelName"));
        assertEquals(3000, ((Number) content.get("maxInputCharacters")).intValue());
    }

    @Test
    void validatesArgumentsAndHidesFailureDetails() {
        assertError(invoke("resolve_right_menu_for_path", Map.of()), "INVALID_ARGUMENT");
        assertError(invoke("resolve_right_menu_for_path", Map.of("path", 1)), "INVALID_ARGUMENT");
        Mockito.when(settingFetcher.fetch(ArgumentMatchers.eq(RightMenuSetting.GROUP),
                        ArgumentMatchers.eq(RightMenuSetting.class)))
                .thenReturn(Mono.error(new IllegalStateException("secret-detail")));
        var result = invoke("get_right_menu_setting", Map.of());
        assertError(result, "INTERNAL");
        assertFalse(result.structuredContent().get("error").toString().contains("secret-detail"));
    }
}
