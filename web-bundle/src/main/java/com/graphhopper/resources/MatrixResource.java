/*
 *  Licensed to GraphHopper GmbH under one or more contributor
 *  license agreements. See the NOTICE file distributed with this work for
 *  additional information regarding copyright ownership.
 *
 *  GraphHopper GmbH licenses this file to you under the Apache License,
 *  Version 2.0 (the "License"); you may not use this file except in
 *  compliance with the License. You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.graphhopper.resources;

import com.graphhopper.GraphHopper;
import com.graphhopper.GraphHopperConfig;
import com.graphhopper.http.GHPointParam;
import com.graphhopper.http.ProfileResolver;
import com.graphhopper.routing.ev.State;
import com.graphhopper.routing.matrix.DistanceMatrix;
import com.graphhopper.routing.matrix.GHMatrixRequest;
import com.graphhopper.routing.matrix.GHMatrixResponse;
import com.graphhopper.routing.util.AreaIndex;
import com.graphhopper.routing.util.CustomArea;
import com.graphhopper.util.Helper;
import com.graphhopper.util.StopWatch;
import com.graphhopper.util.shapes.GHPoint;
import io.dropwizard.jersey.params.AbstractParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.util.*;
import java.util.stream.Collectors;

import static com.graphhopper.util.Parameters.Routing.*;
import static com.graphhopper.util.GHUtility.readCountries;

/**
 * Resource to calculate distance matrices for multiple points.
 *
 * @author GraphHopper GmbH
 */
@Path("matrix")
public class MatrixResource {

    private static final Logger logger = LoggerFactory.getLogger(MatrixResource.class);

    private final GraphHopper graphHopper;
    private final ProfileResolver profileResolver;
    private final AreaIndex<CustomArea> countryIndex;
    private final Set<String> allowedCountries;

    @Inject
    public MatrixResource(GraphHopperConfig config, GraphHopper graphHopper, ProfileResolver profileResolver) {
        this.graphHopper = graphHopper;
        this.profileResolver = profileResolver;
        List<CustomArea> customAreas = readCountries();
        this.countryIndex = new AreaIndex<>(customAreas);
        this.allowedCountries = Set.copyOf(config.getAllowedCountries());

        logger.info("Matrix restrictions enabled for countries: {}", allowedCountries);
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response doGet(
            @Context HttpServletRequest httpReq,
            @Context UriInfo uriInfo,
            @QueryParam("from_point") @NotNull List<GHPointParam> fromPointParams,
            @QueryParam("to_point") @NotNull List<GHPointParam> toPointParams,
            @QueryParam("profile") String profileName,
            @QueryParam(ALGORITHM) @DefaultValue("") String algoStr,
            @QueryParam("fail_fast") @DefaultValue("true") boolean failFast) {

        StopWatch sw = new StopWatch().start();

        List<GHPoint> fromPoints = fromPointParams.stream().map(AbstractParam::get).collect(Collectors.toList());
        List<GHPoint> toPoints = toPointParams.stream().map(AbstractParam::get).collect(Collectors.toList());

        // Validate all points are in allowed countries
        List<GHPoint> allPoints = new ArrayList<>();
        allPoints.addAll(fromPoints);
        allPoints.addAll(toPoints);
        if (!validatePointsInAllowedCountries(allPoints)) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Matrix points must be within allowed countries only. Allowed countries: " + allowedCountries)
                    .build();
        }

        GHMatrixRequest request = new GHMatrixRequest();
        request.setOrigins(fromPoints);
        request.setDestinations(toPoints);
        request.setFailFast(failFast);
        request.setProfile(profileName);
        request.setAlgorithm(algoStr);

        GHMatrixResponse matrixResponse = graphHopper.matrix(request);
        DistanceMatrix matrix = matrixResponse.getMatrix();

        // Build JSON response
        Map<String, Object> result = new HashMap<>();
        result.put("distances", matrix.getDistances());
        result.put("times", matrix.getTimes());
        result.put("copyrights", Arrays.asList("GraphHopper", "OpenStreetMap contributors"));

        logger.info(" took: " + sw.stop().getSeconds() + "s, " +
                "from_points: " + fromPoints.size() + ", to_points: " + toPoints.size());

        return Response.ok(result).build();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response doPost(
            @Context HttpServletRequest httpReq,
            @Context UriInfo uriInfo,
            MatrixRequestJson requestBody) {

        StopWatch sw = new StopWatch().start();

        // Support both from_points/to_points and fromPoints/toPoints
        List<GHPoint> fromPoints = parsePoints(requestBody.getFrom_points());
        List<GHPoint> toPoints = parsePoints(requestBody.getTo_points());

        // Validate all points are in allowed countries
        List<GHPoint> allPoints = new ArrayList<>();
        allPoints.addAll(fromPoints);
        allPoints.addAll(toPoints);
        if (!validatePointsInAllowedCountries(allPoints)) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Matrix points must be within allowed countries only. Allowed countries: " + allowedCountries)
                    .build();
        }

        GHMatrixRequest request = new GHMatrixRequest();
        request.setOrigins(fromPoints);
        request.setDestinations(toPoints);
        request.setFailFast(requestBody.isFail_fast());
        request.setProfile(requestBody.getProfile());
        request.setAlgorithm(requestBody.getAlgorithm());

        GHMatrixResponse matrixResponse = graphHopper.matrix(request);
        DistanceMatrix matrix = matrixResponse.getMatrix();

        // Build JSON response based on out_array
        Map<String, Object> result = new HashMap<>();

        if (requestBody.getOut_array() == null || requestBody.getOut_array().isEmpty()) {
            // Default: return both
            result.put("distances", matrix.getDistances());
            result.put("times", matrix.getTimes());
        } else {
            for (String field : requestBody.getOut_array()) {
                if ("distances".equals(field)) {
                    result.put("distances", matrix.getDistances());
                } else if ("times".equals(field)) {
                    result.put("times", matrix.getTimes());
                }
            }
        }
        result.put("copyrights", Arrays.asList("GraphHopper", "OpenStreetMap contributors"));

        logger.info(" took: " + sw.stop().getSeconds() + "s, " +
                "from_points: " + fromPoints.size() + ", to_points: " + toPoints.size());

        return Response.ok(result).build();
    }

