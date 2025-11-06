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
package com.graphhopper.http;

import com.graphhopper.routing.util.AreaIndex;
import com.graphhopper.routing.util.CustomArea;
import com.graphhopper.util.GHUtility;
import jakarta.inject.Inject;
import org.glassfish.hk2.api.Factory;

/**
 * Factory для создания AreaIndex с данными о странах
 */
public class CountryIndexFactory implements Factory<AreaIndex<CustomArea>> {

    @Inject
    CountryIndexFactory() {
    }

    @Override
    public AreaIndex<CustomArea> provide() {
        return new AreaIndex<>(GHUtility.readCountries());
    }

    @Override
    public void dispose(AreaIndex<CustomArea> instance) {
        // Ничего не нужно освобождать
    }
}
