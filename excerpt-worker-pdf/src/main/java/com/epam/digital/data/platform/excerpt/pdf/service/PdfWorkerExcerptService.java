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

package com.epam.digital.data.platform.excerpt.pdf.service;

import com.epam.digital.data.platform.dgtldcmnt.client.DigitalDocumentServiceV1AlphaRestClient;
import com.epam.digital.data.platform.dgtldcmnt.multipart.ByteArrayMultipartFile;
import com.epam.digital.data.platform.dso.api.dto.SignFileRequestDto;
import com.epam.digital.data.platform.dso.api.dto.SignFileResponseDto;
import com.epam.digital.data.platform.dso.client.DigitalSignatureFileClient;
import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepository;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptTemplateRepository;
import com.epam.digital.data.platform.excerpt.core.util.Header;
import com.epam.digital.data.platform.excerpt.dao.ExcerptRecord;
import com.epam.digital.data.platform.integration.ceph.model.CephObject;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import com.epam.digital.data.platform.starter.security.csrf.CsrfUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.COMPLETED;
import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.FAILED;

@Slf4j
@Service
@RequiredArgsConstructor
public class PdfWorkerExcerptService {

  public static final String GENERATED_PDF_FILE_NAME = "generated-pdf.pdf";
  static final String EXCERPT_CONTENT_TYPE = "application/octet-stream";

  private final ExcerptTemplateRepository excerptTemplateRepository;
  private final ExcerptRecordRepository excerptRecordRepository;
  private final PdfWorkerHtmlRenderer pdfWorkerHtmlRenderer;
  private final PdfRenderer pdfRenderer;
  private final CephService excerptCephService;
  private final Optional<DigitalSignatureFileClient> digitalSignatureFileClient;
  private final DigitalDocumentServiceV1AlphaRestClient digitalDocumentServiceV1AlphaRestClient;
  private final IdmService idmService;
  @Value("${data-platform.signature.enabled}")
  private final boolean isDigitalSignatureEnabled;
  @Value("${file-excerpt-ceph.bucket}")
  private final String bucket;
  @Value("${CSRF_SECRET}")
  private final String csrfSecret;

  public void generateExcerpt(ExcerptWorkerEventDto event) {
    try {
      var pdf = generatePdf(event);

      savePdf(event, pdf);
      log.info("Excerpt generated for record {}", event.getRecordId());
    } catch (ExcerptProcessingException e) {
      log.error("Can not generate excerpt", e);

      var excerptRecord = getRecordById(event.getRecordId());
      excerptRecord.setStatus(e.getStatus());
      excerptRecord.setStatusDetails(e.getMessage());

      excerptRecord.setUpdatedAt(LocalDateTime.now());
      excerptRecordRepository.save(excerptRecord);
    }
  }

  public String generateFile(ExcerptWorkerEventDto event, String rootApplicationId) {
    var pdf = generatePdf(event);

    var fileId = savePdfToDigitalDocumentService(pdf, rootApplicationId);
    log.info("File generated with id {}", fileId);
    return fileId;
  }

  private byte[] generatePdf(ExcerptWorkerEventDto event) {
    log.debug("Generating excerpt {}", event.getRecordId());
    var excerptTemplate = excerptTemplateRepository
        .findFirstByTemplateName(event.getExcerptType())
        .orElseThrow(() -> new ExcerptProcessingException(FAILED, "Excerpt template not found"));

    log.debug("Generating HTML for excerpt {}", event.getRecordId());
    var html = pdfWorkerHtmlRenderer.render(excerptTemplate, event.getExcerptInputData());

    log.debug("Generating PDF for excerpt {}", event.getRecordId());
    return pdfRenderer.render(html);
  }

  private void savePdf(ExcerptWorkerEventDto event, byte[] bytes) {
    var cephKey = UUID.randomUUID().toString();

    saveFileToCeph(cephKey, bytes);

    var shouldSign = event.isRequiresSystemSignature() && isDigitalSignatureEnabled;
    String checksum = shouldSign ? signFileAndGetChecksum(cephKey) : DigestUtils.sha256Hex(bytes);

    updateExcerpt(event.getRecordId(), cephKey, checksum);
  }

