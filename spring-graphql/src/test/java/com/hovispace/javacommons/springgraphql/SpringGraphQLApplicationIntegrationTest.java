package com.hovispace.javacommons.springgraphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.hovispace.javacommons.springgraphql.dao.VehicleRepository;
import com.hovispace.javacommons.springgraphql.entity.Vehicle;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class SpringGraphQLApplicationIntegrationTest {

    @Autowired
    private HttpGraphQlTester _graphQlTester;

    @Autowired
    private VehicleRepository _vehicleRepository;

    @BeforeEach
    void setUp() {
        _vehicleRepository.deleteAll();
    }

    @Test
    void createVehicle_withInvalidDate_returnsBadRequest() {
        _graphQlTester
                .document("mutation { createVehicle(type: \"car\", modelCode: \"M1\", launchDate: \"nope\") { id } }")
                .execute()
                .errors()
                .satisfy(errors -> {
                    assertThat(errors).hasSize(1);
                    assertThat(errors.get(0).getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
                    assertThat(errors.get(0).getMessage()).contains("launchDate");
                });

        assertThat(_vehicleRepository.findAll()).isEmpty();
    }

    @Test
    void createVehicle_withoutLaunchDate_persistsVehicle() {
        _graphQlTester
                .document("mutation { createVehicle(type: \"car\", modelCode: \"M1\") { id launchDate } }")
                .execute()
                .errors()
                .verify()
                .path("createVehicle.launchDate")
                .valueIsNull();

        assertThat(_vehicleRepository.findAll()).hasSize(1);
    }

    @Test
    void recentPosts_withNegativeCount_returnsBadRequest() {
        _graphQlTester
                .document("{ recentPosts(count: -1, offset: 0) { id } }")
                .execute()
                .errors()
                .satisfy(errors -> {
                    assertThat(errors).isNotEmpty();
                    assertThat(errors.get(0).getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
                    assertThat(errors.get(0).getMessage()).contains("count");
                });
    }

    @Test
    void recentPosts_withoutArguments_returnsTenPosts() {
        _graphQlTester
                .document("{ recentPosts { id } }")
                .execute()
                .path("recentPosts")
                .entityList(Object.class)
                .hasSize(10);
    }

    @Test
    void vehicles_withZeroCount_returnsEmptyList() {
        _vehicleRepository.save(newVehicle("car", "M1", null));

        _graphQlTester
                .document("{ vehicles(count: 0) { id } }")
                .execute()
                .path("vehicles")
                .entityList(Object.class)
                .hasSize(0);
    }

    @Test
    void recentPosts_returnsPostsWithAuthor() {
        List<Map<String, Object>> posts = _graphQlTester
                .document("{ recentPosts(count: 3, offset: 0) { id title authorId author { id name } } }")
                .execute()
                .path("recentPosts")
                .entityList(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {})
                .hasSize(3)
                .get();

        assertThat(posts).isNotEmpty().allSatisfy(post -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> author = (Map<String, Object>) post.get("author");
            assertThat(author).isNotNull();
            assertThat(author.get("id")).isEqualTo(post.get("authorId"));
            assertThat(author.get("name")).isNotNull();
        });
    }

    @Test
    void vehicles_returnsAtMostCount() {
        _vehicleRepository.save(newVehicle("car", "M1", null));
        _vehicleRepository.save(newVehicle("bike", "M2", null));

        _graphQlTester
                .document("{ vehicles(count: 1) { id type } }")
                .execute()
                .path("vehicles")
                .entityList(Object.class)
                .hasSize(1);
        _graphQlTester
                .document("{ vehicles(count: 5) { id type } }")
                .execute()
                .path("vehicles")
                .entityList(Object.class)
                .hasSize(2);
    }

    @Test
    void vehicle_returnsVehicleById() {
        Vehicle saved = _vehicleRepository.save(newVehicle("car", "M1", LocalDate.of(2020, 7, 27)));

        _graphQlTester
                .document("{ vehicle(id: \"" + saved.getId() + "\") { id type modelCode brandName launchDate } }")
                .execute()
                .path("vehicle.id")
                .entity(String.class)
                .isEqualTo(String.valueOf(saved.getId()))
                .path("vehicle.type")
                .entity(String.class)
                .isEqualTo("car")
                .path("vehicle.modelCode")
                .entity(String.class)
                .isEqualTo("M1")
                .path("vehicle.brandName")
                .entity(String.class)
                .isEqualTo("Brand")
                .path("vehicle.launchDate")
                .entity(String.class)
                .isEqualTo("2020-07-27");
    }

    @Test
    void writePost_storesPostAndResolvesAuthor() {
        String id = _graphQlTester
                .document("mutation { writePost(title: \"T\", text: \"X\", category: \"C\", author: \"Author1\")"
                        + " { id title author { name } } }")
                .execute()
                .path("writePost.title")
                .entity(String.class)
                .isEqualTo("T")
                .path("writePost.author.name")
                .entity(String.class)
                .isEqualTo("Author 1")
                .path("writePost.id")
                .entity(String.class)
                .get();

        _graphQlTester
                .document("{ recentPosts(count: 1, offset: 0) { id } }")
                .execute()
                .path("recentPosts[0].id")
                .entity(String.class)
                .isEqualTo(id);
    }

    @Test
    void createVehicle_persistsVehicle() {
        _graphQlTester
                .document("mutation { createVehicle(type: \"car\", modelCode: \"M1\", brandName: \"B\","
                        + " launchDate: \"2020-07-27\") { id type launchDate } }")
                .execute()
                .path("createVehicle.type")
                .entity(String.class)
                .isEqualTo("car")
                .path("createVehicle.launchDate")
                .entity(String.class)
                .isEqualTo("2020-07-27");

        assertThat(_vehicleRepository.findAll())
                .hasSize(1)
                .allSatisfy(v -> assertThat(v.getModelCode()).isEqualTo("M1"));
    }

    private static Vehicle newVehicle(String type, String modelCode, LocalDate launchDate) {
        Vehicle vehicle = new Vehicle();
        vehicle.setType(type);
        vehicle.setModelCode(modelCode);
        vehicle.setBrandName("Brand");
        vehicle.setLaunchDate(launchDate);
        return vehicle;
    }
}
