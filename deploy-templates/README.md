# excerpt-service-api

![Version: 1.0.0](https://img.shields.io/badge/Version-1.0.0-informational?style=flat-square) ![Type: application](https://img.shields.io/badge/Type-application-informational?style=flat-square) ![AppVersion: 1.0.1](https://img.shields.io/badge/AppVersion-1.0.1-informational?style=flat-square)

Helm chart for Java application/service deploying

**Homepage:** <https://github.com/epam/dsdp-excerpt-service>

## Maintainers

| Name | Email | Url |
| ---- | ------ | --- |
| DEV Team |  |  |

## Source Code

* <https://github.com/epam/dsdp-excerpt-service>

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| certificate.issuerName | string | `""` |  |
| certificate.kafka.enabled | bool | `false` |  |
| certificate.postgres.enabled | bool | `false` |  |
| certificate.rabbitmq.enabled | bool | `false` |  |
| clusterName | string | `""` |  |
| config.audit.kafka.schemaRegistryUrl | string | `""` |  |
| config.camunda.asyncResponseTimeout | int | `10000` |  |
| config.camunda.dateFormat | string | `"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"` |  |
| config.camunda.disableAutoFetching | bool | `true` |  |
| config.camunda.disableBackoffStrategy | bool | `true` |  |
| config.camunda.lockDuration | int | `300000` |  |
| config.camunda.maxTasks | int | `10` |  |
| config.camunda.url | string | `"http://bpms:8080/api"` |  |
| config.camunda.workerId | string | `"excerpt-worker-${random.uuid}"` |  |
| config.concurrencyConfig.allow-core-thread-timeout | bool | `false` |  |
| config.concurrencyConfig.core-pool-size | int | `5` |  |
| config.concurrencyConfig.keep-alive-seconds | int | `60` |  |
| config.concurrencyConfig.max-pool-size | int | `10` |  |
| config.concurrencyConfig.queue-capacity | int | `25` |  |
| config.concurrencyConfig.thread-name-prefix | string | `"task-exec-"` |  |
| config.datasource.connectionTimeout | int | `30000` |  |
| config.datasource.maxPoolSize | int | `10` |  |
| config.digital-signature-service.url | string | `"http://digital-signature-ops:8080"` |  |
| config.digitalDocumentService.url | string | `"http://digital-document-service:8080"` |  |
| config.digitalSignature.enabled | bool | `false` |  |
| config.digitalSignature.provider | string | `"nop"` |  |
| config.logging.aspect.enabled | bool | `false` |  |
| config.rabbitmq.concurrentConsumers | int | `1` |  |
| config.rabbitmq.consecutiveActiveTrigger | int | `10` |  |
| config.rabbitmq.consecutiveIdleTrigger | int | `10` |  |
| config.rabbitmq.enabled | bool | `false` |  |
| config.rabbitmq.exchangeName | string | `""` |  |
| config.rabbitmq.maxConcurrentConsumers | int | `5` |  |
| config.rabbitmq.prefetchCount | int | `1` |  |
| config.rabbitmq.retryInitialIntervalMs | int | `1000` |  |
| config.rabbitmq.retryMaxAttempts | int | `3` |  |
| config.rabbitmq.retryMaxIntervalMs | int | `30000` |  |
| config.rabbitmq.retryMultiplier | float | `2` |  |
| config.rabbitmq.secretName | string | `""` |  |
| config.rabbitmq.ssl.enabled | bool | `false` |  |
| config.rabbitmq.startConsumerMinIntervalMs | int | `10000` |  |
| config.rabbitmq.stopConsumerMinIntervalMs | int | `60000` |  |
| config.rabbitmq.virtualHost | string | `"/"` |  |
| config.server.max-http-request-header-size | string | `"32KB"` |  |
| config.spring.cloud.openfeign.client.config.default.connectTimeout | int | `5000` |  |
| config.spring.cloud.openfeign.client.config.default.readTimeout | int | `30000` |  |
| config.spring.cloud.openfeign.httpclient.hc5.enabled | bool | `true` |  |
| config.spring.cloud.openfeign.httpclient.maxConnections | int | `200` |  |
| config.spring.cloud.openfeign.httpclient.maxConnectionsPerRoute | int | `50` |  |
| config.storage.applicationContext.type | string | `"external"` |  |
| config.storage.externalContext.service.baseUrl | string | `"http://application-external-context:8080/v1alpha/applications"` |  |
| config.tracing.samplingProbability | float | `0.1` |  |
| container.extraEnvVars | string | `""` |  |
| container.extraVolumeMounts | string | `""` |  |
| container.extraVolumes | string | `""` |  |
| container.livenessProbe | string | `"httpGet:\n  path: /actuator/health/liveness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 1\ninitialDelaySeconds: 180\nperiodSeconds: 20\nsuccessThreshold: 1\ntimeoutSeconds: 5\n"` |  |
| container.port | int | `8080` |  |
| container.readinessProbe | string | `"httpGet:\n  path: /actuator/health/readiness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 30\ninitialDelaySeconds: 30\nperiodSeconds: 10\nsuccessThreshold: 1\ntimeoutSeconds: 1\n"` |  |
| container.resources.limits | object | `{}` |  |
| container.resources.requests | object | `{}` |  |
| container.securityContext | object | `{}` |  |
| dnsPolicy | string | `""` |  |
| extraInitContainers | string | `""` |  |
| extraTrafficExcludeOutboundPorts | string | `""` |  |
| global.deploymentMode | string | `nil` |  |
| global.deploymentStrategy | string | `"Recreate"` |  |
| global.drdp.enabled | bool | `false` |  |
| global.imagePullSecrets | list | `[]` |  |
| global.imageRegistry | string | `nil` |  |
| hpa.enabled | bool | `false` |  |
| hpa.maxReplicas | int | `3` |  |
| hpa.minReplicas | int | `1` |  |
| image.digest | string | `""` |  |
| image.pullPolicy | string | `"Always"` |  |
| image.pullSecrets[0] | string | `"regcred"` |  |
| image.repository | string | `"excerpt-service-api"` |  |
| image.tag | string | `"latest"` |  |
| istio.sidecar.enabled | bool | `true` |  |
| istio.sidecar.requestsLimitsEnabled | bool | `true` |  |
| istio.sidecar.resources.limits | object | `{}` |  |
| istio.sidecar.resources.requests | object | `{}` |  |
| jaegerTracing.enabled | bool | `false` |  |
| kafka.bootstrapServers | string | `""` |  |
| kafka.clusterName | string | `"kafka-cluster"` |  |
| kafka.consumer.concurrency | int | `1` |  |
| kafka.numPartitions | int | `15` |  |
| kafka.replicationFactor | int | `1` |  |
| kafka.schemaRegistrySecretName | string | `""` |  |
| kafka.secretName | string | `""` |  |
| kafka.ssl.certType | string | `"PEM"` |  |
| kafka.ssl.enabled | bool | `true` |  |
| kafka.sslCertType | string | `"PEM"` |  |
| keycloak.bpmsSystemUser.clientId | string | `"system-user"` |  |
| keycloak.certificatesEndpoint | string | `"/protocol/openid-connect/certs"` |  |
| keycloak.externalTaskUser.clientId | string | `"external-task-user"` |  |
| keycloak.externalTaskUser.secretName | string | `"keycloak-client-external-task-user-realm-admin-secret"` |  |
| keycloak.realms.admin | string | `"admin"` |  |
| keycloak.realms.mygov-biz | string | `"mygov-biz-portal"` |  |
| keycloak.realms.officerPortal | string | `"officer-portal"` |  |
| keycloak.url | string | `""` |  |
| logLevel | string | `"info"` |  |
| networkPolicy.enabled | bool | `true` |  |
| networkPolicy.extraIngressFrom | list | `[]` |  |
| networkPolicy.ingressFrom[0].podSelector.matchLabels."app.kubernetes.io/name" | string | `"kong"` |  |
| networkPolicy.ingressFrom[1].podSelector.matchLabels."app.kubernetes.io/name" | string | `"bpms"` |  |
| nodeSelector | object | `{}` |  |
| otelExporter.endpoint | string | `"http://jaeger-collector.opentelemetry-operator:4318/v1/traces"` |  |
| podSecurityContext.fsGroup | int | `1000` |  |
| podSecurityContext.runAsGroup | int | `1000` |  |
| podSecurityContext.runAsNonRoot | bool | `true` |  |
| podSecurityContext.runAsUser | int | `1000` |  |
| postgres.appSecretName | string | `"postgresql-app-secrets"` |  |
| postgres.database | string | `"excerpt"` |  |
| postgres.databaseOverride | string | `""` |  |
| postgres.host | string | `""` |  |
| postgres.integrationSecretName | string | `"postgresql-connection-details"` |  |
| postgres.port | string | `""` |  |
| postgres.ssl.caFile | string | `"cacert"` |  |
| postgres.ssl.certFile | string | `"cert"` |  |
| postgres.ssl.defaultMode | int | `288` |  |
| postgres.ssl.enabled | bool | `false` |  |
| postgres.ssl.keyFile | string | `"key_der"` |  |
| postgres.ssl.mountPath | string | `"/etc/x509/pg"` |  |
| replicas | string | `""` |  |
| s3.buckets.excerptTemplatesBucket.name | string | `"excerpt-templates"` |  |
| s3.buckets.excerptTemplatesBucket.nameOverride | string | `""` |  |
| s3.buckets.fileExcerptBucket.name | string | `"file-excerpt-bucket"` |  |
| s3.buckets.fileExcerptBucket.nameOverride | string | `""` |  |
| s3.certificateAuthority.private | bool | `false` |  |
| s3.certificateAuthority.secret.key | string | `""` |  |
| s3.certificateAuthority.secret.mountPath | string | `"/etc/x509/s3"` |  |
| s3.certificateAuthority.secret.name | string | `""` |  |
| s3.url | string | `""` |  |
| schedulerName | string | `""` |  |
| service.port | int | `8080` |  |
| serviceAccount.create | bool | `true` |  |
| serviceMonitor.enabled | bool | `false` |  |
| serviceMonitor.interval | string | `"15s"` |  |
| serviceMonitor.kiali.enabled | bool | `false` |  |
| serviceMonitor.kiali.interval | string | `"15s"` |  |
| serviceMonitor.kiali.port | int | `15090` |  |
| serviceMonitor.kiali.scrapePath | string | `"/stats/prometheus"` |  |
| serviceMonitor.scrapePath | string | `"/actuator/prometheus"` |  |
| terminationGracePeriodSeconds | int | `30` |  |