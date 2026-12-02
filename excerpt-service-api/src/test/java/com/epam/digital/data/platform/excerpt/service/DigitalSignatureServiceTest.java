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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.dso.api.dto.ErrorDto;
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
import com.epam.digital.data.platform.integration.ceph.exception.CephCommunicationException;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.dto.FormDataInputWrapperDto;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.epam.digital.data.platform.storage.s3.service.CephFormDataStorageService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class DigitalSignatureServiceTest {

  private static final JsonMapper OBJECT_MAPPER = JsonMapper.builder().build();
  private static final String KEY = "xDigitalSignatureHeaderDerived";
  private static final String PROCESS_INSTANCE_ID = "process-instance-id";
  private static final String SIGNATURE = "signature";
  private static final String TOKEN = "token";
  private static final ErrorDto errorDto =
      ErrorDto.builder().code("code").message("error_message").build();

  private static final ExcerptEventDto DATA_OBJ = new ExcerptEventDto(
      "TestExcerpt",
      Map.of("test_key", "test_value"),
      true,
      "en");

  private static String DATA_STR;

  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private CephFormDataStorageService datafactoryExcerptDataStorageService;
  @Mock
  private DigitalSealClient digitalSealClient;

  @Mock
  private ApplicationContextService.Service steps;

  @Captor
  private ArgumentCaptor<VerificationRequestDto> requestCaptor;

  private DsoDigitalSignatureService digitalSignatureService;

  @BeforeAll
  static void setup() throws JacksonException {
    DATA_STR = OBJECT_MAPPER.writeValueAsString(DATA_OBJ);
  }

  @BeforeEach
  void init() {
    digitalSignatureService = new DsoDigitalSignatureService(applicationContextService,
        datafactoryExcerptDataStorageService,
      digitalSealClient, OBJECT_MAPPER);
  }

  private static Map<String, Object> buildData(String signature) {
    Map<String, Object> data = new LinkedHashMap<>();
    if (signature != null) {
      data.put("signature", signature);
    }
    return data;
  }

  private static ApplicationStepInfo buildStepInfo(Map<String, Object> data) {
    var form = data == null ? null
        : ApplicationStepInfo.Form.builder().key(KEY).data(data).build();
    return new ApplicationStepInfo(
        "id",
        ApplicationStepInfo.StepType.SIGNATURE_UPLOAD,
        ApplicationStepInfo.Status.SUCCESS,
        form,
        Map.of());
  }

  @Test
  void validSignatureTest() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(SIGNATURE))));
    when(digitalSealClient.verify(any(), any())).thenReturn(new VerificationResponseDto(true, null));

    digitalSignatureService.checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN);

    verify(digitalSealClient).verify(eq(TOKEN), requestCaptor.capture());

    assertEquals(SIGNATURE, requestCaptor.getValue().getSignature());
    assertEquals(DATA_STR, requestCaptor.getValue().getData());
  }

  @Test
  void shouldThrowInvalidSignatureException() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(SIGNATURE))));
    when(digitalSealClient.verify(any(), any()))
        .thenReturn(new VerificationResponseDto(false, errorDto));

    String exceptionMessage = null;
    try {
      digitalSignatureService.checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN);
    } catch (InvalidSignatureException e) {
      exceptionMessage = e.getMessage();
    }

    verify(digitalSealClient).verify(eq(TOKEN), requestCaptor.capture());

    assertEquals("error_message", exceptionMessage);
    assertEquals(SIGNATURE, requestCaptor.getValue().getSignature());
    assertEquals(DATA_STR, requestCaptor.getValue().getData());
  }

  @Test
  void applicationContextServiceThrowsExceptionTest() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenThrow(new CephCommunicationException("", new RuntimeException()));

    assertThrows(CephCommunicationException.class,
        () -> digitalSignatureService.checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void shouldThrowExceptionWhenStepNotFoundInCheckSignature() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.empty());

    assertThrows(DigitalSignatureNotFoundException.class,
        () -> digitalSignatureService.checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void shouldThrowExceptionWhenFormIsNullInCheckSignature() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(null)));

    assertThrows(DigitalSignatureNotFoundException.class,
        () -> digitalSignatureService.checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void shouldThrowExceptionWhenSignatureValueIsEmptyInCheckSignature() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(null))));

    assertThrows(DigitalSignatureNotFoundException.class,
        () -> digitalSignatureService.checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void shouldThrowExceptionWhenStepNotFoundInSaveSignature() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.empty());

    assertThrows(DigitalSignatureNotFoundException.class,
        () -> digitalSignatureService.saveSignature(KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void shouldThrowExceptionWhenSignatureValueIsEmptyInSaveSignature() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(null))));

    assertThrows(DigitalSignatureNotFoundException.class,
        () -> digitalSignatureService.saveSignature(KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void badRequestExceptionChangedToKepServiceBadRequestException() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(SIGNATURE))));
    when(digitalSealClient.verify(any(), any())).thenThrow(BadRequestException.class);

    assertThrows(KepServiceBadRequestException.class, () -> digitalSignatureService
        .checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void internalServerErrorExceptionChangedToKepServiceInternalServerErrorException() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(SIGNATURE))));
    when(digitalSealClient.verify(any(), any())).thenThrow(new InternalServerErrorException(errorDto));

    assertThrows(KepServiceInternalServerErrorException.class, () -> digitalSignatureService
        .checkSignature(DATA_OBJ, KEY, PROCESS_INSTANCE_ID, TOKEN));
  }

  @Test
  void shouldCallMethodsWithAppropriateParameters() {
    when(applicationContextService.steps()).thenReturn(steps);
    when(steps.<ApplicationStepInfo>get(PROCESS_INSTANCE_ID, KEY))
        .thenReturn(Optional.of(buildStepInfo(buildData(SIGNATURE))));

    var result = digitalSignatureService.saveSignature(KEY, PROCESS_INSTANCE_ID, TOKEN);

    verify(applicationContextService).steps();
    verify(steps).get(PROCESS_INSTANCE_ID, KEY);

    var captor = ArgumentCaptor.forClass(FormDataInputWrapperDto.class);
    verify(datafactoryExcerptDataStorageService).putFormData(captor.capture());

    var wrapper = captor.getValue();
    assertEquals(KEY, wrapper.getKey());
    assertEquals(SIGNATURE, wrapper.getFormData().getSignature());

    assertEquals(SIGNATURE, result.getSignature());
  }
}