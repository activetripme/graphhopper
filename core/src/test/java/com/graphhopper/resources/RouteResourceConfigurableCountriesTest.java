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

import com.graphhopper.GraphHopperConfig;
import com.graphhopper.util.shapes.GHPoint;
import com.graphhopper.routing.ev.State;
import com.graphhopper.routing.util.AreaIndex;
import com.graphhopper.routing.util.CustomArea;
import com.graphhopper.util.GHUtility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тест для проверки функциональности ограничения маршрутов конфигурируемыми странами
 */
class RouteResourceConfigurableCountriesTest {

    private AreaIndex<CustomArea> countryIndex;

    @BeforeEach
    void setUp() {
        countryIndex = new AreaIndex<>(GHUtility.readCountries());
    }

    @Test
    void testDefaultConfigurationRussiaOnly() {
        // Тест конфигурации по умолчанию (только Россия)
        GraphHopperConfig config = new GraphHopperConfig();
        Set<String> allowedCountries = Set.copyOf(config.getAllowedCountries());
        
        assertEquals(1, allowedCountries.size());
        assertTrue(allowedCountries.contains("RU"));
    }

    @Test
    void testEmptyConfigurationNoRestrictions() {
        // Тест пустой конфигурации (без ограничений)
        GraphHopperConfig config = new GraphHopperConfig();
        config.setAllowedCountries(new ArrayList<>());
        Set<String> allowedCountries = Set.copyOf(config.getAllowedCountries());
        
        assertTrue(allowedCountries.isEmpty());
    }

    @Test
    void testMultipleCountriesConfiguration() {
        // Тест конфигурации с несколькими странами
        GraphHopperConfig config = new GraphHopperConfig();
        config.setAllowedCountries(Arrays.asList("RU", "BY", "KZ"));
        Set<String> allowedCountries = Set.copyOf(config.getAllowedCountries());
        
        assertEquals(3, allowedCountries.size());
        assertTrue(allowedCountries.contains("RU"));
        assertTrue(allowedCountries.contains("BY"));
        assertTrue(allowedCountries.contains("KZ"));
    }

    @Test
    void testPointInAllowedCountry() {
        // Точка в Москве должна пройти проверку для разрешенной России
        GHPoint moscowPoint = new GHPoint(55.7558, 37.6176);
        Set<String> allowedCountries = Set.of("RU");
        
        // Не должно выбрасывать исключение
        assertDoesNotThrow(() -> {
            validatePointInAllowedCountries(moscowPoint, allowedCountries);
        });
    }

    @Test
    void testPointOutsideAllowedCountry() {
        // Точка в Берлине (Германия) должна вызвать исключение при разрешенной только России
        GHPoint berlinPoint = new GHPoint(52.5200, 13.4050);
        Set<String> allowedCountries = Set.of("RU");
        
        // Должно выбрасывать исключение
        Exception exception = assertThrows(RuntimeException.class, () -> {
            validatePointInAllowedCountries(berlinPoint, allowedCountries);
        });
        
        assertTrue(exception.getMessage().contains("outside allowed countries"));
    }

    @Test
    void testPointInMultipleAllowedCountries() {
        // Точка в Москве должна пройти проверку при нескольких разрешенных странах
        GHPoint moscowPoint = new GHPoint(55.7558, 37.6176);
        Set<String> allowedCountries = Set.of("RU", "BY", "KZ");
        
        // Не должно выбрасывать исключение
        assertDoesNotThrow(() -> {
            validatePointInAllowedCountries(moscowPoint, allowedCountries);
        });
    }

    @Test
    void testPointInMultipleAllowedCountriesGermany() {
        // Точка в Берлине должна пройти проверку при разрешенной Германии
        GHPoint berlinPoint = new GHPoint(52.5200, 13.4050);
        Set<String> allowedCountries = Set.of("RU", "DE", "FR");
        
        // Не должно выбрасывать исключение
        assertDoesNotThrow(() -> {
            validatePointInAllowedCountries(berlinPoint, allowedCountries);
        });
    }

    @Test
    void testPointOutsideMultipleAllowedCountries() {
        // Точка в Лондоне (Великобритания) должна вызвать исключение при разрешенных России, Германии, Франции
        GHPoint londonPoint = new GHPoint(51.5074, -0.1278);
        Set<String> allowedCountries = Set.of("RU", "DE", "FR");
        
        // Должно выбрасывать исключение
        Exception exception = assertThrows(RuntimeException.class, () -> {
            validatePointInAllowedCountries(londonPoint, allowedCountries);
        });
        
        assertTrue(exception.getMessage().contains("outside allowed countries"));
    }

    @Test
    void testMultiplePointsInAllowedCountries() {
        // Несколько точек в разрешенных странах должны пройти проверку
        List<GHPoint> points = List.of(
            new GHPoint(55.7558, 37.6176), // Москва (RU)
            new GHPoint(52.5200, 13.4050)  // Берлин (DE)
        );
        Set<String> allowedCountries = Set.of("RU", "DE", "FR");
        
        // Не должно выбрасывать исключение для каждой точки
        for (GHPoint point : points) {
            final GHPoint finalPoint = point;
            assertDoesNotThrow(() -> {
                validatePointInAllowedCountries(finalPoint, allowedCountries);
            });
        }
    }

    @Test
    void testMultiplePointsWithOneOutside() {
        // Смешанные точки (одна в разрешенной стране, одна нет) должны вызвать исключение
        List<GHPoint> points = List.of(
            new GHPoint(55.7558, 37.6176), // Москва (RU)
            new GHPoint(51.5074, -0.1278)   // Лондон (GB)
        );
        Set<String> allowedCountries = Set.of("RU", "DE", "FR");
        
        // Должно выбрасывать исключение для точки в Лондоне
        Exception exception = assertThrows(RuntimeException.class, () -> {
            for (GHPoint point : points) {
                validatePointInAllowedCountries(point, allowedCountries);
            }
        });
        
        assertTrue(exception.getMessage().contains("outside allowed countries"));
    }

    @Test
    void testConfigurableStringMethods() {
        // Тест методов для работы с разделенной запятыми строкой
        GraphHopperConfig config = new GraphHopperConfig();
        
        // Тест установки из строки
        config.setAllowedCountriesString("RU,BY,KZ");
        Set<String> allowedCountries = Set.copyOf(config.getAllowedCountries());
        
        assertEquals(3, allowedCountries.size());
        assertTrue(allowedCountries.contains("RU"));
        assertTrue(allowedCountries.contains("BY"));
        assertTrue(allowedCountries.contains("KZ"));
        
        // Тест получения в виде строки
        String countriesString = config.getAllowedCountriesString();
        assertTrue(countriesString.contains("RU"));
        assertTrue(countriesString.contains("BY"));
        assertTrue(countriesString.contains("KZ"));
    }

    /**
     * Вспомогательный метод для проверки точки в разрешенных странах
     */
    private void validatePointInAllowedCountries(GHPoint point, Set<String> allowedCountries) {
        if (allowedCountries.isEmpty()) {
            return; // Без ограничений
        }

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
            throw new RuntimeException("Route points must be within allowed countries only. Point " + point + " is outside allowed countries. Allowed countries: " + allowedCountries);
        }
    }
}
