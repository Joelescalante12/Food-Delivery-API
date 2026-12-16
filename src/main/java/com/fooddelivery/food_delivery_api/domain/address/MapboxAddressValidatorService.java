package com.fooddelivery.food_delivery_api.domain.address;

import com.fooddelivery.food_delivery_api.infra.Exception.InvalidAddressException;
import com.fooddelivery.food_delivery_api.infra.Exception.RaiseInvalidAddressException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class MapboxAddressValidatorService {

    private final RestClient restClient;
    private final String mapboxAccessToken;

    public MapboxAddressValidatorService(
            @Value("${mapbox.api.base-url:https://api.mapbox.com/search/geocode/v6/forward}") String mapboxBaseUrl,
            @Value("${mapbox.api.access-token:${MAPBOX_PUBLIC_TOKEN:}}") String mapboxAccessToken
    ) {
        this.mapboxAccessToken = mapboxAccessToken;
        this.restClient = RestClient.builder()
                .baseUrl(mapboxBaseUrl)
                .build();
    }

    public String resolveMapboxId(RecordAddress address) {
        if (address == null) {
            throw new InvalidAddressException("Address is required.");
        }

        String query = buildQuery(address);
        if (query.isBlank()) {
            throw new InvalidAddressException("Address is incomplete.");
        }

        try {
            MapboxGeocodeResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("q", query)
                            .queryParam("types", "address")
                            .queryParam("limit", 1)
                            .queryParam("access_token", mapboxAccessToken)
                            .build())
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(MapboxGeocodeResponse.class);

            if (response == null || response.features() == null || response.features().isEmpty()) {
                throw new InvalidAddressException("The delivery address does not exist or could not be validated.");
            }

            return extractMapboxId(response.features().get(0));
        } catch (HttpClientErrorException.Unauthorized exception) {
            throw new InvalidAddressException("Mapbox address validation failed because the configured token is invalid or expired.");
        } catch (HttpClientErrorException exception) {
            throw new InvalidAddressException("Mapbox address validation failed: " + exception.getStatusCode());
        } catch (RestClientException exception) {
            throw new InvalidAddressException("Mapbox address validation service is currently unavailable.");
        }
    }

    public MapboxCoordinates resolveCoordinatesFromMapboxId(String mapboxId) {
        if (mapboxId == null || mapboxId.isBlank()) {
            throw new RaiseInvalidAddressException("Mapbox ID is required.");
        }

        var feature = retrieveMapboxFeature(mapboxId);
        if (feature.geometry() == null
                || feature.geometry().coordinates() == null
                || feature.geometry().coordinates().size() < 2
                || feature.geometry().coordinates().get(0) == null
                || feature.geometry().coordinates().get(1) == null) {
            throw new InvalidAddressException("Mapbox did not return valid coordinates for the address.");
        }

        var coordinates = feature.geometry().coordinates();
        return new MapboxCoordinates(coordinates.get(0), coordinates.get(1));
    }

    public String resolveAddressTextFromMapboxId(String mapboxId) {
        if (mapboxId == null || mapboxId.isBlank()) {
            throw new InvalidAddressException("Mapbox ID is required.");
        }

        var properties = retrieveMapboxFeature(mapboxId).properties();
        if (properties == null) {
            throw new InvalidAddressException("Mapbox did not return address text for the given ID.");
        }

        if (properties.full_address() != null && !properties.full_address().isBlank()) {
            return properties.full_address();
        }

        String name = properties.name();
        String placeFormatted = properties.place_formatted();
        if (name != null && !name.isBlank() && placeFormatted != null && !placeFormatted.isBlank()) {
            return name + ", " + placeFormatted;
        }
        if (name != null && !name.isBlank()) {
            return name;
        }
        if (placeFormatted != null && !placeFormatted.isBlank()) {
            return placeFormatted;
        }

        throw new InvalidAddressException("Mapbox did not return address text for the given ID.");
    }

    private MapboxFeature retrieveMapboxFeature(String mapboxId) {
        String retrieveUrl = "https://api.mapbox.com/search/searchbox/v1/retrieve/{mapbox_id}";
        try {
            MapboxRetrieveResponse response = restClient.get()
                    .uri(retrieveUrl + "?access_token={access_token}", mapboxId, mapboxAccessToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(MapboxRetrieveResponse.class);

            if (response == null || response.features() == null || response.features().isEmpty()) {
                throw new InvalidAddressException("Could not retrieve details for the given Mapbox ID.");
            }
            return response.features().get(0);
        } catch (HttpClientErrorException.Unauthorized exception) {
            throw new InvalidAddressException("Mapbox validation failed: invalid or expired token.");
        } catch (HttpClientErrorException exception) {
            throw new InvalidAddressException("Mapbox retrieve failed: " + exception.getStatusCode());
        } catch (RestClientException exception) {
            throw new InvalidAddressException("Mapbox service is currently unavailable.");
        }
    }



    private String extractMapboxId(MapboxFeature feature) {
        String mapboxId = feature.properties() != null && feature.properties().mapbox_id() != null
                ? feature.properties().mapbox_id()
                : feature.id();

        if (mapboxId == null || mapboxId.isBlank()) {
            throw new InvalidAddressException("Mapbox did not return an id for the address.");
        }
        return mapboxId;
    }

    private String buildQuery(RecordAddress address) {
        return address.toSearchQuery();
    }
}
