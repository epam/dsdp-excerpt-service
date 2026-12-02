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

package com.epam.digital.data.platform.excerpt.csv.service;

import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepositoryFacade;
import com.epam.digital.data.platform.excerpt.core.service.WorkerStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CsvWorkerExcerptService {

  private final Logger log = LoggerFactory.getLogger(CsvWorkerExcerptService.class);
  private final ExcerptRecordRepositoryFacade recordFacade;
  private final CsvWorkerTemplateService csvWorkerTemplateService;
  private final CsvWorkerConverter csvWorkerConverter;
  private final WorkerStorageService workerStorageService;

  public CsvWorkerExcerptService(
      ExcerptRecordRepositoryFacade recordFacade,
      CsvWorkerTemplateService csvWorkerTemplateService,
      CsvWorkerConverter csvWorkerConverter,
      WorkerStorageService workerStorageService) {
    this.recordFacade = recordFacade;
    this.csvWorkerTemplateService = csvWorkerTemplateService;
    this.csvWorkerConverter = csvWorkerConverter;
    this.workerStorageService = workerStorageService;
  }

  public void generateExcerpt(ExcerptWorkerEventDto event) {
    try {
      log.info("Converting data to csv format for excerpt {}", event.getRecordId());
      var template = csvWorkerTemplateService.getTemplate(event.getExcerptType());
      var file = csvWorkerConverter.convert(event.getExcerptInputData(), template);
      workerStorageService.storeFile(event.getRecordId(), file);
      log.info("Excerpt generated for record {}", event.getRecordId());
    } catch (ExcerptProcessingException e) {
      log.error("Can not generate excerpt. Status: {}. Details: {}", e.getStatus(), e.getMessage(), e);
      recordFacade.updateRecord(event.getRecordId(), e);
    }
  }
}
