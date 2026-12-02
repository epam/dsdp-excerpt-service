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
import com.epam.digital.data.platform.taskworker.handler.AbstractExternalTaskHandler;
import io.micrometer.common.util.StringUtils;
import io.micrometer.observation.ObservationRegistry;
import org.camunda.bpm.client.spring.annotation.ExternalTaskSubscription;
import org.camunda.bpm.client.task.ExternalTask;
import org.camunda.bpm.client.task.ExternalTaskService;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Component
@ExternalTaskSubscription("file-generation-topic")
public class PdfGenerationWorker extends AbstractExternalTaskHandler {

  private static final String TEMPLATE_NAME_VARIABLE = "fileTemplate";
  private static final String FILE_DATA_VARIABLE = "fileData";
  private static final String FILE_ID_VARIABLE = "fileId";
  private static final String FILE_LANGUAGE_VARIABLE = "fileLanguage";

  private final PdfWorkerExcerptService pdfWorkerExcerptService;

  protected PdfGenerationWorker(
      ApplicationContextService applicationContextService,
      ObservationRegistry observationRegistry,
      PdfWorkerExcerptService pdfWorkerExcerptService) {
    super(applicationContextService, observationRegistry);
    this.pdfWorkerExcerptService = pdfWorkerExcerptService;
  }

  @Override
  protected Map<String, Object> executeExternalTask(
      @NonNull ExternalTask externalTask, @NonNull ExternalTaskService externalTaskService) {
    Optional<String> fileLanguage = resolveVariable(externalTask, FILE_LANGUAGE_VARIABLE);
    String templateName = resolveRequiredVariable(externalTask, TEMPLATE_NAME_VARIABLE);

    String localizedTemplateName = fileLanguage
        .filter(StringUtils::isNotBlank)
        .map(lang -> String.format("%s-%s", templateName, lang))
        .orElse(templateName);

    Map<String, Object> data = resolveRequiredVariable(externalTask, FILE_DATA_VARIABLE);

    var eventDto = ExcerptWorkerEventDto.builder()
        .excerptInputData(data)
        .excerptType(localizedTemplateName)
        .build();

    var fileId = pdfWorkerExcerptService.generateFile(eventDto, getProcessInstanceId(externalTask));

    return Map.of(FILE_ID_VARIABLE, fileId);
  }

  private static String getProcessInstanceId(ExternalTask externalTask) {
    String rootProcessInstanceId = externalTask.getVariable("rootProcessInstanceId");
    return Objects.requireNonNullElse(rootProcessInstanceId, externalTask.getProcessInstanceId());
  }
}
