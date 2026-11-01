package com.qiji.cps.module.cps.framework.web.config;

import com.qiji.cps.framework.swagger.config.QijiSwaggerAutoConfiguration;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * cps 模块的 web 组件 Configuration
 *
 * @author AgenticCPS
 */
@Configuration(proxyBeanMethods = false)
public class CpsWebConfiguration {

    /**
     * cps 模块的 API 分组
     */
    @Bean
    public GroupedOpenApi cpsGroupedOpenApi() {
        return QijiSwaggerAutoConfiguration.buildGroupedOpenApi("cps", "cps", "cpx", "/openapi");
    }

}
