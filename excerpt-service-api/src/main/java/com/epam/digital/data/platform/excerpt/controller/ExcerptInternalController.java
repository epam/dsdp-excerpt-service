package com.epam.digital.data.platform.excerpt.controller;

import com.epam.digital.data.platform.excerpt.core.repository.ExcerptTemplateRepository;
import com.epam.digital.data.platform.excerpt.mapper.ExcerptTemplateMapper;
import com.epam.digital.data.platform.excerpt.model.DetailedErrorResponse;
import com.epam.digital.data.platform.excerpt.model.ExcerptTemplateDto;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(description = "Excerpts template management service Rest API", name = "excerpts-template-api")
@RestController
@RequestMapping("/internal-api/excerpts")
public class ExcerptInternalController {

  private final ExcerptTemplateRepository repository;
  private final ExcerptTemplateMapper mapper;

  public ExcerptInternalController(ExcerptTemplateRepository repository,
      ExcerptTemplateMapper mapper) {
    this.repository = repository;
    this.mapper = mapper;
  }

  @Operation(
      description = "Returns excerpt template by his id",
      parameters = {
          @Parameter(
              in = ParameterIn.HEADER,
              name = "X-Access-Token",
              description = "Token used for endpoint security",
              required = true,
              schema = @Schema(type = "string")
          ),
          @Parameter(
              in = ParameterIn.PATH,
              name = "excerptTemplateId",
              description = "The UUID of the excerpt template to retrieve",
              required = true,
              schema = @Schema(type = "string")
          )
      },
      responses = {
          @ApiResponse(
              responseCode = "200",
              description = "Excerpt template found",
              content = @Content(mediaType = "application/json",
                  schema = @Schema(implementation = ExcerptTemplateDto.class))
          ),
          @ApiResponse(
              responseCode = "404",
              description = "No excerpt template found"
          ),
          @ApiResponse(
              responseCode = "401",
              description = "Unauthorized. Missing or invalid access token.",
              content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = DetailedErrorResponse.class))
          )
      }
  )
  @GetMapping("/{excerptTemplateId}")
  public ResponseEntity<ExcerptTemplateDto> getExcerption(@PathVariable("excerptTemplateId") UUID id) {
    return repository.findById(id)
        .map(mapper::toDto)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @Operation(
      description = "Adds or updates excerpt template",
      parameters = {
          @Parameter(
              in = ParameterIn.HEADER,
              name = "X-Access-Token",
              description = "Token used for endpoint security",
              required = true,
              schema = @Schema(type = "string")
          )
      },
      responses = {
          @ApiResponse(
              responseCode = "201",
              description = "Excerpt template saved",
              content = @Content(mediaType = "application/json",
                  schema = @Schema(implementation = ExcerptTemplateDto.class))
          ),
          @ApiResponse(
              responseCode = "401",
              description = "Unauthorized. Missing or invalid access token.",
              content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = DetailedErrorResponse.class))
          )
      }
  )
  @PostMapping
  public ResponseEntity<ExcerptTemplateDto> saveExcerption(@RequestBody ExcerptTemplateDto request) {
    var saved = repository.save(mapper.toEntity(request));
    return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(saved));
  }

  @Operation(
      description = "Removes excerpt template by id",
      parameters = {
          @Parameter(
              in = ParameterIn.HEADER,
              name = "X-Access-Token",
              description = "Token used for endpoint security",
              required = true,
              schema = @Schema(type = "string")
          ),
          @Parameter(
              in = ParameterIn.PATH,
              name = "excerptTemplateId",
              description = "The UUID of the excerpt template to remove",
              required = true,
              schema = @Schema(type = "string")
          )
      },
      responses = {
          @ApiResponse(
              responseCode = "404",
              description = "Excerpt template not found",
              content = @Content(mediaType = "application/json")
          ),
          @ApiResponse(
              responseCode = "204",
              description = "Excerpt was removed",
              content = @Content(mediaType = "application/json")
          ),
          @ApiResponse(
              responseCode = "401",
              description = "Unauthorized. Missing or invalid access token.",
              content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                  schema = @Schema(implementation = DetailedErrorResponse.class))
          )
      }
  )
  @DeleteMapping("/{excerptTemplateId}")
  public ResponseEntity<Void> deleteExcerption(@PathVariable("excerptTemplateId") UUID id) {
    if (!repository.existsById(id)) {
      return ResponseEntity.notFound().build();
    }
    repository.deleteById(id);
    return ResponseEntity.noContent().build();
  }

}
