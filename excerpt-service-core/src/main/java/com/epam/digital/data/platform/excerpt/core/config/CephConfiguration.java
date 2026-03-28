/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.excerpt.core.config;

import com.epam.digital.data.platform.integration.ceph.config.S3ConfigProperties;
import com.epam.digital.data.platform.integration.ceph.factory.CephS3Factory;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CephConfiguration {

  @Bean
  @ConfigurationProperties(prefix = "s3.config")
  public S3ConfigProperties s3ConfigProperties() {
    return new S3ConfigProperties();
  }

  @Bean
  public CephS3Factory cephS3Factory(SslBundles sslBundles) {
    return new CephS3Factory(s3ConfigProperties(), sslBundles);
  }

  @Bean
  public CephService excerptCephService(
      @Value("${file-excerpt-ceph.http-endpoint}") String uri,
      @Value("${file-excerpt-ceph.access-key}") String accessKey,
      @Value("${file-excerpt-ceph.secret-key}") String secretKey,
      CephS3Factory cephS3Factory) {
    return cephS3Factory.createCephService(uri, accessKey, secretKey);
  }

  @Bean
  public CephService excerptTemplatesCephService(
      @Value("${excerpt-templates-ceph.http-endpoint}") String uri,
      @Value("${excerpt-templates-ceph.access-key}") String accessKey,
      @Value("${excerpt-templates-ceph.secret-key}") String secretKey,
      CephS3Factory cephS3Factory) {
    return cephS3Factory.createCephService(uri, accessKey, secretKey);
  }
}
