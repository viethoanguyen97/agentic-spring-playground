package com.hovispace.javacommons.springtesting.controller;

import com.hovispace.javacommons.springtesting.config.OpenApiConfiguration;
import com.hovispace.javacommons.springtesting.dto.CreateEmployeeRequest;
import com.hovispace.javacommons.springtesting.dto.EmployeeResponse;
import com.hovispace.javacommons.springtesting.dto.UpdateEmployeeRequest;
import com.hovispace.javacommons.springtesting.service.EmployeeService;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@Tag(name = "Employees")
@RequestMapping("/api")
public class EmployeeController {

    private final EmployeeService _employeeService;

    public EmployeeController(EmployeeService employeeService) {
        _employeeService = employeeService;
    }

    // @SortDefault, not @PageableDefault: the latter would override the configured default page size.
    @GetMapping("/employees")
    public PagedModel<EmployeeResponse> getEmployees(@ParameterObject @SortDefault("id") Pageable pageable) {
        return new PagedModel<>(_employeeService.getEmployees(pageable));
    }

    @GetMapping("/employees/{id}")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = OpenApiConfiguration.NOT_FOUND)
    public EmployeeResponse getEmployeeById(@PathVariable("id") Long id) {
        return _employeeService.getEmployeeById(id);
    }

    @PostMapping("/employees")
    @ApiResponse(
            responseCode = "201",
            useReturnTypeSchema = true,
            headers =
                    @Header(
                            name = "Location",
                            description = "URL of the new employee",
                            schema = @Schema(type = "string", format = "uri")))
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse created = _employeeService.createEmployee(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(created.id())
                        .toUri())
                .body(created);
    }

    @PutMapping("/employees/{id}")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = OpenApiConfiguration.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = OpenApiConfiguration.CONFLICT)
    public EmployeeResponse updateEmployee(
            @PathVariable("id") Long id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return _employeeService.updateEmployee(id, request);
    }

    @DeleteMapping("/employees/{id}")
    @ApiResponse(responseCode = "204")
    @ApiResponse(responseCode = "404", ref = OpenApiConfiguration.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = OpenApiConfiguration.CONFLICT)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable("id") Long id) {
        _employeeService.deleteEmployee(id);
    }
}
