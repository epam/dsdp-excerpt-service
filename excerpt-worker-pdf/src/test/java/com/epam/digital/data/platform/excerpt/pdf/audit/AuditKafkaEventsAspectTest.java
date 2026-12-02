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

package com.epam.digital.data.platform.excerpt.pdf.audit;

import com.epam.digital.data.platform.excerpt.core.audit.AuditableListener;
import com.epam.digital.data.platform.excerpt.core.audit.KafkaAuditAspect;
import com.epam.digital.data.platform.excerpt.core.audit.KafkaAuditProcessor;
import com.epam.digital.data.platform.excerpt.core.audit.KafkaEventsFacade;
import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.model.Request;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.annotation.KafkaListener;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@Import({AopAutoConfiguration.class})
@SpringBootTest(
    classes = {
      KafkaAuditAspect.class,
      KafkaAuditProcessor.class,
      AuditKafkaEventsAspectTest.MockListener.class
    })
class AuditKafkaEventsAspectTest {

  @Autowired
  private MockListener mockListener;

  @MockitoBean
  private KafkaEventsFacade pdfWorkerKafkaEventsFacade;

  @Test
  void expectAuditAspectBeforeAndAfterListener() {
    var excerptWorkerEventDto = new ExcerptWorkerEventDto();
    excerptWorkerEventDto.setRecordId(UUID.randomUUID());
    mockListener.generate(new Request<>(excerptWorkerEventDto));

    verify(pdfWorkerKafkaEventsFacade, times(2))
            .sendKafkaAudit(any(), any(), any(), any(), any(), any());
  }

  @TestComponent
  static class MockListener {

    @AuditableListener(action = "GENERATE EXCERPT")
    @KafkaListener
    void generate(Request<ExcerptWorkerEventDto> request) {}
  }
}
