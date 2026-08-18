package com.backend.securitytemplateresolver.security.config;

import com.backend.securitytemplateresolver.security.interceptor.RoleCheckInterceptor;
import com.backend.securitytemplateresolver.security.resolver.ClienteOwnerArgumentResolver;
import com.backend.securitytemplateresolver.security.resolver.UsuarioAutenticadoArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Wires the security package's custom resolvers and interceptor into Spring MVC so
 * they run automatically on every request, without any per-endpoint boilerplate.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final RoleCheckInterceptor roleCheckInterceptor;
    private final UsuarioAutenticadoArgumentResolver usuarioAutenticadoArgumentResolver;
    private final ClienteOwnerArgumentResolver clienteOwnerArgumentResolver;

    public WebMvcConfig(
            RoleCheckInterceptor roleCheckInterceptor,
            UsuarioAutenticadoArgumentResolver usuarioAutenticadoArgumentResolver,
            ClienteOwnerArgumentResolver clienteOwnerArgumentResolver
    ) {
        this.roleCheckInterceptor = roleCheckInterceptor;
        this.usuarioAutenticadoArgumentResolver = usuarioAutenticadoArgumentResolver;
        this.clienteOwnerArgumentResolver = clienteOwnerArgumentResolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(roleCheckInterceptor);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(usuarioAutenticadoArgumentResolver);
        resolvers.add(clienteOwnerArgumentResolver);
    }
}
