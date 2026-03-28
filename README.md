# excerpt-service

This service provides a functionality for excerpts processing (creation, retrieving, status check).

### Related components:
* Kafka for processing messages inside of service
* Ceph storage for processing signatures and retrieving result files 
* PostgreSQL database for excerpt info persistence (processing statuses etc.)

### Local development:
###### Prerequisites:
1. Installed [Java 17](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html), [Maven](https://maven.apache.org/)
   and [Docker](https://www.docker.com/).
2. Maven is configured to use Nexus repository with all needed dependencies.
3. Docker is installed and configured

###### Configuration:
* Configuration can be changed
  here [application-local.yml](excerpt-service-api/src/main/resources/application-local.yaml).
* Any jvm attributes can be added to JAVA_OPTS environment variable in
  excerpt-service-api in [docker-compose.yml](docker-compose.yml).

#### Quick installation
1. Build the service
    ```shell
    mvn package
    ```
2. Run Docker-compose
    ```shell
    docker-compose up -d
    ```
3. Go to http://localhost:7001/openapi to open services Swagger, or connect to localhost:5005 with
   remote debug.
4. In case if you need to rebuild the service you also need to remove service docker image:
   ```shell
   docker rmi excerpt-service-api -f
   ```
5. Go to http://localhost:3030 to open Kafka UI

###### Additional information
The `excerpt_template` table might be filled in via `report-publisher`.

### License
excerpt-service is Open Source software released under the Apache 2.0 license.