/*
 * Copyright 2024 EPAM Systems.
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

package com.epam.digital.data.platform.excerpt.service;

import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepository;
import com.epam.digital.data.platform.excerpt.dao.ExcerptRecord;
import com.epam.digital.data.platform.excerpt.model.Request;
import com.epam.digital.data.platform.starter.kafka.config.properties.KafkaProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.FAILED;

@Component
public class KafkaHelper {

  private final Logger log = LoggerFactory.getLogger(KafkaHelper.class);

  private final KafkaTemplate<String, Request<ExcerptWorkerEventDto>> kafkaTemplate;
  private final KafkaProperties kafkaProperties;
  private final ExcerptRecordRepository excerptRecordRepository;

  public KafkaHelper(
      KafkaTemplate<String, Request<ExcerptWorkerEventDto>> kafkaTemplate,
      KafkaProperties kafkaProperties,
      ExcerptRecordRepository excerptRecordRepository) {
    this.kafkaTemplate = kafkaTemplate;
    this.kafkaProperties = kafkaProperties;
    this.excerptRecordRepository = excerptRecordRepository;
  }

  public void send(ExcerptRecord newRecord, String name, Map<String, Object> json, String templateType) {
    var event = new ExcerptWorkerEventDto(newRecord.getId(), name, json, newRecord.getSignatureRequired());
    Request<ExcerptWorkerEventDto> request = new Request<>(event);

    log.info("Send Excerpt generation Event to Kafka");
    var topic = kafkaProperties.getTopics().get(templateType);
    var future = kafkaTemplate.send(topic, request);

    future.whenComplete((stringRequestSendResult, throwable) -> {
      if (throwable != null) {
        log.warn("Failed to send excerpt generation event to Kafka, record marked as FAILED: id={}", newRecord.getId(), throwable);
        newRecord.setStatus(FAILED);
        newRecord.setStatusDetails("Failed to send data for processing");
        excerptRecordRepository.save(newRecord);
      }
    });
  }
}
