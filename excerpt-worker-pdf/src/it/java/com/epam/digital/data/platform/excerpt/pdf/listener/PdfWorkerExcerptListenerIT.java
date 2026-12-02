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

import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.util.Header;
import com.epam.digital.data.platform.excerpt.dao.ExcerptRecord;
import com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus;
import com.epam.digital.data.platform.excerpt.model.Request;
import com.epam.digital.data.platform.excerpt.pdf.BaseIT;
import com.epam.digital.data.platform.excerpt.pdf.TestUtils;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class PdfWorkerExcerptListenerIT extends BaseIT {

  @Autowired
  PdfWorkerExcerptListener pdfWorkerExcerptListener;
  @MockitoBean(name = "excerptCephService")
  CephService excerptCephService;
  JsonMapper jsonMapper = JsonMapper.builder().build();

  @BeforeAll
  static void beforeAll() {
    MDC.put(Header.TRACE_ID.getHeaderName(), "trace");
  }

  @Test
  void shouldCreateExcerpt() throws IOException {
    // given
    var template = TestUtils.readClassPathResource("/template.ftl");
    saveExcerptTemplateToDatabase("template", template);

    var requestJson = TestUtils.readClassPathResource("/json/request.json");
    var excerptWorkerEventDto = jsonMapper.readValue(requestJson, ExcerptWorkerEventDto.class);
    var excerptRecord = saveExcerptRecordToDatabase(excerptWorkerEventDto);

    excerptWorkerEventDto.setRecordId(excerptRecord.getId());

    // when
    pdfWorkerExcerptListener.generate(new Request<>(excerptWorkerEventDto));

    // then
    var captor = ArgumentCaptor.forClass(byte[].class);
    verify(excerptCephService).put(any(), any(), any(), any(), captor.capture());

    PDFTextStripper pdfTextStripper = new PDFTextStripper();
    var expectedPdf = pdfTextStripper.getText(PDDocument.load(new File("src/it/resources/expected.pdf")));
    var resultPdf = pdfTextStripper.getText(PDDocument.load(captor.getValue()));

    var status = excerptRecordRepository.findById(excerptWorkerEventDto.getRecordId()).get().getStatus();

    assertThat(resultPdf).isEqualTo(expectedPdf);
    assertThat(status).isEqualTo(ExcerptProcessingStatus.COMPLETED);
  }

  @Test
  void failWhenTemplateNotFoundInDatabase() throws IOException {
    // given
    var requestJson = TestUtils.readClassPathResource("/json/request.json");
    var excerptWorkerEventDto = jsonMapper.readValue(requestJson, ExcerptWorkerEventDto.class);
    var excerptRecord = saveExcerptRecordToDatabase(excerptWorkerEventDto);

    excerptWorkerEventDto.setRecordId(excerptRecord.getId());

    // when
    pdfWorkerExcerptListener.generate(new Request<>(excerptWorkerEventDto));

    // then
    verify(excerptCephService, times(0)).put(any(), any(), any(), any(), any());

    ExcerptRecord resultRecord = excerptRecordRepository.findById(excerptWorkerEventDto.getRecordId()).get();

    assertThat(resultRecord.getStatus()).isEqualTo(ExcerptProcessingStatus.FAILED);
    assertThat(resultRecord.getStatusDetails()).isEqualTo("Excerpt template not found");
  }

  @Test
  void failWhenTemplateHasWrongFormat() throws IOException {
    // given
    var template = TestUtils.readClassPathResource("/template.ftl");
    template = template.replace("<head>", "<ABC>");
    saveExcerptTemplateToDatabase("template", template);

    var requestJson = TestUtils.readClassPathResource("/json/request.json");
    var excerptWorkerEventDto = jsonMapper.readValue(requestJson, ExcerptWorkerEventDto.class);
    var excerptRecord = saveExcerptRecordToDatabase(excerptWorkerEventDto);

    excerptWorkerEventDto.setRecordId(excerptRecord.getId());

    // when
    pdfWorkerExcerptListener.generate(new Request<>(excerptWorkerEventDto));

    // then
    verify(excerptCephService, times(0)).put(any(), any(), any(), any(), any());

    ExcerptRecord resultRecord = excerptRecordRepository.findById(excerptWorkerEventDto.getRecordId()).get();

    assertThat(resultRecord.getStatus()).isEqualTo(ExcerptProcessingStatus.FAILED);
    assertThat(resultRecord.getStatusDetails()).isEqualTo("HTML to PDF conversion fails");
  }
}
