/*
 * Copyright 2026 EPAM Systems.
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

import com.epam.digital.data.platform.dso.api.dto.VerificationRequestDto;
import com.epam.digital.data.platform.dso.api.dto.VerificationResponseDto;
import com.epam.digital.data.platform.dso.client.DigitalSealClient;
import com.epam.digital.data.platform.dso.client.exception.BadRequestException;
import com.epam.digital.data.platform.dso.client.exception.InternalServerErrorException;
import com.epam.digital.data.platform.dso.client.exception.InvalidSignatureException;
import com.epam.digital.data.platform.excerpt.exception.DigitalSignatureNotFoundException;
import com.epam.digital.data.platform.excerpt.exception.KepServiceBadRequestException;
import com.epam.digital.data.platform.excerpt.exception.KepServiceInternalServerErrorException;
import com.epam.digital.data.platform.excerpt.model.ExcerptEventDto;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.dto.FormDataDto;
import com.epam.digital.data.platform.storage.form.dto.FormDataInputWrapperDto;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import java.util.LinkedHashMap;

import com.epam.digital.data.platform.storage.s3.service.CephFormDataStorageService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * DSO-based implementation of {@link DigitalSignatureService}.
 * Verifies digital signatures using digital-signature-ops component.
 */
@RequiredArgsConstructor
public class DsoDigitalSignatureService implements DigitalSignatureService {

  private final Logger log = LoggerFactory.getLogger(DsoDigitalSignatureService.class);

  private final ApplicationContextService applicationContextService;
  private final CephFormDataStorageService datafactoryExcerptDataStorageService;
  private final DigitalSealClient digitalSealClient;
  private final JsonMapper jsonMapper;

  @Override
  public void checkSignature(ExcerptEventDto data, String key, String processInstanceId, String accessToken) {
    String dataStr;
    try {
      dataStr = jsonMapper.writeValueAsString(data);
    } catch (JacksonException e) {
      throw new RuntimeException(e);
    }

    var formDataDto = readFormData(key, processInstanceId);

    verify(formDataDto.getSignature(), dataStr, accessToken);
  }

  @Override
  public FormDataDto saveSignature(String key, String processInstanceId, String accessToken) {
    var value = readFormData(key, processInstanceId);

    datafactoryExcerptDataStorageService.putFormData(
        FormDataInputWrapperDto.builder()
            .key(key)
            .formData(value)
            .build());

    return value;
  }

  private FormDataDto readFormData(String key, String processInstanceId) {
    var stepData = applicationContextService.steps()
        .<ApplicationStepInfo>get(processInstanceId, key)
        .orElseThrow(() -> new DigitalSignatureNotFoundException(
            String.format("Signature not found. processInstanceId: %s, key: %s",
                processInstanceId, key)));

    var form = stepData.form();
    if (form == null || form.getData() == null) {
      throw new DigitalSignatureNotFoundException(
          String.format("Form data is empty. processInstanceId: %s, key: %s",
              processInstanceId, key));
    }

    var data = form.getData();
    var signature = (String) data.get("signature");
    if (signature == null) {
      throw new DigitalSignatureNotFoundException(
          String.format("Signature value is empty. processInstanceId: %s, key: %s",
              processInstanceId, key));
    }

    return FormDataDto.builder()
        .signature(signature)
        .data(new LinkedHashMap<>(data))
        .build();
  }

  private void verify(String signature, String data, String accessToken) {
    try {
      VerificationResponseDto responseDto = digitalSealClient.verify(
          accessToken, new VerificationRequestDto(signature, data));

      if (!responseDto.isValid()) {
        throw new InvalidSignatureException(responseDto.getError().getMessage());
      }
    } catch (BadRequestException e) {
      throw new KepServiceBadRequestException(e.getMessage());
    } catch (InternalServerErrorException e) {
      throw new KepServiceInternalServerErrorException(e.getMessage());
    }
  }
}

