/*
 * Copyright 2025 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.excerpt.pdf.worker;

import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.pdf.service.PdfWorkerExcerptService;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.taskworker.config.TaskExecutorProperties;
import io.micrometer.observation.ObservationRegistry;
import org.camunda.bpm.client.task.ExternalTask;
import org.camunda.bpm.client.task.ExternalTaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PdfGenerationWorker tests")
class PdfGenerationWorkerTest {

  @Mock
  PdfWorkerExcerptService pdfWorkerExcerptService;
  @Mock
  ApplicationContextService applicationContextService;
  @Mock
  ObservationRegistry observationRegistry;
  @Spy
  TaskExecutorProperties properties = new TaskExecutorProperties();

  @Mock
  ExternalTask externalTask;
  @Mock
  ExternalTaskService externalTaskService;

  @InjectMocks
  private PdfGenerationWorker pdfGenerationWorker;

  @Test
  @DisplayName("Should delegate the file generation to excerpt service")
  void shouldDelegateFileGenerationToExcerptService() {
    // given
    var expectedFileId = UUID.randomUUID().toString();
    var fileTemplateName = "fileTemplateName";
    var fileData = Map.of("fileData", (Object) "some data");

    when(externalTask.getVariable("fileTemplate")).thenReturn(fileTemplateName);
    when(externalTask.getVariable("fileData")).thenReturn(fileData);
    when(externalTask.getVariable("fileLanguage")).thenReturn(null);
    when(externalTask.getVariable("rootProcessInstanceId")).thenReturn("rootApplicationId");

    var expectedEventDto = ExcerptWorkerEventDto.builder().excerptType(fileTemplateName).excerptInputData(fileData).build();
    when(pdfWorkerExcerptService.generateFile(expectedEventDto, "rootApplicationId")).thenReturn(expectedFileId);

    // when
    var result = pdfGenerationWorker.executeExternalTask(externalTask, externalTaskService);

    // then
    assertThat(result).hasSize(1)
        .containsEntry("fileId", expectedFileId);

    verify(pdfWorkerExcerptService).generateFile(expectedEventDto, "rootApplicationId");
  }

  @Test
  @DisplayName("Should delegate the file generation to excerpt service with language")
  void shouldDelegateFileGenerationToExcerptServiceWithLanguage() {
    // given
    var expectedFileId = UUID.randomUUID().toString();
    var fileTemplateName = "fileTemplateName";
    var fileData = Map.of("fileData", (Object) "some data");
    var expectedTemplateNameWithLanguage = "fileTemplateName-ua";

    when(externalTask.getVariable("fileTemplate")).thenReturn(fileTemplateName);
    when(externalTask.getVariable("fileData")).thenReturn(fileData);
    when(externalTask.getVariable("fileLanguage")).thenReturn("ua");
    when(externalTask.getVariable("rootProcessInstanceId")).thenReturn("rootApplicationId");

    var expectedEventDto = ExcerptWorkerEventDto.builder().excerptType(expectedTemplateNameWithLanguage).excerptInputData(fileData).build();
    when(pdfWorkerExcerptService.generateFile(expectedEventDto, "rootApplicationId")).thenReturn(expectedFileId);

    // when
    var result = pdfGenerationWorker.executeExternalTask(externalTask, externalTaskService);

    // then
    assertThat(result).hasSize(1)
            .containsEntry("fileId", expectedFileId);

    verify(pdfWorkerExcerptService).generateFile(expectedEventDto, "rootApplicationId");
  }
}
