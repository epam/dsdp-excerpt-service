/*
 * Copyright 2026 EPAM Systems.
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

package com.epam.digital.data.platform.excerpt.pdf.config;

import com.epam.digital.data.platform.storage.context.model.ApplicationContextType;
import com.epam.digital.data.platform.storage.context.repository.ApplicationContextRepository;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class ExternalContextConfig {

  @Bean
  @Primary
  public ApplicationContextService createApplicationContextService(){

    var repositories = new EnumMap<ApplicationContextType, ApplicationContextRepository>
        (ApplicationContextType.class);
    repositories.put(ApplicationContextType.VARS, new MockserviceExternalContext());
    repositories.put(ApplicationContextType.STEPS,new MockserviceExternalContext());
    return new ApplicationContextService(repositories);
  }

  public class MockserviceExternalContext implements ApplicationContextRepository{
    private Map<String,Object> storage = new HashMap<>();

    @Override
    public <T> void put(String contextId, String entryName, T value) {
      storage.put(contextId+entryName, value);
    }

    @Override
    public <T> Optional<T> get(String contextId, String entryName) {
      if(!storage.containsKey(contextId+entryName)){
        return Optional.empty();
      }
      return Optional.of((T)storage.get(contextId+entryName));
    }

    @Override
    public Map<String, Object> getAll(String contextId) {
      return storage;
    }

    @Override
    public boolean delete(String contextId, String entryName) {
      storage.remove(contextId+entryName);
      return true;
    }

    @Override
    public boolean deleteAll(String contextId) {
      storage.keySet().removeIf(key -> key.contains(contextId));
      return true;
    }

    @Override
    public boolean exists(String contextId, String entryName) {
      return storage.containsKey(contextId+entryName);
    }
  }
}
