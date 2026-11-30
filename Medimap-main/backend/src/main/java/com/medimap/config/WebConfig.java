package com.medimap.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimap.model.User;
import com.medimap.security.JwtService;
import com.medimap.store.DataStore;
import com.medimap.web.ApiInterceptor;
import com.medimap.web.CurrentUser;
import com.medimap.web.HttpError;
import com.medimap.web.JsonBody;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final JwtService jwt;
    private final DataStore store;
    private final ObjectMapper mapper;
    private final String corsOrigin;

    public WebConfig(JwtService jwt, DataStore store, ObjectMapper mapper, @Value("${medimap.cors-origin}") String corsOrigin) {
        this.jwt = jwt;
        this.store = store;
        this.mapper = mapper;
        this.corsOrigin = corsOrigin;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ApiInterceptor(jwt, store)).addPathPatterns("/api/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(corsOrigin)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization");
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter p) { return p.getParameterType() == JsonBody.class; }

            @Override
            @SuppressWarnings("unchecked")
            public Object resolveArgument(MethodParameter p, ModelAndViewContainer mav, NativeWebRequest web, WebDataBinderFactory f)
                    throws IOException {
                HttpServletRequest req = web.getNativeRequest(HttpServletRequest.class);
                byte[] bytes = req.getInputStream().readAllBytes();
                if (bytes.length == 0) return new JsonBody(Map.of());
                try {
                    JsonNode node = mapper.readTree(bytes);
                    if (node != null && node.isObject()) return new JsonBody(mapper.convertValue(node, Map.class));
                    return new JsonBody(Map.of());
                } catch (IOException e) {
                    throw new HttpError(400, "Invalid JSON body");
                }
            }
        });
        resolvers.add(new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter p) {
                return p.hasParameterAnnotation(CurrentUser.class) && p.getParameterType() == User.class;
            }

            @Override
            public Object resolveArgument(MethodParameter p, ModelAndViewContainer mav, NativeWebRequest web, WebDataBinderFactory f) {
                return web.getAttribute(ApiInterceptor.USER_ATTR, NativeWebRequest.SCOPE_REQUEST);
            }
        });
    }
}
