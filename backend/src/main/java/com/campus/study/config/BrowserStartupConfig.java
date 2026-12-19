package com.campus.study.config;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 启动完成后自动用系统默认浏览器打开前端界面（轻量方案）。
 * 可通过 campus.ui.auto-open=false 关闭，或用 campus.ui.url 修改地址。
 */
@Configuration
public class BrowserStartupConfig {

    private static final Logger log = LoggerFactory.getLogger(BrowserStartupConfig.class);

    @Bean
    @ConditionalOnProperty(name = "campus.ui.auto-open", havingValue = "true", matchIfMissing = true)
    public ApplicationRunner openUiInBrowser(@Value("${campus.ui.url:http://localhost:5173}") String uiUrl) {
        return args -> {
            try {
                if (GraphicsEnvironment.isHeadless()
                        || !Desktop.isDesktopSupported()
                        || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    log.info("当前环境不支持自动打开浏览器，请手动访问前端地址: {}", uiUrl);
                    return;
                }
                Desktop.getDesktop().browse(URI.create(uiUrl));
                log.info("已自动打开前端界面: {}", uiUrl);
            } catch (Exception e) {
                log.warn("自动打开浏览器失败，请手动访问前端地址: {}", uiUrl, e);
            }
        };
    }
}