  private String savePdfToDigitalDocumentService(byte[] bytes, String rootApplicationId) {
    var file = ByteArrayMultipartFile.builder()
        .contentType(MediaType.APPLICATION_PDF_VALUE)
        .bytes(bytes)
        .originalFilename(GENERATED_PDF_FILE_NAME)
        .build();

    String requestXsrfToken = CsrfUtil.generateCsrf(csrfSecret);
    var headers = new java.util.HashMap<String, String>();
    headers.put(Header.X_XSRF_TOKEN.getHeaderName(), requestXsrfToken);
    headers.put(HttpHeaders.COOKIE, String.format("%s=%s", "XSRF-TOKEN", requestXsrfToken));
    headers.put(Header.X_ACCESS_TOKEN.getHeaderName(), idmService.getClientAccessToken());

    return digitalDocumentServiceV1AlphaRestClient.upload(
        file, GENERATED_PDF_FILE_NAME, headers, rootApplicationId).getId();
  }

  private void saveFileToCeph(String cephKey, byte[] bytes) {
    log.debug("Storing Excerpt to Ceph. Key: {}", cephKey);
    try {
      excerptCephService.put(
          bucket, cephKey, EXCERPT_CONTENT_TYPE, Collections.emptyMap(), bytes);
    } catch (RuntimeException e) {
      throw new ExcerptProcessingException(FAILED, "Failed saving file to ceph", e);
    }
  }

  private String signFileAndGetChecksum(String cephKey) {
    log.debug("Signing Excerpt. Key: {}", cephKey);
    SignFileResponseDto signExcerptResponse;
    try {
      signExcerptResponse = digitalSignatureFileClient.get().sign(null, new SignFileRequestDto(cephKey));
    } catch (RuntimeException e) {
      throw new ExcerptProcessingException(FAILED, "Excerpt signing failed. Key: " + cephKey, e);
    }

    if (signExcerptResponse.isSigned()) {
      return getSignedChecksum(cephKey);
    } else {
      throw new ExcerptProcessingException(FAILED, "Excerpt signing failed. Key: " + cephKey);
    }
  }

  private String getSignedChecksum(String cephKey) {
    Optional<CephObject> cephObject;
    try {
      cephObject = excerptCephService.get(bucket, cephKey);
    } catch (RuntimeException e) {
      throw new ExcerptProcessingException(FAILED,
          "Failed retrieving ceph object by key: " + cephKey, e);
    }

    var signedExcerptContentStream =
        cephObject
            .orElseThrow(
                () ->
                    new ExcerptProcessingException(
                        FAILED, "Signed excerpt was not found in ceph. Key: " + cephKey))
            .getContent();

    try {
      return DigestUtils.sha256Hex(signedExcerptContentStream);
    } catch (IOException e) {
      throw new ExcerptProcessingException(FAILED, "Failed reading excerpt content from stream", e);
    }
  }

  private void updateExcerpt(UUID recordId, String cephKey, String checksum) {
    log.debug("Updating excerpt record. RecordId: {}. CephKey: {}. Checksum: {}",
        recordId, cephKey, checksum);
    var excerptRecord = getRecordById(recordId);
    excerptRecord.setStatus(COMPLETED);
    excerptRecord.setExcerptKey(cephKey);
    excerptRecord.setChecksum(checksum);

    excerptRecord.setUpdatedAt(LocalDateTime.now());
    excerptRecordRepository.save(excerptRecord);
    log.debug("Excerpt record updated");
  }

  private ExcerptRecord getRecordById(UUID id) {
    return excerptRecordRepository.findById(id).
        orElseThrow(() -> new ExcerptProcessingException(FAILED, "Record not found. Id: " + id));
  }
}
