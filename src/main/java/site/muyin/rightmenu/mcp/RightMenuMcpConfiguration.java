package site.muyin.rightmenu.mcp;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import run.halo.app.plugin.ReactiveSettingFetcher;

/** MCP API 由 mcp-server 插件类加载器提供，Provider 不参与组件扫描。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "run.halo.mcpserver.api.McpToolProvider")
public class RightMenuMcpConfiguration {
    @Bean
    McpToolSupport rightMenuMcpToolSupport() {
        return new McpToolSupport();
    }

    @Bean
    RightMenuMcpToolProvider rightMenuMcpToolProvider(McpToolSupport support,
                                                      ReactiveSettingFetcher settingFetcher) {
        return new RightMenuMcpToolProvider(support, settingFetcher);
    }
}
