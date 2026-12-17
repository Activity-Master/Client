package com.guicedee.activitymaster.client.test;

import com.guicedee.activitymaster.fsdm.client.services.rest.RestClients;
import com.guicedee.activitymaster.fsdm.client.services.rest.arrangements.ArrangementDTO;
import com.guicedee.activitymaster.fsdm.client.services.rest.arrangements.ArrangementFindDTO;
import com.guicedee.client.utils.Discovery;
import com.guicedee.rest.client.implementations.RestClientRegistry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RestClientDiscoveryTest {
    @Test
    void resourceItemDownloadNegotiatesBinaryData() throws Exception {
        var field = RestClients.class.getDeclaredField("resourceItemGetData");
        var endpoint = field.getAnnotation(com.guicedee.rest.client.annotations.Endpoint.class);
        var effective = RestClientRegistry.wrapEndpoint(endpoint, "ResourceItemGetDataService");
        assertEquals("application/octet-stream", effective.options().defaultAccept());
    }

    @Test
    void discoversTheTypedArrangementBindingWithoutScanning() {
        assertTrue(Discovery.registeredClasses().contains(RestClients.class));
        String previous = System.getProperty("GUICEDEE_DISCOVERY_MODE");
        try {
            System.setProperty("GUICEDEE_DISCOVERY_MODE", "spi");
            RestClientRegistry.reset();
            RestClientRegistry.scanAndRegisterEndpoints();
            assertEquals(ArrangementFindDTO.class, RestClientRegistry.getEndpointSendTypes().get("ArrangementFindService"));
            assertEquals(ArrangementDTO.class, RestClientRegistry.getEndpointReceiveClasses().get("ArrangementFindService"));
        } finally {
            RestClientRegistry.reset();
            if (previous == null) System.clearProperty("GUICEDEE_DISCOVERY_MODE");
            else System.setProperty("GUICEDEE_DISCOVERY_MODE", previous);
        }
    }
}
