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

package com.epam.digital.data.platform.excerpt.csv.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.service.TraceProvider;
import com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus;
import com.epam.digital.data.platform.excerpt.model.Request;
import com.epam.digital.data.platform.excerpt.csv.BaseIT;
import com.epam.digital.data.platform.excerpt.csv.TestUtils;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

class CsvWorkerExcerptListenerIT extends BaseIT {

  private static final String EXCERPT_TYPE = "test-report";
  private static final String FOLDER_PATH = "csv/" + EXCERPT_TYPE;

  private static final String REQUEST_ID = "1";

  @Value("${excerpt-templates-ceph.bucket}")
  String bucket;

  @Autowired
  CsvWorkerExcerptListener csvWorkerExcerptListener;

  @MockitoBean(name = "excerptCephService")
  CephService excerptCephService;
  @MockitoBean(name = "excerptTemplatesCephService")
  CephService excerptTemplatesCephService;
  @MockitoBean
  private TraceProvider traceProvider;

  JsonMapper jsonMapper = JsonMapper.builder().build();

  @BeforeEach
  void init(){
    when(traceProvider.getRequestId()).thenReturn(REQUEST_ID);
  }

  @Test
  void shouldCreateExcerpt() throws IOException {
    // given
    var requestJson = TestUtils.readClassPathResource("/json/request.json");
    var excerptWorkerEventDto = jsonMapper.readValue(requestJson, ExcerptWorkerEventDto.class);
    var excerptRecord = saveExcerptRecordToDatabase(excerptWorkerEventDto);

    saveExcerptTemplateToDatabase(EXCERPT_TYPE, FOLDER_PATH);
    when(excerptTemplatesCephService.getAsString(bucket, FOLDER_PATH)).thenReturn(Optional.of(""));
    excerptWorkerEventDto.setRecordId(excerptRecord.getId());

    // when
    csvWorkerExcerptListener.generate(new Request<>(excerptWorkerEventDto));

    // then
    var status = excerptRecordRepository.findById(excerptWorkerEventDto.getRecordId()).get().getStatus();

    assertThat(status).isEqualTo(ExcerptProcessingStatus.COMPLETED);
  }

  @Test
  void shouldFailWhenTemplateNotFound() throws IOException {
    // given
    when(excerptTemplatesCephService.getAsString(bucket, FOLDER_PATH)).thenReturn(Optional.empty());

    var requestJson = TestUtils.readClassPathResource("/json/request.json");
    var excerptWorkerEventDto = jsonMapper.readValue(requestJson, ExcerptWorkerEventDto.class);
    var excerptRecord = saveExcerptRecordToDatabase(excerptWorkerEventDto);

    excerptWorkerEventDto.setRecordId(excerptRecord.getId());

    // when
    csvWorkerExcerptListener.generate(new Request<>(excerptWorkerEventDto));

    // then
    var result = excerptRecordRepository.findById(excerptWorkerEventDto.getRecordId()).get();

    assertThat(result.getStatus()).isEqualTo(ExcerptProcessingStatus.FAILED);
    assertThat(result.getStatusDetails()).isEqualTo("Excerpt template 'test-report' not found");
  }

  @Test
  void shouldSaveErrorDescriptionToDatabaseWhenGenerationFail() throws IOException {
    // given
    var requestJson = TestUtils.readClassPathResource("/json/request.json");
    var excerptWorkerEventDto = jsonMapper.readValue(requestJson, ExcerptWorkerEventDto.class);
    var excerptRecord = saveExcerptRecordToDatabase(excerptWorkerEventDto);

    excerptWorkerEventDto.setRecordId(excerptRecord.getId());
    excerptWorkerEventDto.getExcerptInputData().put("request2", List.of());

    saveExcerptTemplateToDatabase(EXCERPT_TYPE, FOLDER_PATH);
    when(excerptTemplatesCephService.getAsString(bucket, FOLDER_PATH)).thenReturn(Optional.of(""));

    // when
    csvWorkerExcerptListener.generate(new Request<>(excerptWorkerEventDto));

    // then
    var record = excerptRecordRepository.findById(excerptWorkerEventDto.getRecordId()).get();

    assertThat(record.getStatus()).isEqualTo(ExcerptProcessingStatus.FAILED);
    assertThat(record.getStatusDetails()).isEqualTo("Input contains more than one object");
  }
}
