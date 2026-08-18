package com.backend.securitytemplateresolver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EntityScan(basePackages = "com.backend.securitytemplateresolver.security.entity")
@EnableJpaRepositories(basePackages = "com.backend.securitytemplateresolver.security.repository")
public class SecuritytemplateresolverApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecuritytemplateresolverApplication.class, args);
    }

}