    /**
     * Validates that all points are within allowed countries.
     * Returns true if all points are in allowed countries, otherwise false.
     */
    private boolean validatePointsInAllowedCountries(List<GHPoint> points) {
        if (allowedCountries.isEmpty()) {
            logger.warn("No country restrictions configured - allowing all countries");
            return true;
        }

        for (GHPoint point : points) {
            List<CustomArea> areas = countryIndex.query(point.getLat(), point.getLon());
            boolean isInAllowedCountry = false;

            for (CustomArea area : areas) {
                String countryCode = (String) area.getProperties().get(State.ISO_3166_2);
                if (countryCode != null && allowedCountries.contains(countryCode)) {
                    isInAllowedCountry = true;
                    break;
                }
            }

            if (!isInAllowedCountry) {
                logger.warn("Point " + point + " is not in allowed countries. Found countries: " +
                    areas.stream().map(area -> area.getProperties().get(State.ISO_3166_2)).toList() +
                    ", allowed countries: " + allowedCountries);
                return false;
            }
        }
        return true;
    }

    private List<GHPoint> parsePoints(List<Object> points) {
        if (points == null) return new ArrayList<>();
        return points.stream().map(p -> {
            if (p instanceof List) {
                List<?> coords = (List<?>) p;
                if (coords.size() >= 2) {
                    // Format is [longitude, latitude]
                    double lon = ((Number) coords.get(0)).doubleValue();
                    double lat = ((Number) coords.get(1)).doubleValue();
                    return new GHPoint(lat, lon);
                }
            } else if (p instanceof Map) {
                Map<?, ?> coordMap = (Map<?, ?>) p;
                double lat = ((Number) coordMap.get("lat")).doubleValue();
                double lon = ((Number) coordMap.get("lon")).doubleValue();
                return new GHPoint(lat, lon);
            }
            throw new IllegalArgumentException("Invalid point format: " + p);
        }).collect(Collectors.toList());
    }

    public static class MatrixRequestJson {
        @com.fasterxml.jackson.annotation.JsonProperty("from_points")
        private List<Object> from_points;

        @com.fasterxml.jackson.annotation.JsonProperty("to_points")
        private List<Object> to_points;

        @com.fasterxml.jackson.annotation.JsonProperty("profile")
        private String profile;

        @com.fasterxml.jackson.annotation.JsonProperty("algorithm")
        private String algorithm = "";

        @com.fasterxml.jackson.annotation.JsonProperty("fail_fast")
        private boolean fail_fast = true;

        @com.fasterxml.jackson.annotation.JsonProperty("out_array")
        private List<String> out_array;

        // Getters for internal use
        public List<Object> getFrom_points() {
            return from_points;
        }

        public List<Object> getTo_points() {
            return to_points;
        }

        public String getProfile() {
            return profile;
        }

        public String getAlgorithm() {
            return algorithm;
        }

        public boolean isFail_fast() {
            return fail_fast;
        }

        public List<String> getOut_array() {
            return out_array;
        }
    }

    /**
     * Initializes hints from query parameters
     */
    static void initHints(Map<String, Object> hints, UriInfo uriInfo) {
        for (Map.Entry<String, List<String>> e : uriInfo.getQueryParameters().entrySet()) {
            if (e.getKey().startsWith("ch."))
                hints.put(e.getKey(), e.getValue().get(0));
            else if (e.getKey().startsWith("lm."))
                hints.put(e.getKey(), e.getValue().get(0));
            else if (e.getKey().startsWith("weighting."))
                hints.put(e.getKey(), e.getValue().get(0));
        }
    }
}
