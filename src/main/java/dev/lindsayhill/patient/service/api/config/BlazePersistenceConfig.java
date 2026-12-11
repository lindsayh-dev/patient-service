package dev.lindsayhill.patient.service.api.config;

import com.blazebit.persistence.Criteria;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.integration.view.spring.EnableEntityViews;
import com.blazebit.persistence.spi.CriteriaBuilderConfiguration;
import com.blazebit.persistence.spring.data.repository.config.EnableBlazeRepositories;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.spi.EntityViewConfiguration;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@RequiredArgsConstructor
@EnableEntityViews("dev.lindsayhill.patient.service.api.controller.dto")
@EnableJpaRepositories(basePackages = "dev.lindsayhill.patient.service.api.repository.jpa")
@EnableBlazeRepositories(basePackages = "dev.lindsayhill.patient.service.api.repository.blaze")
public class BlazePersistenceConfig {

  private final EntityManagerFactory entityManagerFactory;

  @Bean
  public CriteriaBuilderFactory createCriteriaBuilderFactory() {
    CriteriaBuilderConfiguration config = Criteria.getDefault();
    return config.createCriteriaBuilderFactory(entityManagerFactory);
  }

  @Bean
  public EntityViewManager createEntityViewManager(
      CriteriaBuilderFactory criteriaBuilderFactory,
      EntityViewConfiguration entityViewConfiguration) {
    return entityViewConfiguration.createEntityViewManager(criteriaBuilderFactory);
  }
}
