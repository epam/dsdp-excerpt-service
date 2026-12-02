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

package com.epam.digital.data.platform.excerpt.service;

import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepository;
import com.epam.digital.data.platform.excerpt.exception.MandatoryHeaderMissingException;
import com.epam.digital.data.platform.excerpt.model.RequestContext;
import com.epam.digital.data.platform.excerpt.model.SecurityContext;
import com.epam.digital.data.platform.excerpt.util.JwtHelper;
import com.epam.digital.data.platform.excerpt.dao.ExcerptRecord;
import com.epam.digital.data.platform.excerpt.dao.ExcerptTemplate;
import com.epam.digital.data.platform.excerpt.model.ExcerptEventDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcerptGenerationServiceTest {

  static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  ExcerptGenerationService instance;

  @Mock
  ExcerptRecordRepository recordRepository;
  @Mock
  LocalizedExcerptTemplateProvider localizedExcerptTemplateProvider;
  @Mock
  KafkaHelper kafkaHelper;
  @Mock
  JwtHelper jwtHelper;
  @Mock
  DigitalSignatureService digitalSignatureService;

  @BeforeEach
  void setup() {
    instance =
        new ExcerptGenerationService(
            recordRepository,
            localizedExcerptTemplateProvider,
            kafkaHelper,
            jwtHelper,
            digitalSignatureService,
            true);
  }

  @Test
  void failWhenTemplateTypeNotFound() {
    when(localizedExcerptTemplateProvider.getLocalizedTemplate(any()))
        .thenThrow(ExcerptProcessingException.class);
    assertThrows(
        ExcerptProcessingException.class,
        () -> instance.generateExcerpt(buildExcerptEvent(), requestContext(), securityContext()));
  }

  @Test
  void returnEntityId() {
    var record = new ExcerptRecord();
    record.setId(ID);
    when(recordRepository.save(any())).thenReturn(record);

    var excerptEvent = buildExcerptEvent();

    var template = new ExcerptTemplate();
    template.setTemplateType("pdf");
    template.setTemplateName("template-en");
    when(localizedExcerptTemplateProvider.getLocalizedTemplate(excerptEvent)).thenReturn(template);

    var entityId = instance.generateExcerpt(excerptEvent, requestContext(), securityContext());

    verify(recordRepository).save(any());
    verify(kafkaHelper).send(record, "template-en", new HashMap<>(), "pdf");
    assertThat(entityId.getExcerptIdentifier()).isEqualTo(ID);
  }

  @Test
  void exceptionIfHeadersAbsent() {

    var expectedMessage =
        "Mandatory header(s) missed: [X-Digital-Signature, X-Digital-Signature-Derived]";

    String actualMessage = null;
    try {
      instance.generateExcerpt(buildExcerptEvent(), requestContext(), new SecurityContext());
    } catch (MandatoryHeaderMissingException e) {
      actualMessage = e.getMessage();
    }
    assertEquals(expectedMessage, actualMessage);
  }

  @Test
  void expectDigitalSignaturesNotProcessedIfDisabled() {
    instance =
        new ExcerptGenerationService(
            recordRepository,
            localizedExcerptTemplateProvider,
            kafkaHelper,
            jwtHelper,
            digitalSignatureService,
            false);
    var record = new ExcerptRecord();
    record.setId(ID);
    when(recordRepository.save(any())).thenReturn(record);

    var mockExcerptEvent = buildExcerptEvent();
    var template = new ExcerptTemplate();
    template.setTemplateType("pdf");
    when(localizedExcerptTemplateProvider.getLocalizedTemplate(mockExcerptEvent))
        .thenReturn(template);

    instance.generateExcerpt(mockExcerptEvent, requestContext(), securityContext());

    verifyNoInteractions(digitalSignatureService);
  }

  private ExcerptEventDto buildExcerptEvent() {
    return new ExcerptEventDto("test_type", new HashMap<>(), false, "en");
  }

  private SecurityContext securityContext() {
    var context = new SecurityContext();
    context.setAccessToken("stub");
    context.setDigitalSignature("digital_signature");
    context.setDigitalSignatureDerived("digital_signature_derived");
    return context;
  }

  private RequestContext requestContext() {
    var context = new RequestContext();
    context.setSourceSystem("source_system");
    context.setSourceApplication("source_application");
    context.setSourceBusinessActivity("business_activity");
    context.setSourceBusinessProcess("business_process");
    return context;
  }
}
