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

package com.epam.digital.data.platform.excerpt.pdf.listener;

import com.epam.digital.data.platform.excerpt.core.audit.AuditableListener;
import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.model.Request;
import com.epam.digital.data.platform.excerpt.pdf.service.PdfWorkerExcerptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PdfWorkerExcerptListener {

  private final Logger log = LoggerFactory.getLogger(PdfWorkerExcerptListener.class);

  private final PdfWorkerExcerptService pdfWorkerExcerptService;

  public PdfWorkerExcerptListener(PdfWorkerExcerptService pdfWorkerExcerptService) {
    this.pdfWorkerExcerptService = pdfWorkerExcerptService;
  }

  @AuditableListener(action = "WORKER_EXCERPT_PDF")
  @KafkaListener(
      topics = "\u0023{kafkaProperties.topics['pdf']}",
      groupId = "\u0023{kafkaProperties.consumer.groupId}",
      containerFactory = "concurrentKafkaListenerContainerFactory")
  public void generate(Request<ExcerptWorkerEventDto> input) {
    log.debug("Kafka event received, recordId={}",
        input.getPayload() != null ? input.getPayload().getRecordId() : null);
    if (input.getPayload() != null) {
      log.info(
          "Generate Excerpt with template: {}, record id: {}",
          input.getPayload().getExcerptType(),
          input.getPayload().getRecordId());
    }

    pdfWorkerExcerptService.generateExcerpt(input.getPayload());
  }
}
