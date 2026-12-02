/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.excerpt.config;

import com.epam.digital.data.platform.client.ExternalContextService;
import com.epam.digital.data.platform.dso.client.DigitalSealClient;
import com.epam.digital.data.platform.excerpt.service.DigitalSignatureService;
import com.epam.digital.data.platform.excerpt.service.DsoDigitalSignatureService;
import com.epam.digital.data.platform.integration.ceph.factory.CephS3Factory;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import com.epam.digital.data.platform.storage.context.factory.ApplicationContextServiceFactory;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.s3.config.CephStorageConfiguration;
import com.epam.digital.data.platform.storage.s3.factory.CephStorageServiceFactory;
import com.epam.digital.data.platform.storage.s3.service.CephFormDataStorageService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/**
 * Configuration class for setting up the DSO (Digital Seal Operator) digital signature service.
 * This configuration is activated when the property "digital-signature.provider" is set to "dso" or is missing (default).
 * It enables Feign clients for the DigitalSealRestClient and defines beans for StorageServiceFactory, ApplicationContextService, and DigitalSignatureService.
 * The DigitalSignatureService bean is implemented by the DsoDigitalSignatureService class, which uses the ApplicationContextService, FormDataStorageService, DigitalSealRestClient, and JsonMapper for its operations.
 */
@Configuration
@ConditionalOnProperty(value = "digital-signature.provider", havingValue = "dso", matchIfMissing = true)
@EnableFeignClients(clients = {DigitalSealClient.class})
public class DsoDigitalSignatureConfig {

  @Bean
  public ApplicationContextService applicationContextService(ExternalContextService externalContextService,
                                                             IdmService idmService) {
    return new ApplicationContextServiceFactory()
      .applicationExternalContextService(externalContextService, idmService);
  }

  @Bean
  @ConditionalOnProperty(prefix = "storage.datafactory-excerpt-signature-storage", name = "type", havingValue = "ceph")
  @ConfigurationProperties(prefix = "storage.datafactory-excerpt-signature-storage.backend.ceph")
  public CephStorageConfiguration datafactoryExcerptDataStorageConfiguration() {
    return new CephStorageConfiguration();
  }

  @Bean
  @ConditionalOnProperty(prefix = "storage.datafactory-excerpt-signature-storage", name = "type", havingValue = "ceph")
  public CephFormDataStorageService datafactoryExcerptDataStorageService(JsonMapper jsonMapper,
                                                                         CephS3Factory cephFactory,
                                                                         @Qualifier("datafactoryExcerptDataStorageConfiguration")
                                                                         CephStorageConfiguration datafactoryExcerptDataStorageConfiguration) {
    return new CephStorageServiceFactory(jsonMapper, cephFactory).cephformDataStorageService(datafactoryExcerptDataStorageConfiguration);
  }

  @Bean
  public DigitalSignatureService digitalSignatureService(ApplicationContextService applicationContextService,
                                                         CephFormDataStorageService datafactoryExcerptDataStorageService,
                                                         DigitalSealClient digitalSealClient,
                                                         JsonMapper jsonMapper) {
    return new DsoDigitalSignatureService(applicationContextService, datafactoryExcerptDataStorageService,
      digitalSealClient, jsonMapper);
  }
}