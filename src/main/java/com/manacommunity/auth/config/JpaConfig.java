package com.manacommunity.auth.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EntityScan(basePackages = {"com.manacommunity.auth", "com.manacommunity.common"})
@EnableJpaRepositories(basePackages = {"com.manacommunity.auth", "com.manacommunity.common"})
public class JpaConfig {
}
