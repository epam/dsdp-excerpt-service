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

import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepository;
import com.epam.digital.data.platform.excerpt.exception.ExcerptNotFoundException;
import com.epam.digital.data.platform.excerpt.exception.InvalidKeycloakIdException;
import com.epam.digital.data.platform.excerpt.dao.ExcerptRecord;
import com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.starter.security.jwt.JwtSecurityContextUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.FAILED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExcerptStatusCheckServiceTest {

  private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
  private static final String OWNER_KEYCLOAK_ID = "owner-keycloak-id";
  private static final String OTHER_KEYCLOAK_ID = "other-keycloak-id";
  private static final String SYSTEM_USER_CLIENT_ID = "system-user";

  private ExcerptStatusCheckService instance;

  @Mock
  private ExcerptRecordRepository recordRepository;
  @Mock
  private JwtSecurityContextUtils jwtSecurityContextUtils;

  @BeforeEach
  void beforeEach() {
    instance = new ExcerptStatusCheckService(recordRepository, jwtSecurityContextUtils);
    ReflectionTestUtils.setField(instance, "systemUserClientId", SYSTEM_USER_CLIENT_ID);
  }

  @Test
  void failWhenRecordNotFound() {
    assertThrows(ExcerptNotFoundException.class, () -> instance.getStatus(ID));
  }

  @Test
  void returnStatusWhenOwner() {
    var expectedStatus = FAILED;
    var expectedDetails = "some details";
    setupStatusFound(expectedStatus, expectedDetails, OWNER_KEYCLOAK_ID);
    setupUserClaims(OWNER_KEYCLOAK_ID, "mygov-biz-portal");

    var status = instance.getStatus(ID);

    assertThat(status.getStatus()).isEqualTo(expectedStatus);
    assertThat(status.getStatusDetails()).isEqualTo(expectedDetails);
  }

  @Test
  void returnStatusWhenSystemUser() {
    var expectedStatus = FAILED;
    var expectedDetails = "some details";
    setupStatusFound(expectedStatus, expectedDetails, OWNER_KEYCLOAK_ID);
    setupSystemClaims(SYSTEM_USER_CLIENT_ID);

    var status = instance.getStatus(ID);

    assertThat(status.getStatus()).isEqualTo(expectedStatus);
    assertThat(status.getStatusDetails()).isEqualTo(expectedDetails);
  }

  @Test
  void failWhenNotOwnerAndNotSystem() {
    setupStatusFound(FAILED, "details", OWNER_KEYCLOAK_ID);
    setupUserClaims(OTHER_KEYCLOAK_ID, "mygov-biz-portal");

    assertThrows(InvalidKeycloakIdException.class, () -> instance.getStatus(ID));
  }

  private void setupStatusFound(ExcerptProcessingStatus status, String details, String keycloakId) {
    var record = new ExcerptRecord();
    record.setStatus(status);
    record.setStatusDetails(details);
    record.setKeycloakId(keycloakId);
    when(recordRepository.findById(any())).thenReturn(Optional.of(record));
  }

  private void setupUserClaims(String keycloakId, String issuedFor) {
    var claims = new JwtClaimsDto();
    claims.issuedFor(issuedFor);
    when(jwtSecurityContextUtils.getJwtClaimsDto()).thenReturn(Optional.of(claims));
    when(jwtSecurityContextUtils.getKeycloakUserId()).thenReturn(Optional.of(keycloakId));
  }

  private void setupSystemClaims(String issuedFor) {
    var claims = new JwtClaimsDto();
    claims.issuedFor(issuedFor);
    when(jwtSecurityContextUtils.getJwtClaimsDto()).thenReturn(Optional.of(claims));
  }
}
