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

package com.epam.digital.data.platform.excerpt.pdf.service;

import com.epam.digital.data.platform.dgtldcmnt.client.DigitalDocumentServiceV1AlphaRestClient;
import com.epam.digital.data.platform.dgtldcmnt.dto.DownloadDigitalDocumentDto;
import com.epam.digital.data.platform.dgtldcmnt.multipart.ByteArrayMultipartFile;
import com.epam.digital.data.platform.dso.api.dto.SignFileResponseDto;
import com.epam.digital.data.platform.dso.client.DigitalSignatureFileClient;
import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepository;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptTemplateRepository;
import com.epam.digital.data.platform.excerpt.core.util.Header;
import com.epam.digital.data.platform.excerpt.dao.ExcerptRecord;
import com.epam.digital.data.platform.excerpt.dao.ExcerptTemplate;
import com.epam.digital.data.platform.integration.ceph.model.CephObject;
import com.epam.digital.data.platform.integration.ceph.model.CephObjectMetadata;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.COMPLETED;
import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.FAILED;
import static com.epam.digital.data.platform.excerpt.pdf.service.PdfWorkerExcerptService.EXCERPT_CONTENT_TYPE;
import static com.epam.digital.data.platform.excerpt.pdf.service.PdfWorkerExcerptService.GENERATED_PDF_FILE_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.refEq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfWorkerExcerptServiceTest {

  private static final String BUCKET = "bucket";
  private static final String CSRF_SECRET = "csrf-secret";
  private static final UUID EXCERPT_ID = UUID.randomUUID();
  private static final String TEMPLATE_NAME = "excerptName";
  private static final Map<String, Object> EXCERPT_DATA = Map.of("field", "data");
  private static final byte[] RENDERED_PDF_BYTES = {1, 2, 3};
  private static final byte[] SIGNED_OBJ_BYTES = {1, 2, 3, 4};

  private static final String SYSTEM_USER_TOKEN = "systemUserToken";

  PdfWorkerExcerptService pdfWorkerExcerptService;

  @Mock
  ExcerptTemplateRepository templateRepository;
  @Mock
  ExcerptRecordRepository recordRepository;
  @Mock
  PdfWorkerHtmlRenderer pdfWorkerHtmlRenderer;
  @Mock
  PdfRenderer pdfRenderer;
  @Mock
  CephService datafactoryCephService;
  @Mock
  DigitalSignatureFileClient digitalSignatureFileClient;
  @Mock
  DigitalDocumentServiceV1AlphaRestClient digitalDocumentServiceV1AlphaRestClient;
  @Mock
  IdmService idmService;
  @Captor
  ArgumentCaptor<ExcerptRecord> excerptRecordCaptor;
  @Captor
  ArgumentCaptor<Map<String, String>> httpHeadersArgumentCaptor;

  @BeforeEach
  void init() {
    pdfWorkerExcerptService =
        new PdfWorkerExcerptService(
            templateRepository,
            recordRepository,
            pdfWorkerHtmlRenderer,
            pdfRenderer,
            datafactoryCephService,
            Optional.of(digitalSignatureFileClient),
            digitalDocumentServiceV1AlphaRestClient,
            idmService,
            true,
            BUCKET,
            CSRF_SECRET);
  }

  @Test
  void saveOnGenerationWithoutSignature() {
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));

    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(false));

    // then
    assertThat(mockExcerptRecord.getStatus()).isEqualTo(COMPLETED);
    assertThat(mockExcerptRecord.getStatusDetails()).isNull();
    assertThat(UUID.fromString(mockExcerptRecord.getExcerptKey())).isNotNull();
    assertThat(mockExcerptRecord.getChecksum())
        .isEqualTo(DigestUtils.sha256Hex(RENDERED_PDF_BYTES));
    assertThat(mockExcerptRecord.getUpdatedAt()).isNotNull();
  }

  @Test
  void saveOnGenerationWithSignature() {
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));
    when(digitalSignatureFileClient.sign(any(), any()))
        .thenReturn(new SignFileResponseDto(true));
    when(datafactoryCephService.get(eq(BUCKET), anyString()))
        .thenReturn(Optional.of(CephObject.builder()
            .content(new ByteArrayInputStream(SIGNED_OBJ_BYTES))
            .metadata(CephObjectMetadata.builder().build())
            .build()));

    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(true));

    // then
    assertThat(mockExcerptRecord.getStatus()).isEqualTo(COMPLETED);
    assertThat(mockExcerptRecord.getStatusDetails()).isNull();
    assertThat(UUID.fromString(mockExcerptRecord.getExcerptKey())).isNotNull();
    assertThat(mockExcerptRecord.getChecksum())
        .isEqualTo(DigestUtils.sha256Hex(SIGNED_OBJ_BYTES));
    assertThat(mockExcerptRecord.getUpdatedAt()).isNotNull();
  }

  @Test
  void saveOnGenerationWithDisabledDigSignProcessing() {
    pdfWorkerExcerptService =
        new PdfWorkerExcerptService(
            templateRepository,
            recordRepository,
            pdfWorkerHtmlRenderer,
            pdfRenderer,
            datafactoryCephService,
            Optional.of(digitalSignatureFileClient),
            digitalDocumentServiceV1AlphaRestClient,
            idmService,
            false,
            BUCKET,
            CSRF_SECRET);
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));

    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(true));

    // then
    verify(digitalSignatureFileClient, never()).sign(any(), any());
    verify(datafactoryCephService, never()).get(any(), any());
  }

  @Test
  void verifyGenerateExcerpt() {
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));

    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(false));

    var actualContentCapture = ArgumentCaptor.forClass(byte[].class);
    // then
    verify(datafactoryCephService)
        .put(
            eq(BUCKET),
            anyString(),
            eq(EXCERPT_CONTENT_TYPE),
            eq(Collections.emptyMap()),
            actualContentCapture.capture());
    assertThat(actualContentCapture.getValue()).isEqualTo(RENDERED_PDF_BYTES);
    verify(pdfWorkerHtmlRenderer).render(any(), any());
    verify(pdfRenderer).render(any());
    verify(recordRepository).save(any());
  }

  @Test
  void writeErrorToDatabaseWhenPutContentToCephThrowsException() {
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));

    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);

    doThrow(new RuntimeException("message"))
        .when(datafactoryCephService)
        .put(any(), any(), any(), any(), any());

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(false));

    // then
    verify(recordRepository).save(excerptRecordCaptor.capture());
    var res = excerptRecordCaptor.getValue();
    assertThat(res.getStatus()).isEqualTo(FAILED);
    assertThat(res.getStatusDetails()).isEqualTo("Failed saving file to ceph");
    assertThat(mockExcerptRecord.getUpdatedAt()).isNotNull();
  }

  @Test
  void writeErrorToDatabaseWhenTemplateNotFound() {
    // given
    var mockExcerptRecord = new ExcerptRecord();

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME)).thenReturn(Optional.empty());
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(false));

    // then
    verify(recordRepository).save(excerptRecordCaptor.capture());
    var res = excerptRecordCaptor.getValue();
    assertThat(res.getStatus()).isEqualTo(FAILED);
    assertThat(res.getStatusDetails()).isEqualTo("Excerpt template not found");
    assertThat(mockExcerptRecord.getUpdatedAt()).isNotNull();
  }

  @Test
  void shouldWriteErrorToDatabaseWhenRecordNotFound() {
    // given
    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME)).thenReturn(Optional.empty());
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.empty());

    ExcerptWorkerEventDto input = mockEventDto(false);

    // when-then
    var exception = assertThrows(ExcerptProcessingException.class,
        () -> pdfWorkerExcerptService.generateExcerpt(input));

    assertThat(exception.getStatus()).isEqualTo(FAILED);
    assertThat(exception.getMessage()).isEqualTo("Record not found. Id: " + EXCERPT_ID);
  }

  @Test
  void writeErrorToDatabaseIfExcerptSigningFailure() {
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));
    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));
    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);

    when(digitalSignatureFileClient.sign(any(), any()))
        .thenReturn(new SignFileResponseDto(false));

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(true));

    // then
    verify(recordRepository).save(excerptRecordCaptor.capture());
    var res = excerptRecordCaptor.getValue();
    assertThat(res.getStatus()).isEqualTo(FAILED);
    assertThat(res.getStatusDetails()).startsWith("Excerpt signing failed");
    assertThat(mockExcerptRecord.getUpdatedAt()).isNotNull();
  }

  @Test
  void writeErrorToDatabaseIfSignedContentNotFoundInCeph() {
    // given
    var mockExcerptRecord = new ExcerptRecord();
    when(recordRepository.findById(EXCERPT_ID)).thenReturn(Optional.of(mockExcerptRecord));
    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));
    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);
    when(digitalSignatureFileClient.sign(any(), any()))
        .thenReturn(new SignFileResponseDto(true));

    when(datafactoryCephService.get(eq(BUCKET), anyString()))
        .thenReturn(Optional.empty());

    // when
    pdfWorkerExcerptService.generateExcerpt(mockEventDto(true));

    // then
    verify(recordRepository).save(excerptRecordCaptor.capture());
    var res = excerptRecordCaptor.getValue();
    assertThat(res.getStatus()).isEqualTo(FAILED);
    assertThat(res.getStatusDetails()).startsWith("Signed excerpt was not found in ceph");
    assertThat(mockExcerptRecord.getUpdatedAt()).isNotNull();
  }

  @Test
  @DisplayName("Should generate pdf and send it to digital-document-service with system user token")
  void shouldGenerateDigitalDocumentServiceWithSystemUserToken() {
    // given
    var expectedDocumentId = UUID.randomUUID().toString();
    var downloadDigDocDto = DownloadDigitalDocumentDto.builder().id(expectedDocumentId).build();

    when(templateRepository.findFirstByTemplateName(TEMPLATE_NAME))
        .thenReturn(Optional.of(mockExcerptTemplate()));
    when(pdfRenderer.render(any())).thenReturn(RENDERED_PDF_BYTES);
    when(idmService.getClientAccessToken()).thenReturn(SYSTEM_USER_TOKEN);

    var expectedMultipartFile = ByteArrayMultipartFile.builder()
        .contentType(MediaType.APPLICATION_PDF_VALUE)
        .bytes(RENDERED_PDF_BYTES)
        .originalFilename(GENERATED_PDF_FILE_NAME)
        .build();
    when(digitalDocumentServiceV1AlphaRestClient.upload(refEq(expectedMultipartFile), eq(GENERATED_PDF_FILE_NAME), any(), anyString()))
        .thenReturn(downloadDigDocDto);

    // when
    var result = pdfWorkerExcerptService.generateFile(mockEventDto(false), "rootApplicationId");

    // then
    assertThat(result).isEqualTo(expectedDocumentId);

    verify(templateRepository).findFirstByTemplateName(TEMPLATE_NAME);
    verify(pdfRenderer).render(any());
    verify(idmService).getClientAccessToken();
    verify(digitalDocumentServiceV1AlphaRestClient)
        .upload(refEq(expectedMultipartFile), eq(GENERATED_PDF_FILE_NAME), httpHeadersArgumentCaptor.capture(), eq("rootApplicationId"));

    var resultHeaders = httpHeadersArgumentCaptor.getValue();
    assertThat(resultHeaders).hasSize(3)
        .containsEntry(Header.X_ACCESS_TOKEN.getHeaderName(), SYSTEM_USER_TOKEN)
        .containsKeys(Header.X_XSRF_TOKEN.getHeaderName(), HttpHeaders.COOKIE);

    var resultCookie = resultHeaders.get(HttpHeaders.COOKIE);
    var resultXsrfToken = resultHeaders.get(Header.X_XSRF_TOKEN.getHeaderName());

    assertThat(resultCookie).isEqualTo("XSRF-TOKEN=" + resultXsrfToken);
  }

  private ExcerptWorkerEventDto mockEventDto(boolean requiresSystemSignature) {
    return new ExcerptWorkerEventDto(EXCERPT_ID, TEMPLATE_NAME, EXCERPT_DATA, requiresSystemSignature);
  }

  private ExcerptTemplate mockExcerptTemplate() {
    var excerptTemplate = new ExcerptTemplate();
    excerptTemplate.setTemplateName(TEMPLATE_NAME);
    excerptTemplate.setTemplate("My name is [=name]");
    return excerptTemplate;
  }
}

