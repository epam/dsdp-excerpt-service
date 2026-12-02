/*
 * Copyright 2022 EPAM Systems.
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

package com.epam.digital.data.platform.excerpt.docx.service;

import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepositoryFacade;
import com.epam.digital.data.platform.excerpt.core.service.WorkerStorageService;
import com.epam.digital.data.platform.excerpt.docx.util.ZipUtil;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DocxWorkerExcerptService {
  
  private final Logger log = LoggerFactory.getLogger(DocxWorkerExcerptService.class);

  private final ExcerptRecordRepositoryFacade recordFacade;
  private final DocxWorkerTemplateService docxWorkerTemplateService;
  private final WorkerStorageService workerStorageService;
  private final DocxWorkerRenderer docxWorkerRenderer;
  private final ZipUtil zipUtil;


  public DocxWorkerExcerptService(
      ExcerptRecordRepositoryFacade recordFacade,
      DocxWorkerTemplateService docxWorkerTemplateService,
      WorkerStorageService workerStorageService,
      DocxWorkerRenderer docxWorkerRenderer,
      ZipUtil zipUtil) {
    this.recordFacade = recordFacade;
    this.docxWorkerTemplateService = docxWorkerTemplateService;
    this.workerStorageService = workerStorageService;
    this.docxWorkerRenderer = docxWorkerRenderer;
    this.zipUtil = zipUtil;
  }

  public void generateExcerpt(ExcerptWorkerEventDto event) {
    try {
      log.info("Generating excerpt for record {}", event.getRecordId());
      Map<String, byte[]> files = docxWorkerTemplateService.getFiles(event.getExcerptType());

      log.info("Rendering template");
      var templateStr = docxWorkerTemplateService.getTemplate(files);
      var renderedTemplate = docxWorkerRenderer.render(event.getExcerptType(), templateStr,
          event.getExcerptInputData());

      files.put(docxWorkerTemplateService.getTemplatePath(), renderedTemplate.getBytes(StandardCharsets.UTF_8));

      log.info("Archiving files in a zip archive");
      byte[] zipFile = zipUtil.packInZip(files);

      workerStorageService.storeFile(event.getRecordId(), zipFile);
      log.info("Excerpt generated for record {}", event.getRecordId());
    } catch (ExcerptProcessingException e) {
      log.error("Can not generate excerpt. Status: {}. Details: {}", e.getStatus(), e.getMessage(), e);
      recordFacade.updateRecord(event.getRecordId(), e);
    }
  }
}
