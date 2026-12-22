package com.hovispace.javacommons.springgraphql.resolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.hovispace.javacommons.springgraphql.configuration.GraphQlExceptionResolver;
import com.hovispace.javacommons.springgraphql.dao.PostDao;
import com.hovispace.javacommons.springgraphql.service.InvalidArgumentException;
import com.hovispace.javacommons.springgraphql.service.VehicleService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@GraphQlTest(controllers = {BlogQuery.class, VehicleQuery.class, VehicleMutation.class})
@Import(GraphQlExceptionResolver.class)
class GraphQlInputValidationUnitTest {

    @Autowired
    private GraphQlTester _graphQlTester;

    @MockitoBean
    private VehicleService _vehicleService;

    @MockitoBean
    private PostDao _postDao;

    @Test
    void createVehicle_withInvalidDate_returnsBadRequestNamingLaunchDate() {
        when(_vehicleService.createVehicle(any(), any(), any(), any()))
                .thenThrow(new InvalidArgumentException("launchDate", "must be an ISO-8601 date"));

        assertBadRequest(
                "mutation { createVehicle(type: \"car\", modelCode: \"M\", launchDate: \"nope\") { id } }",
                "launchDate");
    }

    @Test
    void recentPosts_withNegativeCount_returnsBadRequestNamingCount() {
        assertBadRequest("{ recentPosts(count: -1, offset: 0) { id } }", "count");
        verifyNoInteractions(_postDao);
    }

    @Test
    void recentPosts_withNegativeOffset_returnsBadRequestNamingOffset() {
        assertBadRequest("{ recentPosts(count: 1, offset: -1) { id } }", "offset");
        verifyNoInteractions(_postDao);
    }

    @Test
    void vehicles_withNegativeCount_returnsBadRequestNamingCount() {
        assertBadRequest("{ vehicles(count: -1) { id } }", "count");
        verifyNoInteractions(_vehicleService);
    }

    @Test
    void recentPosts_withCountAboveMax_returnsBadRequest() {
        assertBadRequest("{ recentPosts(count: 101, offset: 0) { id } }", "count");
        verifyNoInteractions(_postDao);
    }

    @Test
    void vehicles_withCountAboveMax_returnsBadRequest() {
        assertBadRequest("{ vehicles(count: 101) { id } }", "count");
        verifyNoInteractions(_vehicleService);
    }

    @Test
    void recentPosts_withCountAtMax_isAccepted() {
        when(_postDao.getRecentPosts(anyInt(), anyInt())).thenReturn(List.of());

        _graphQlTester
                .document("{ recentPosts(count: 100) { id } }")
                .execute()
                .errors()
                .verify();

        verify(_postDao).getRecentPosts(100, 0);
    }

    @Test
    void recentPosts_withoutArguments_usesDefaults() {
        when(_postDao.getRecentPosts(anyInt(), anyInt())).thenReturn(List.of());

        _graphQlTester.document("{ recentPosts { id } }").execute().errors().verify();

        verify(_postDao).getRecentPosts(10, 0);
    }

    @Test
    void recentPosts_withExplicitNull_usesDefaults() {
        when(_postDao.getRecentPosts(anyInt(), anyInt())).thenReturn(List.of());

        _graphQlTester
                .document("{ recentPosts(count: null, offset: null) { id } }")
                .execute()
                .errors()
                .verify();

        verify(_postDao).getRecentPosts(10, 0);
    }

    @Test
    void vehicles_withoutCount_usesDefault() {
        when(_vehicleService.getAllVehicles(anyInt())).thenReturn(List.of());

        _graphQlTester.document("{ vehicles { id } }").execute().errors().verify();

        verify(_vehicleService).getAllVehicles(10);
    }

    @Test
    void vehicle_withoutId_returnsBadRequestNamingId() {
        assertBadRequest("{ vehicle { id } }", "id");
        verify(_vehicleService, never()).getVehicle(anyInt());
    }

    @Test
    void unexpectedException_returnsOpaqueInternalError() {
        when(_vehicleService.getVehicle(1)).thenThrow(new IllegalStateException("secret detail"));

        assertInternalError("{ vehicle(id: 1) { id } }");
    }

    @Test
    void illegalArgumentException_isNotMappedToBadRequest() {
        when(_vehicleService.getVehicle(1)).thenThrow(new IllegalArgumentException("secret detail"));

        assertInternalError("{ vehicle(id: 1) { id } }");
    }

    private void assertBadRequest(String document, String argument) {
        _graphQlTester.document(document).execute().errors().satisfy(errors -> {
            assertThat(errors).isNotEmpty();
            assertThat(errors).allSatisfy(error -> {
                assertThat(error.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
                assertThat(error.getMessage()).contains(argument);
                assertThat(error.getExtensions()).containsEntry("argument", argument);
            });
        });
    }

    private void assertInternalError(String document) {
        _graphQlTester.document(document).execute().errors().satisfy(errors -> {
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getErrorType()).isEqualTo(ErrorType.INTERNAL_ERROR);
            assertThat(errors.get(0).getMessage()).doesNotContain("secret detail");
            assertThat(errors.get(0).getExtensions()).doesNotContainKey("argument");
        });
    }
}
