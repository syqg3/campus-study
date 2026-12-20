package com.campus.study.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 3 接口文档的最小配置：文档标题、版本、鉴权方式与业务码说明。
 * 访问地址：http://localhost:8080/doc.html
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "BearerAuth";

    @Bean
    public OpenAPI campusStudyOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("校园智学助手接口文档")
                        .description("大学生课程学习与二手学习资料循环平台后端接口。"
                                + "除登录、注册等公开接口外，其余接口需在请求头携带 Authorization: Bearer <token>。"
                                + "统一返回结构为 {code, message, data}：业务成功 200，参数或业务校验失败 400，"
                                + "未登录 401，无权限 403，资源不存在或状态冲突 4001/4002，系统异常 500。")
                        .version("0.2.0"))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("填写登录接口返回的 token，无需重复添加 Bearer 前缀")));
    }
}
